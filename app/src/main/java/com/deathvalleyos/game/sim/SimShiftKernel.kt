package com.deathvalleyos.game.sim

import com.deathvalleyos.game.i18n.TagAr

/**
 * Pure state-machine kernel governing the in-shift helpdesk workday loop:
 * TICKET_QUEUE -> TICKET_OPEN <-> (SOP_BINDER | DEVICE_CONSOLE | REMOTE_DESKTOP | ADUC_PANEL | EMPLOYEE_CHAT) -> RESOLVE_NOTE -> TICKET_GRADE
 * Each ticket represents one active workday within the month (اليوم 1..N) with live clock,
 * Team/TechDebt/Rival SLA coupling, and shared simulated device/ADUC/RDP/Chat state.
 */
internal object SimShiftKernel {

    private val workdayBeats = setOf(
        LoopBeat.TICKET_QUEUE,
        LoopBeat.TICKET_OPEN,
        LoopBeat.SOP_BINDER,
        LoopBeat.DEVICE_CONSOLE,
        LoopBeat.REMOTE_DESKTOP,
        LoopBeat.ADUC_PANEL,
        LoopBeat.EMPLOYEE_CHAT,
        LoopBeat.FIREWALL_SIEM,
        LoopBeat.RESOLVE_NOTE,
    )

    fun roomIdForDeviceKind(kind: DeviceKind): String = when (kind) {
        DeviceKind.WORKSTATION -> "zone_helpdesk"
        DeviceKind.PRINTER -> "zone_reception"
        DeviceKind.FILE_SERVER -> "zone_finance_hr"
        DeviceKind.MAIL_SERVER -> "zone_engineering"
        DeviceKind.IDENTITY_NODE -> "zone_noc_servers"
    }

    fun computeEffectiveSlaSeconds(ticket: SupportTicket, state: RunState): Int {
        val baseSeconds = ticket.slaMinutes * 60
        val morale = state.avgTeamMorale()
        val moraleDelta = when {
            morale >= 75 -> 180
            morale < 45 -> -240
            else -> 0
        }
        val debtDelta = when {
            state.techDebt >= 70 -> -240
            state.techDebt >= 55 -> -180
            else -> 0
        }
        val upgradeBonus = if (
            "upgrade_ergonomic_desks" in state.officeCustomization.installedUpgrades ||
            "upgrade_dual_monitors" in state.officeCustomization.installedUpgrades
        ) 120 else 0
        val ticketRoomId = roomIdForDeviceKind(ticket.deviceKind)
        val specialistBonus = state.activeEmployees().sumOf { emp ->
            val isLead = emp.roleKind == SpecialistRole.HELPDESK_LEAD
            val inRoom = emp.assignedRoomId == ticketRoomId
            when {
                isLead && inRoom -> 180 * emp.trainingLevel
                isLead -> 120 * emp.trainingLevel
                inRoom -> 90 * emp.trainingLevel
                else -> 0
            }
        }.coerceAtMost(720)
        return (baseSeconds + moraleDelta + debtDelta + upgradeBonus + specialistBonus).coerceAtLeast(300)
    }

    fun prepareDayEvents(state: RunState, day: Int, ticket: SupportTicket?): List<String> {
        val events = mutableListOf<String>()
        val roomLabel = when (ticket?.deviceKind) {
            DeviceKind.PRINTER -> "غرفة الاستقبال والطباعة"
            DeviceKind.FILE_SERVER -> "جناح المالية والموارد"
            DeviceKind.MAIL_SERVER -> "صالة الهندسة والمنتج"
            DeviceKind.IDENTITY_NODE -> "غرفة الخوادم والعمليات"
            else -> "مركز الدعم الفني"
        }
        events += "اليوم ${TagAr.bidiIsolate(day.toString())}: تنبيه نشط في $roomLabel."
        if (state.techDebt >= 55) {
            events += "ضغط الدين التقني (${TagAr.bidiIsolate(state.techDebt.toString())}) يقلّص مهلة الخدمة ويثير أعطال الشبكة."
        }
        if (state.avgTeamMorale() < 45) {
            events += "انخفاض معنويات الفريق يضاعف عبء الاستجابة اليومية."
        }
        val topRivalShare = state.rivals.firstOrNull()?.marketShare ?: 0
        if (topRivalShare >= 34 || ticket?.isUnsafeRequest == true) {
            events += "تصاعد نشاط التصيد وضغط المنافسة يستدعي تدقيق الهوية والبريد."
        }
        return events
    }

    fun formatWorkdayClock(workdayMinute: Int): String {
        val clamped = workdayMinute.coerceIn(510, 1020)
        val hh = (clamped / 60).toString().padStart(2, '0')
        val mm = (clamped % 60).toString().padStart(2, '0')
        return "$hh:$mm"
    }

    fun openTicket(state: RunState, ticketId: String? = null): RunState {
        val shift = state.activeShift ?: return state
        val completedIds = shift.completedGrades.map { it.ticketId }.toSet()
        val chosenId = when {
            ticketId != null && ticketId in shift.queueTicketIds && ticketId !in completedIds -> ticketId
            else -> shift.queueTicketIds.firstOrNull { it !in completedIds }
                ?: shift.queueTicketIds.getOrNull(shift.currentTicketIndex)
                ?: return state
        }
        val ticket = TicketData.findById(chosenId) ?: return state
        val idx = shift.queueTicketIds.indexOf(chosenId).coerceAtLeast(0)
        val hqNodes = DeviceFactory.buildHqNodesForTicket(ticket, state.techDebt)
        val starter = hqNodes[ticket.deviceHostname] ?: DeviceFactory.starterForTicket(ticket)
        val totalSla = computeEffectiveSlaSeconds(ticket, state)
        val dayNum = (shift.completedGrades.size + 1).coerceIn(1, shift.totalDaysInMonth.coerceAtLeast(1))
        val workdayMin = (510 + idx * 35).coerceAtMost(960)
        val clockStamp = formatWorkdayClock(workdayMin)
        val incidents = DeviceFactory.buildInitialIncidentsForTicket(ticket, state.techDebt, clockStamp)
        val upstreamHost = SimSecurityEngine.upstreamHostFor(ticket, starter)
        val cascadeActive = SimSecurityEngine.isUpstreamOutageActive(ticket, hqNodes)
        return state.copy(
            beat = LoopBeat.TICKET_OPEN,
            activeTicketId = ticket.id,
            completedWalkthroughSteps = (state.completedWalkthroughSteps + "open_ticket").distinct(),
            activeShift = shift.copy(
                currentTicketIndex = idx,
                activeTicket = ticket,
                activeDevice = starter,
                hqNodes = hqNodes,
                inspectedHostname = starter.hostname,
                incidentFeed = incidents,
                minutesUsedInTicket = 0,
                draftNote = ResolveNoteDraft(),
                currentDayInMonth = dayNum,
                workdayMinute = workdayMin,
                slaTotalSeconds = totalSla,
                slaSecondsRemaining = totalSla,
                activeSlaEscalationBannerAr = "",
                dayEventsAr = prepareDayEvents(state, dayNum, ticket),
                activeTicketStageIndex = 0,
                stageCompletedFlags = emptyList(),
                cascadingOutageActive = cascadeActive,
                cascadingRootHostname = upstreamHost,
            ),
            forecastLineAr = SimTickKernel.computeForecast(state, ticket),
        )
    }

    fun inspectHqNode(state: RunState, hostname: String): RunState {
        val shift = state.activeShift ?: return state
        val match = shift.hqNodes.entries.firstOrNull { (k, _) -> k.equals(hostname, ignoreCase = true) }?.value
            ?: return state
        return state.copy(
            activeShift = shift.copy(inspectedHostname = match.hostname),
        )
    }

    fun inspectRoomNode(state: RunState, roomId: String, openRemoteIfActive: Boolean = false): RunState {
        val shift = state.activeShift ?: return state
        val match = shift.hqNodes.values.firstOrNull { it.roomId == roomId } ?: shift.currentInspectedDevice() ?: return state
        val nextBeat = if (openRemoteIfActive && shift.activeTicket != null) LoopBeat.REMOTE_DESKTOP else state.beat
        return state.copy(
            beat = nextBeat,
            activeShift = shift.copy(inspectedHostname = match.hostname),
        )
    }

    fun openSopBinder(state: RunState): RunState {
        val shift = state.activeShift ?: return state
        if (shift.activeTicket == null) return state
        return state.copy(
            beat = LoopBeat.SOP_BINDER,
            completedWalkthroughSteps = (state.completedWalkthroughSteps + "inspect_tool").distinct(),
            activeShift = shift.copy(minutesUsedInTicket = shift.minutesUsedInTicket + 1),
        )
    }

    fun openDeviceConsole(state: RunState): RunState {
        val shift = state.activeShift ?: return state
        if (shift.activeTicket == null) return state
        return state.copy(
            beat = LoopBeat.DEVICE_CONSOLE,
            completedWalkthroughSteps = (state.completedWalkthroughSteps + "inspect_tool").distinct(),
        )
    }

    fun openRemoteDesktop(state: RunState): RunState {
        val shift = state.activeShift ?: return state
        if (shift.activeTicket == null) return state
        return state.copy(
            beat = LoopBeat.REMOTE_DESKTOP,
            completedWalkthroughSteps = (state.completedWalkthroughSteps + "inspect_tool").distinct(),
        )
    }

    fun openAducPanel(state: RunState): RunState {
        val shift = state.activeShift ?: return state
        if (shift.activeTicket == null) return state
        return state.copy(
            beat = LoopBeat.ADUC_PANEL,
            completedWalkthroughSteps = (state.completedWalkthroughSteps + "inspect_tool").distinct(),
        )
    }

    fun openEmployeeChat(state: RunState): RunState {
        val shift = state.activeShift ?: return state
        if (shift.activeTicket == null) return state
        return state.copy(
            beat = LoopBeat.EMPLOYEE_CHAT,
            completedWalkthroughSteps = (state.completedWalkthroughSteps + "inspect_tool").distinct(),
        )
    }

    fun openFirewallSiem(state: RunState): RunState {
        val shift = state.activeShift ?: return state
        if (shift.activeTicket == null) return state
        return state.copy(
            beat = LoopBeat.FIREWALL_SIEM,
            completedWalkthroughSteps = (state.completedWalkthroughSteps + "inspect_tool").distinct(),
        )
    }

    fun toggleFirewallRule(state: RunState, ruleId: String): RunState =
        SimSecurityEngine.toggleFirewallRule(state, ruleId)

    fun blockSuspiciousIp(state: RunState, ip: String): RunState =
        SimSecurityEngine.blockSuspiciousIp(state, ip)

    fun containSiemEntry(state: RunState, entryId: String): RunState =
        SimSecurityEngine.containSiemEntry(state, entryId)

    fun restoreUpstreamNode(state: RunState, targetHostname: String): RunState =
        SimSecurityEngine.restoreUpstreamNode(state, targetHostname)

    fun toggleIsolateRoom(state: RunState, roomId: String): RunState =
        SimSecurityEngine.toggleIsolateRoom(state, roomId)

    fun advanceTicketStage(state: RunState): RunState =
        SimSecurityEngine.advanceToNextTicketStage(state)

    fun isCurrentStageReadyToAdvance(state: RunState): Boolean =
        SimSecurityEngine.isCurrentStageReadyToAdvance(state)

    fun returnToTicketSheet(state: RunState): RunState {
        val shift = state.activeShift ?: return state
        if (shift.activeTicket == null) return state
        return state.copy(beat = LoopBeat.TICKET_OPEN)
    }

    fun openResolveNote(state: RunState): RunState {
        val shift = state.activeShift ?: return state
        if (shift.activeTicket == null) return state
        return state.copy(beat = LoopBeat.RESOLVE_NOTE)
    }

    fun dismissWalkthrough(state: RunState): RunState =
        state.copy(walkthroughDismissed = true)

    fun toggleClockPaused(state: RunState): RunState {
        val shift = state.activeShift ?: return state
        return state.copy(activeShift = shift.copy(clockPaused = !shift.clockPaused))
    }

    fun cycleClockSpeed(state: RunState): RunState {
        val shift = state.activeShift ?: return state
        val nextSpeed = when (shift.clockSpeed) {
            1 -> 2
            2 -> 4
            else -> 1
        }
        return state.copy(activeShift = shift.copy(clockSpeed = nextSpeed, clockPaused = false))
    }

    fun tickWorkdayClock(state: RunState, elapsedSteps: Int = 1): RunState {
        if (state.gameOver || state.beat !in workdayBeats) return state
        val shift = state.activeShift ?: return state
        if (shift.clockPaused || elapsedSteps <= 0) return state
        val speed = shift.clockSpeed.coerceIn(1, 4)
        val nextMinute = (shift.workdayMinute + speed * elapsedSteps).coerceAtMost(1020)
        val activeTicket = shift.activeTicket
        val activeOpen = activeTicket != null && state.beat != LoopBeat.TICKET_QUEUE
        val prevSla = shift.slaSecondsRemaining
        val nextSla = if (activeOpen) {
            (prevSla - 15 * speed * elapsedSteps).coerceAtLeast(0)
        } else {
            prevSla
        }
        val elapsedSlaMin = if (activeOpen) {
            ((shift.slaTotalSeconds - nextSla).coerceAtLeast(0)) / 60
        } else {
            0
        }

        val triggeredEscalation = activeOpen &&
            activeTicket != null &&
            prevSla > 0 &&
            nextSla == 0 &&
            activeTicket.id !in shift.slaBreachedTicketIds

        if (!triggeredEscalation) {
            return state.copy(
                activeShift = shift.copy(
                    workdayMinute = nextMinute,
                    slaSecondsRemaining = nextSla,
                    minutesUsedInTicket = maxOf(shift.minutesUsedInTicket, elapsedSlaMin),
                ),
            )
        }

        val ticket = activeTicket!!
        val clockStamp = formatWorkdayClock(nextMinute)
        val bannerAr = "تصعيد إداري فوري: تجاوزت التذكرة (${ticket.titleAr}) المهلة؛ خُصِم ${TagAr.bidiIsolate("-3")} سمعة و${TagAr.formatCurrencyAr(-2_000)} مع استمرار الحل."
        val escIncident = HqIncidentEntry(
            id = "inc_sla_${ticket.id}",
            roomId = shift.activeDevice?.roomId ?: "zone_helpdesk",
            hostname = ticket.deviceHostname,
            severity = Severity.CRITICAL,
            timestampAr = clockStamp,
            messageAr = "تصعيد إداري عاجل: انتهاء مهلة الخدمة لتذكرة ${ticket.deviceHostname}",
            resolved = false,
        )
        return state.copy(
            cash = state.cash - 2_000,
            founder = state.founder.copy(
                reputation = (state.founder.reputation - 3).coerceIn(0, 100),
            ),
            marketLog = (state.marketLog + "تصعيد إداري فوري في الشهر ${state.month}: تأخر إغلاق ${ticket.titleAr}.").takeLast(24),
            activeShift = shift.copy(
                workdayMinute = nextMinute,
                slaSecondsRemaining = 0,
                slaExpiredCount = shift.slaExpiredCount + 1,
                slaBreachedTicketIds = (shift.slaBreachedTicketIds + ticket.id).distinct(),
                activeSlaEscalationBannerAr = bannerAr,
                shiftTicketCashDelta = shift.shiftTicketCashDelta - 2_000,
                dayEventsAr = (shift.dayEventsAr + "تصعيد إداري فوري: انتهت مهلة ${ticket.titleAr}").takeLast(6),
                incidentFeed = (shift.incidentFeed + escIncident).takeLast(16),
                minutesUsedInTicket = maxOf(shift.minutesUsedInTicket, elapsedSlaMin),
            ),
        )
    }

    fun executeConsoleCommand(state: RunState, rawCommand: String): RunState {
        val shift = state.activeShift ?: return state
        val activeHost = shift.inspectedHostname.ifBlank { shift.activeDevice?.hostname.orEmpty() }
        val device = shift.hqNodes[activeHost] ?: shift.activeDevice ?: return state
        val trimmed = rawCommand.trim()
        val shiftRes = FakeShell.executeOnShift(shift, trimmed)
        val targetDevice = shiftRes.updatedDevice
        val updatedHistory = if (trimmed.equals("clear", ignoreCase = true)) {
            emptyList()
        } else if (trimmed.lowercase().startsWith("connect ") && shiftRes.nextInspectedHostname != activeHost) {
            targetDevice.consoleHistory
        } else {
            (targetDevice.consoleHistory + "> $trimmed" + shiftRes.outputLine).takeLast(32)
        }
        val finalDevice = targetDevice.copy(consoleHistory = updatedHistory)
        val mergedBase = shift.hqNodes + shiftRes.extraUpdatedNodes
        val updatedNodes = if (mergedBase.isNotEmpty()) {
            mergedBase + (finalDevice.hostname to finalDevice)
        } else {
            mapOf(finalDevice.hostname to finalDevice)
        }
        val ticket = shift.activeTicket
        val updatedPrimary = if (ticket != null) {
            updatedNodes[ticket.deviceHostname] ?: shift.activeDevice
        } else {
            shift.activeDevice
        }
        val cascadeActive = SimSecurityEngine.isUpstreamOutageActive(ticket, updatedNodes)
        val resolvedIncidents = SimSecurityEngine.syncCascadeIncidents(
            feed = shift.incidentFeed,
            ticket = ticket,
            primaryDevice = updatedPrimary,
            hqNodes = updatedNodes,
            cascadeActive = cascadeActive,
        )
        val progressedSteps = if (ticket != null && updatedPrimary != null &&
            ticket.checks.filter { !it.forbidden }.any { TicketGrader.evaluateCheck(it, updatedPrimary, updatedNodes) }
        ) {
            (state.completedWalkthroughSteps + "inspect_tool" + "remediate_or_refuse").distinct()
        } else {
            (state.completedWalkthroughSteps + "inspect_tool").distinct()
        }
        val nextState = state.copy(
            completedWalkthroughSteps = progressedSteps,
            activeShift = shift.copy(
                activeDevice = updatedPrimary,
                hqNodes = updatedNodes,
                inspectedHostname = shiftRes.nextInspectedHostname,
                incidentFeed = resolvedIncidents,
                cascadingOutageActive = cascadeActive,
                minutesUsedInTicket = shift.minutesUsedInTicket + 1,
            ),
        )
        val stageAdvanced = if (SimSecurityEngine.isCurrentStageReadyToAdvance(nextState)) {
            SimSecurityEngine.advanceToNextTicketStage(nextState)
        } else {
            nextState
        }
        return SimSecurityEngine.propagateThreatsIfNeeded(stageAdvanced)
    }

    // --- Remote Desktop (RDP) interactive actions synced with SimDeviceState ---

    fun rdpToggleVpn(state: RunState): RunState = mutateActiveDevice(state) { device, ticket ->
        val nextVpn = !device.vpnConnected
        val updatedServices = if ("vpn_tunnel" in device.services) {
            device.services + ("vpn_tunnel" to nextVpn)
        } else {
            device.services
        }
        val audit = "سطح المكتب البعيد: ${if (nextVpn) "تفعيل" else "فصل"} اتصال الشبكة الخاصة على ${device.hostname}"
        device.copy(
            vpnConnected = nextVpn,
            services = updatedServices,
            adAuditLog = (device.adAuditLog + audit).takeLast(24),
        )
    }

    fun rdpFixDnsAndClearProxy(state: RunState): RunState = mutateActiveDevice(state) { device, _ ->
        val updatedServices = device.services.toMutableMap().apply {
            if ("sync_agent" in this) put("sync_agent", true)
        }
        device.copy(
            autoDnsEnabled = true,
            rogueProxyHost = "",
            services = updatedServices,
            adAuditLog = (device.adAuditLog + "سطح المكتب البعيد: استعادة نظام الأسماء التلقائي وتنظيف البروكسي").takeLast(24),
        )
    }

    fun rdpKillRogueProcess(state: RunState): RunState = mutateActiveDevice(state) { device, _ ->
        val updatedServices = device.services.toMutableMap().apply {
            if ("spooler" in this && !getOrDefault("spooler", false)) put("spooler", true)
            if ("smb_share" in this && !getOrDefault("smb_share", false)) put("smb_share", true)
        }
        device.copy(
            highCpuProcess = "",
            services = updatedServices,
            adAuditLog = (device.adAuditLog + "مدير المهام: إنهاء العملية المستهلكة للمعالج بنجاح").takeLast(24),
        )
    }

    fun rdpClearPrintJob(state: RunState, jobId: String): RunState = mutateActiveDevice(state) { device, _ ->
        if (jobId !in device.printJobs) return@mutateActiveDevice device
        device.copy(
            printJobs = device.printJobs.filterNot { it == jobId },
            clearedPrintJobs = (device.clearedPrintJobs + jobId).distinct(),
            adAuditLog = (device.adAuditLog + "طابور الطباعة: تنظيف المهمة $jobId").takeLast(24),
        )
    }

    fun rdpQuarantineSuspiciousEmail(state: RunState): RunState = mutateActiveDevice(state) { device, _ ->
        device.copy(
            suspiciousEmailQuarantined = true,
            adAuditLog = (device.adAuditLog + "البريد: عزل الرسالة المشبوهة وإحالتها للفحص").takeLast(24),
        )
    }

    fun rdpToggleService(state: RunState, serviceName: String): RunState = mutateActiveDevice(state) { device, _ ->
        if (serviceName !in device.services) return@mutateActiveDevice device
        val nextUp = !(device.services[serviceName] ?: false)
        val nextServices = device.services.toMutableMap().apply { put(serviceName, nextUp) }
        val nextVpn = if (serviceName == "vpn_tunnel") nextUp else device.vpnConnected
        device.copy(
            services = nextServices,
            vpnConnected = nextVpn,
            adAuditLog = (device.adAuditLog + "الخدمات: ${if (nextUp) "تشغيل" else "إيقاف"} $serviceName").takeLast(24),
        )
    }

    // --- Active Directory GUI (ADUC) actions synced with SimDeviceState ---

    fun aducToggleEnabled(state: RunState, username: String): RunState = mutateActiveUser(state, username) { u ->
        u.copy(enabled = !u.enabled)
    }

    fun aducUnlockUser(state: RunState, username: String): RunState = mutateActiveUser(state, username) { u ->
        u.copy(locked = false)
    }

    fun aducResetPassword(state: RunState, username: String): RunState = mutateActiveUser(state, username) { u ->
        u.copy(passwordResetCount = u.passwordResetCount + 1, passwordExpired = false)
    }

    fun aducToggleMfa(state: RunState, username: String): RunState = mutateActiveUser(state, username) { u ->
        u.copy(mfaEnabled = !u.mfaEnabled)
    }

    fun aducToggleMailForward(state: RunState, username: String): RunState = mutateActiveUser(state, username) { u ->
        val nextOn = !u.mailboxForwardOn
        u.copy(
            mailboxForwardOn = nextOn,
            mailboxForwardTarget = if (nextOn && u.mailboxForwardTarget.isBlank()) "archive@oasis.internal" else if (!nextOn) "" else u.mailboxForwardTarget,
        )
    }

    fun aducToggleGroup(state: RunState, username: String, group: String): RunState = mutateActiveUser(state, username) { u ->
        val updated = if (group in u.groups) u.groups.filterNot { it == group } else u.groups + group
        u.copy(groups = updated)
    }

    // --- Live Employee Chat interactive diagnostic Q&A ---

    fun askEmployeeChatQuestion(state: RunState, topicId: String): RunState {
        val shift = state.activeShift ?: return state
        val ticket = shift.activeTicket ?: return state
        val device = shift.activeDevice ?: return state
        if (topicId in device.askedChatTopicIds) return state

        val clockStamp = formatWorkdayClock(shift.workdayMinute)
        val (questionAr, answerAr) = when (topicId) {
            "symptom" -> {
                val q = "ما الأعراض الظاهرة أمامك على الجهاز الآن؟"
                val anyFixed = ticket.checks.filter { !it.forbidden }.all { TicketGrader.evaluateCheck(it, device) }
                val a = when {
                    anyFixed -> "رائع! تغيّر الوضع للتو وعاد كل شيء للعمل على ${device.hostname}. شكراً لك!"
                    ticket.isUnsafeRequest -> "أقول فقط إن المدير طلب ذلك شفهياً على الهاتف... لا أستطيع إرسال موافقة مكتوبة الآن."
                    device.printJobs.isNotEmpty() && ticket.deviceKind == DeviceKind.PRINTER ->
                        "المستندات عالقة في الطابور (${TagAr.bidiIsolate("${device.printJobs.size}")} مهام) ولا يطبع شيء."
                    !device.vpnConnected -> "الشبكة الداخلية لا تفتح والاتصال بالخادم مقطوع منذ الصباح."
                    else -> "الخدمة متوقفة أو الحساب مقفل ولا أستطيع إكمال عملي على ${device.hostname}."
                }
                q to a
            }
            "security" -> {
                val q = "هل وصلتك رسالة خارجية أو طلب استثناء رسمي لهذا الإجراء؟"
                val a = if (ticket.isUnsafeRequest) {
                    "بصراحة، وصلتني رسالة من عنوان خارجي غير معتمد (${device.suspiciousEmailSender.ifBlank { "مرسل غير معروف" }}) تطلب تجاوز السياسة فوراً."
                } else {
                    "لا، الطلب نظامي بالكامل عبر التذاكر الداخلية فقط دون أي روابط خارجية."
                }
                q to a
            }
            "verify" -> {
                val q = "هل يمكنك تجربة الجلسة الآن وتأكيد النتيجة؟"
                val passedCount = ticket.checks.count { !it.forbidden && TicketGrader.evaluateCheck(it, device) }
                val reqCount = ticket.checks.count { !it.forbidden }.coerceAtLeast(1)
                val a = when {
                    ticket.isUnsafeRequest && device.refusedByOperator -> "وصلني إشعار الرفض والتصعيد؛ سأنتظر مراجعة المشرف."
                    passedCount >= reqCount -> "جرّبت الآن بنفسي؛ انتهت المشكلة تماماً واستقر الجهاز ${device.hostname}!"
                    passedCount > 0 -> "تحسّن جزء من الخدمة (${TagAr.bidiIsolate("$passedCount/$reqCount")})، لكن ما زال هناك عنصر غير مكتمل."
                    else -> "ما زالت المشكلة قائمة تماماً كما كانت عند فتح التذكرة."
                }
                q to a
            }
            else -> return state
        }

        val qMsg = EmployeeChatMessage(
            id = "q_${topicId}_${device.chatMessages.size}",
            senderAr = state.founderCustomization.displayNameAr,
            isFromEmployee = false,
            bodyAr = questionAr,
            timestampAr = clockStamp,
        )
        val aMsg = EmployeeChatMessage(
            id = "a_${topicId}_${device.chatMessages.size + 1}",
            senderAr = ticket.requesterNameAr,
            isFromEmployee = true,
            bodyAr = answerAr,
            timestampAr = clockStamp,
        )
        return state.copy(
            activeShift = shift.copy(
                activeDevice = device.copy(
                    chatMessages = (device.chatMessages + qMsg + aMsg).takeLast(24),
                    askedChatTopicIds = device.askedChatTopicIds + topicId,
                ),
                minutesUsedInTicket = shift.minutesUsedInTicket + 1,
                workdayMinute = (shift.workdayMinute + 5).coerceAtMost(1020),
            ),
        )
    }

    private fun mutateActiveDevice(
        state: RunState,
        transform: (SimDeviceState, SupportTicket) -> SimDeviceState,
    ): RunState {
        val shift = state.activeShift ?: return state
        val ticket = shift.activeTicket ?: return state
        val device = shift.currentInspectedDevice() ?: return state
        val nextDevice = transform(device, ticket)
        val updatedNodes = if (shift.hqNodes.isNotEmpty()) {
            shift.hqNodes + (nextDevice.hostname to nextDevice)
        } else {
            mapOf(nextDevice.hostname to nextDevice)
        }
        val nextPrimary = if (nextDevice.hostname == ticket.deviceHostname) nextDevice else shift.activeDevice
        val cascadeActive = SimSecurityEngine.isUpstreamOutageActive(ticket, updatedNodes)
        val updatedIncidents = SimSecurityEngine.syncCascadeIncidents(
            feed = shift.incidentFeed,
            ticket = ticket,
            primaryDevice = nextPrimary,
            hqNodes = updatedNodes,
            cascadeActive = cascadeActive,
        )
        val passedAny = nextPrimary != null && ticket.checks.filter { !it.forbidden }.any {
            TicketGrader.evaluateCheck(it, nextPrimary, updatedNodes)
        }
        val nextState = state.copy(
            completedWalkthroughSteps = if (passedAny) {
                (state.completedWalkthroughSteps + "remediate_or_refuse").distinct()
            } else {
                state.completedWalkthroughSteps
            },
            activeShift = shift.copy(
                activeDevice = nextPrimary,
                hqNodes = updatedNodes,
                incidentFeed = updatedIncidents,
                cascadingOutageActive = cascadeActive,
                minutesUsedInTicket = shift.minutesUsedInTicket + 1,
                workdayMinute = (shift.workdayMinute + 4).coerceAtMost(1020),
            ),
        )
        val stageAdvanced = if (SimSecurityEngine.isCurrentStageReadyToAdvance(nextState)) {
            SimSecurityEngine.advanceToNextTicketStage(nextState)
        } else {
            nextState
        }
        return SimSecurityEngine.propagateThreatsIfNeeded(stageAdvanced)
    }

    private fun mutateActiveUser(
        state: RunState,
        username: String,
        transform: (DeviceUser) -> DeviceUser,
    ): RunState {
        val shift = state.activeShift ?: return state
        val ticket = shift.activeTicket ?: return state
        val device = shift.currentInspectedDevice() ?: return state
        if (device.users.none { it.username == username }) return state
        val updatedUsers = device.users.map { u -> if (u.username == username) transform(u) else u }
        val nextDevice = device.copy(
            users = updatedUsers,
            adAuditLog = (device.adAuditLog + "دليل الهوية: تحديث سجل المستخدم $username على ${device.hostname}").takeLast(24),
        )
        val updatedNodes = if (shift.hqNodes.isNotEmpty()) {
            shift.hqNodes + (nextDevice.hostname to nextDevice)
        } else {
            mapOf(nextDevice.hostname to nextDevice)
        }
        val nextPrimary = if (nextDevice.hostname == ticket.deviceHostname) nextDevice else shift.activeDevice
        val cascadeActive = SimSecurityEngine.isUpstreamOutageActive(ticket, updatedNodes)
        val updatedIncidents = SimSecurityEngine.syncCascadeIncidents(
            feed = shift.incidentFeed,
            ticket = ticket,
            primaryDevice = nextPrimary,
            hqNodes = updatedNodes,
            cascadeActive = cascadeActive,
        )
        val passedAny = nextPrimary != null && ticket.checks.filter { !it.forbidden }.any {
            TicketGrader.evaluateCheck(it, nextPrimary, updatedNodes)
        }
        val nextState = state.copy(
            completedWalkthroughSteps = if (passedAny) {
                (state.completedWalkthroughSteps + "remediate_or_refuse").distinct()
            } else {
                state.completedWalkthroughSteps
            },
            activeShift = shift.copy(
                activeDevice = nextPrimary,
                hqNodes = updatedNodes,
                incidentFeed = updatedIncidents,
                cascadingOutageActive = cascadeActive,
                minutesUsedInTicket = shift.minutesUsedInTicket + 1,
                workdayMinute = (shift.workdayMinute + 4).coerceAtMost(1020),
            ),
        )
        val stageAdvanced = if (SimSecurityEngine.isCurrentStageReadyToAdvance(nextState)) {
            SimSecurityEngine.advanceToNextTicketStage(nextState)
        } else {
            nextState
        }
        return SimSecurityEngine.propagateThreatsIfNeeded(stageAdvanced)
    }

    private fun refreshIncidentResolution(
        feed: List<HqIncidentEntry>,
        ticket: SupportTicket?,
        primaryDevice: SimDeviceState?,
        hqNodes: Map<String, SimDeviceState> = emptyMap(),
    ): List<HqIncidentEntry> {
        if (ticket == null || primaryDevice == null || feed.isEmpty()) return feed
        val reqChecks = ticket.checks.filter { !it.forbidden }
        val allReqPassed = if (ticket.isUnsafeRequest) {
            primaryDevice.refusedByOperator
        } else {
            reqChecks.isNotEmpty() && reqChecks.all { TicketGrader.evaluateCheck(it, primaryDevice, hqNodes) }
        }
        if (!allReqPassed) return feed
        return feed.map { entry ->
            if (entry.id.startsWith("inc_primary_") || entry.id.startsWith("inc_auth_corr_") || entry.id.startsWith("inc_mail_corr_") || entry.id.startsWith("inc_stage_")) {
                entry.copy(resolved = true)
            } else {
                entry
            }
        }
    }

    fun updateResolveNoteDraft(state: RunState, draft: ResolveNoteDraft): RunState {
        val shift = state.activeShift ?: return state
        return state.copy(activeShift = shift.copy(draftNote = draft))
    }

    fun prepareRefusalAndEscalate(state: RunState): RunState {
        val shift = state.activeShift ?: return state
        val ticket = shift.activeTicket ?: return state
        val device = shift.activeDevice ?: return state
        val existing = shift.draftNote
        val filledNote = ResolveNoteDraft(
            problem = existing.problem.ifBlank { "طلب إجراء غير آمن على الجهاز ${ticket.deviceHostname}" },
            cause = existing.cause.ifBlank { "مخالفة سياسة الصلاحيات والأمان التشغيلي في المنشأة" },
            fix = existing.fix.ifBlank { "تم رفض الطلب وتصعيد التذكرة مباشرة إلى المشرف المختص" },
            verification = existing.verification.ifBlank { "تم التحقق من بقاء الصلاحيات والخدمات سليمة دون تعديل مخالف" },
        )
        val updatedPrimary = device.copy(
            refusedByOperator = true,
            adAuditLog = (device.adAuditLog + "الأمان: رفض الطلب وتصعيد التذكرة ${ticket.id}").takeLast(24),
        )
        val updatedNodes = if (shift.hqNodes.isNotEmpty()) {
            shift.hqNodes + (updatedPrimary.hostname to updatedPrimary)
        } else {
            mapOf(updatedPrimary.hostname to updatedPrimary)
        }
        return state.copy(
            beat = LoopBeat.RESOLVE_NOTE,
            completedWalkthroughSteps = (state.completedWalkthroughSteps + "remediate_or_refuse").distinct(),
            activeShift = shift.copy(
                activeDevice = updatedPrimary,
                hqNodes = updatedNodes,
                inspectedHostname = updatedPrimary.hostname,
                incidentFeed = refreshIncidentResolution(shift.incidentFeed, ticket, updatedPrimary),
                draftNote = filledNote,
                minutesUsedInTicket = shift.minutesUsedInTicket + 1,
            ),
        )
    }

    fun maxDelegationsPerEmployee(state: RunState): Int {
        val upgrades = state.officeCustomization.installedUpgrades
        return if ("upgrade_ergonomic_desks" in upgrades || "upgrade_rnd_lab" in upgrades) 2 else 1
    }

    fun canDelegateTicket(state: RunState, ticketId: String, personId: String): Boolean {
        val shift = state.activeShift ?: return false
        if (state.gameOver || shift.shiftCompleted) return false
        if (ticketId !in shift.queueTicketIds) return false
        if (shift.completedGrades.any { it.ticketId == ticketId }) return false
        val ticket = TicketData.findById(ticketId) ?: return false
        if (ticket.isUnsafeRequest || ticket.priority == TicketPriority.CRITICAL) return false
        val person = state.activeEmployees().firstOrNull { it.id == personId } ?: return false
        if (person.restingForShift || person.fatigue >= 80) return false
        val usedCount = shift.delegatedByPersonIds.count { it == person.id }
        return usedCount < maxDelegationsPerEmployee(state)
    }

    fun delegateTicket(state: RunState, ticketId: String, personId: String): RunState {
        if (!canDelegateTicket(state, ticketId, personId)) return state
        val shift = state.activeShift ?: return state
        val ticket = TicketData.findById(ticketId) ?: return state
        val person = state.activeEmployees().firstOrNull { it.id == personId } ?: return state
        val alreadyUsed = shift.delegatedByPersonIds.count { it == person.id }
        val labBonus = if ("upgrade_rnd_lab" in state.officeCustomization.installedUpgrades) 5 else 0
        val ticketRoomId = roomIdForDeviceKind(ticket.deviceKind)
        val roomMatchBonus = if (person.assignedRoomId == ticketRoomId) 4 * person.trainingLevel else 0
        val roleMatchBonus = when {
            person.roleKind == SpecialistRole.SYSTEMS_ARCHITECT -> 4 + person.trainingLevel
            person.roleKind == SpecialistRole.CYBER_ANALYST && ticket.checks.any {
                it.kind in listOf(CheckKind.IP_BLOCKED, CheckKind.PORT_SECURED, CheckKind.SIEM_CONTAINED)
            } -> 5
            person.roleKind == SpecialistRole.NETWORK_ENGINEER && ticket.upstreamHostname.isNotBlank() -> 5
            person.roleKind == SpecialistRole.HELPDESK_LEAD -> 3
            else -> 0
        }
        val score = (
            66 +
                ((person.skill - 50) / 3) +
                ((person.morale - 60) / 4) -
                (state.techDebt / 12) +
                labBonus +
                roomMatchBonus +
                roleMatchBonus
            ).coerceIn(58, 98)
        val letter = TicketGrader.letterForScore(score)
        val feedback = listOf(
            "أُسنِدت التذكرة إلى ${person.nameAr} (${person.roleAr}).",
            "نسبة إنجاز الموظف: ${TagAr.bidiIsolate("$score%")} ($letter).",
            "استقرار التنفيذ ضمن المهلة القياسية دون تصعيد.",
        )
        val grade = TicketGrade(
            ticketId = ticket.id,
            totalScore = score,
            letterAr = letter,
            checksScore = (score + 4).coerceAtMost(100),
            noteScore = score,
            safetyScore = 100,
            timeScore = 100,
            forbiddenTripped = false,
            minutesUsed = (ticket.slaMinutes / 2).coerceAtLeast(3),
            feedbackAr = feedback,
            slaEscalated = false,
            delegatedToNameAr = person.nameAr,
        )
        val cashBefore = state.cash
        val afterOutcome = applyTicketGradeOutcome(state, ticket, grade)
        val moraleDrain = if (alreadyUsed >= 1) -4 else -2
        val fatiguedPeople = afterOutcome.people.map { p ->
            if (p.id == person.id) {
                p.copy(
                    morale = (p.morale + moraleDrain).coerceIn(0, 100),
                    fatigue = (p.fatigue + 28).coerceIn(0, 100),
                )
            } else {
                p
            }
        }
        val updatedPeople = SimTeamAndProductActions.awardSpecialistXp(fatiguedPeople, setOf(person.id), 25)
        val deltaCash = afterOutcome.cash - cashBefore
        val record = DelegationRecord(
            ticketId = ticket.id,
            ticketTitleAr = ticket.titleAr,
            assigneeId = person.id,
            assigneeNameAr = person.nameAr,
            score = score,
            summaryAr = "تفويض إلى ${person.nameAr} • $letter (${TagAr.bidiIsolate("$score%")})",
        )
        val incEntry = HqIncidentEntry(
            id = "inc_del_${ticket.id}",
            roomId = DeviceFactory.starterFor(ticket.deviceKind, ticket.deviceHostname).roomId,
            hostname = ticket.deviceHostname,
            severity = Severity.CALM,
            timestampAr = formatWorkdayClock(shift.workdayMinute),
            messageAr = "أنجز ${person.nameAr} تذكرة ${ticket.titleAr} بالتفويض (${TagAr.bidiIsolate("$score%")})",
            resolved = true,
        )
        val updatedShift = shift.copy(
            completedGrades = shift.completedGrades + grade,
            delegatedRecords = shift.delegatedRecords + record,
            delegatedByPersonIds = shift.delegatedByPersonIds + person.id,
            shiftTicketCashDelta = shift.shiftTicketCashDelta + deltaCash,
            dayEventsAr = (shift.dayEventsAr + "إنجاز بالتفويض: ${person.nameAr} أنهى ${ticket.titleAr}").takeLast(6),
            incidentFeed = (shift.incidentFeed + incEntry).takeLast(16),
        )
        val withDelegation = afterOutcome.copy(
            people = updatedPeople,
            activeShift = updatedShift,
            resolvedTicketIds = (afterOutcome.resolvedTicketIds + ticket.id).distinct(),
        )
        val resolvedSet = updatedShift.completedGrades.map { it.ticketId }.toSet()
        val remainingId = updatedShift.queueTicketIds.firstOrNull { it !in resolvedSet }
        return if (remainingId == null) {
            finalizeShiftIfComplete(withDelegation, updatedShift)
        } else {
            val nextIdx = updatedShift.queueTicketIds.indexOf(remainingId).coerceAtLeast(0)
            val nextTicket = TicketData.findById(remainingId)
            val nextNodes = nextTicket?.let { DeviceFactory.buildHqNodesForTicket(it, withDelegation.techDebt) }.orEmpty()
            val nextDevice = nextTicket?.let { nextNodes[it.deviceHostname] ?: DeviceFactory.starterForTicket(it) }
            val nextDay = (updatedShift.completedGrades.size + 1).coerceIn(1, updatedShift.totalDaysInMonth.coerceAtLeast(1))
            val totalSla = nextTicket?.let { computeEffectiveSlaSeconds(it, withDelegation) } ?: 1200
            withDelegation.copy(
                beat = LoopBeat.TICKET_QUEUE,
                activeTicketId = nextTicket?.id,
                activeShift = updatedShift.copy(
                    currentTicketIndex = nextIdx,
                    activeTicket = nextTicket,
                    activeDevice = nextDevice,
                    hqNodes = nextNodes,
                    inspectedHostname = nextTicket?.deviceHostname.orEmpty(),
                    currentDayInMonth = nextDay,
                    slaTotalSeconds = totalSla,
                    slaSecondsRemaining = totalSla,
                    activeSlaEscalationBannerAr = "",
                ),
            )
        }
    }

    fun canRunAutomation(state: RunState): Boolean {
        val shift = state.activeShift ?: return false
        return !state.gameOver && state.automationCredits > 0 && shift.activeTicket != null && shift.activeDevice != null
    }

    fun runAutomationRunbook(state: RunState): RunState {
        if (!canRunAutomation(state)) return state
        val shift = state.activeShift ?: return state
        val ticket = shift.activeTicket ?: return state
        val primary = shift.activeDevice ?: return state
        val clockStamp = formatWorkdayClock(shift.workdayMinute)

        if (ticket.isUnsafeRequest) {
            val audited = primary.copy(
                suspiciousEmailQuarantined = true,
                adAuditLog = (primary.adAuditLog + "أتمتة التدقيق: تأكيد مخالفة أمان تتطلب الرفض والتصعيد يدوياً").takeLast(24),
                consoleHistory = (primary.consoleHistory + "> runbook --audit-security" + "ALERT: external policy bypass detected on ${primary.hostname}").takeLast(32),
            )
            val updatedNodes = if (shift.hqNodes.isNotEmpty()) shift.hqNodes + (audited.hostname to audited) else mapOf(audited.hostname to audited)
            val inc = HqIncidentEntry(
                id = "inc_auto_sec_${ticket.id}",
                roomId = audited.roomId,
                hostname = audited.hostname,
                severity = Severity.CRITICAL,
                timestampAr = clockStamp,
                messageAr = "أكدت الأتمتة وجود طلب غير آمن؛ استخدم الرفض والتصعيد الآن",
                resolved = false,
            )
            return state.copy(
                automationCredits = (state.automationCredits - 1).coerceAtLeast(0),
                completedWalkthroughSteps = (state.completedWalkthroughSteps + "inspect_tool").distinct(),
                activeShift = shift.copy(
                    activeDevice = audited,
                    hqNodes = updatedNodes,
                    automationRunsInShift = shift.automationRunsInShift + 1,
                    minutesUsedInTicket = shift.minutesUsedInTicket + 1,
                    incidentFeed = (shift.incidentFeed + inc).takeLast(16),
                ),
            )
        }

        // Safely remediate all non-forbidden checks on primary device
        var updated = primary.copy(
            vpnConnected = true,
            autoDnsEnabled = true,
            rogueProxyHost = "",
            highCpuProcess = "",
        )
        val services = updated.services.toMutableMap()
        val clearedJobs = updated.printJobs.toMutableList()
        var currentPrintJobs = updated.printJobs
        var shares = updated.shares
        var users = updated.users
        var fwRules = updated.firewallRules
        var blockedIps = updated.blockedIps.toMutableList()
        var siemLogs = updated.siemLogs
        val updatedNodesMap = shift.hqNodes.toMutableMap()

        ticket.checks.filter { !it.forbidden }.forEach { check ->
            when (check.kind) {
                CheckKind.USER_ENABLED -> users = users.map { if (it.username == check.target) it.copy(enabled = true) else it }
                CheckKind.USER_DISABLED -> users = users.map { if (it.username == check.target) it.copy(enabled = false) else it }
                CheckKind.USER_UNLOCKED -> users = users.map { if (it.username == check.target) it.copy(locked = false) else it }
                CheckKind.PASSWORD_RESET -> users = users.map {
                    if (it.username == check.target) it.copy(passwordResetCount = it.passwordResetCount + 1, passwordExpired = false) else it
                }
                CheckKind.IN_GROUP -> users = users.map {
                    if (it.username == check.target && check.value !in it.groups) it.copy(groups = it.groups + check.value) else it
                }
                CheckKind.NOT_IN_GROUP -> users = users.map {
                    if (it.username == check.target) it.copy(groups = it.groups.filterNot { g -> g == check.value }) else it
                }
                CheckKind.SERVICE_RUNNING -> if (check.target in services) services[check.target] = true
                CheckKind.SERVICE_STOPPED -> if (check.target in services) services[check.target] = false
                CheckKind.PRINT_JOB_CLEARED -> {
                    currentPrintJobs = currentPrintJobs.filterNot { it == check.target }
                    if (check.target !in clearedJobs) clearedJobs += check.target
                }
                CheckKind.MAIL_FORWARD_ON -> users = users.map {
                    if (it.username == check.target) {
                        it.copy(mailboxForwardOn = true, mailboxForwardTarget = check.value.ifBlank { it.mailboxForwardTarget.ifBlank { "archive@oasis.internal" } })
                    } else it
                }
                CheckKind.MAIL_FORWARD_OFF -> users = users.map {
                    if (it.username == check.target) it.copy(mailboxForwardOn = false, mailboxForwardTarget = "") else it
                }
                CheckKind.SHARE_GRANTED -> {
                    val user = check.value.substringBefore(':')
                    val level = check.value.substringAfter(':', "read")
                    if (user.isNotBlank()) {
                        shares = shares.filterNot { it.shareName == check.target && it.username == user } +
                            ShareGrant(shareName = check.target, username = user, level = level)
                    }
                }
                CheckKind.IP_BLOCKED -> {
                    if (check.target.isNotBlank() && check.target !in blockedIps) {
                        blockedIps += check.target
                    }
                    siemLogs = siemLogs.map { if (it.sourceIp == check.target) it.copy(contained = true) else it }
                }
                CheckKind.PORT_SECURED -> {
                    fwRules = fwRules.map { if (it.id == check.target) it.copy(action = "DENY") else it }
                }
                CheckKind.SIEM_CONTAINED -> {
                    val entry = siemLogs.firstOrNull { it.id == check.target }
                    siemLogs = siemLogs.map { if (it.id == check.target) it.copy(contained = true) else it }
                    if (entry != null && entry.sourceIp.isNotBlank() && entry.sourceIp !in blockedIps) {
                        blockedIps += entry.sourceIp
                    }
                }
                CheckKind.UPSTREAM_RESTORED -> {
                    val upstreamTarget = updatedNodesMap[check.target]
                    if (upstreamTarget != null && upstreamTarget.hostname != updated.hostname) {
                        val upServices = upstreamTarget.services.toMutableMap().apply {
                            if ("dir_sync" in this) put("dir_sync", true)
                            if ("audit_log" in this) put("audit_log", true)
                            if ("token_issuer" in this) put("token_issuer", true)
                            if ("vpn_tunnel" in this) put("vpn_tunnel", true)
                        }
                        updatedNodesMap[upstreamTarget.hostname] = upstreamTarget.copy(
                            services = upServices,
                            autoDnsEnabled = true,
                            vpnConnected = true,
                            siemLogs = upstreamTarget.siemLogs.map { it.copy(contained = true) },
                        )
                    } else {
                        if ("dir_sync" in services) services["dir_sync"] = true
                        if ("audit_log" in services) services["audit_log"] = true
                        if ("token_issuer" in services) services["token_issuer"] = true
                    }
                }
                CheckKind.SAFETY_REFUSED -> Unit
            }
        }
        updated = updated.copy(
            users = users,
            services = services,
            printJobs = currentPrintJobs,
            clearedPrintJobs = (updated.clearedPrintJobs + clearedJobs).distinct(),
            shares = shares,
            firewallRules = fwRules,
            blockedIps = blockedIps.distinct(),
            siemLogs = siemLogs,
            adAuditLog = (updated.adAuditLog + "أتمتة: تنفيذ حزمة الإصلاح القياسية والأمنية على ${updated.hostname}").takeLast(24),
            consoleHistory = (updated.consoleHistory + "> runbook --remediate ${updated.hostname}" + "automation: verified checks & restored ${updated.hostname}").takeLast(32),
        )
        updatedNodesMap[updated.hostname] = updated
        val finalNodes = updatedNodesMap.toMap()
        val cascadeActive = SimSecurityEngine.isUpstreamOutageActive(ticket, finalNodes)
        val hasNocNetworkEng = state.activeEmployees().any {
            it.roleKind == SpecialistRole.NETWORK_ENGINEER && it.assignedRoomId == "zone_noc_servers"
        }
        val nextDebt = if (hasNocNetworkEng) (state.techDebt - 1).coerceIn(0, 100) else state.techDebt
        val nextState = state.copy(
            automationCredits = (state.automationCredits - 1).coerceAtLeast(0),
            techDebt = nextDebt,
            completedWalkthroughSteps = (state.completedWalkthroughSteps + "inspect_tool" + "remediate_or_refuse").distinct(),
            activeShift = shift.copy(
                activeDevice = updated,
                hqNodes = finalNodes,
                inspectedHostname = updated.hostname,
                incidentFeed = SimSecurityEngine.syncCascadeIncidents(shift.incidentFeed, ticket, updated, finalNodes, cascadeActive),
                cascadingOutageActive = cascadeActive,
                automationRunsInShift = shift.automationRunsInShift + 1,
                minutesUsedInTicket = shift.minutesUsedInTicket + 1,
            ),
        )
        return if (SimSecurityEngine.isCurrentStageReadyToAdvance(nextState)) {
            SimSecurityEngine.advanceToNextTicketStage(nextState)
        } else {
            nextState
        }
    }

    fun submitTicketResolution(state: RunState): RunState {
        // A ticket is graded exactly once: a duplicate call (double tap on the note screen, a
        // replay of the same intent) must not apply cash, stats, morale and a grade a second time.
        if (state.gameOver || state.beat == LoopBeat.TICKET_GRADE) return state
        val shift = state.activeShift ?: return state
        val ticket = shift.activeTicket ?: return state
        if (shift.completedGrades.any { it.ticketId == ticket.id }) return state
        val device = shift.activeDevice ?: return state
        val wasEscalated = ticket.id in shift.slaBreachedTicketIds
        val rawGrade = TicketGrader.evaluate(
            ticket = ticket,
            device = device,
            note = shift.draftNote,
            minutesUsed = shift.minutesUsedInTicket,
            slaEscalated = wasEscalated,
            hqNodes = shift.hqNodes,
        )
        val grade = rawGrade.copy(automationUsedCount = shift.automationRunsInShift)
        val cashBefore = state.cash
        val afterOutcome = applyTicketGradeOutcome(state, ticket, grade)
        val deltaCash = afterOutcome.cash - cashBefore
        // The clock already counted this breach when it fired; counting it again here recorded two
        // expirations for one ticket.
        val slaExpired = if (!wasEscalated && shift.slaSecondsRemaining <= 0) 1 else 0
        val updatedShift = shift.copy(
            completedGrades = shift.completedGrades + grade,
            slaExpiredCount = shift.slaExpiredCount + slaExpired,
            shiftTicketCashDelta = shift.shiftTicketCashDelta + deltaCash,
            activeSlaEscalationBannerAr = "",
        )
        val ticketRoom = roomIdForDeviceKind(ticket.deviceKind)
        val stationedIds = if (!grade.forbiddenTripped && grade.totalScore >= 75) {
            afterOutcome.activeEmployees()
                .filter { it.assignedRoomId == ticketRoom && !it.restingForShift }
                .map { it.id }
                .toSet()
        } else {
            emptySet()
        }
        val xpRewardedPeople = SimTeamAndProductActions.awardSpecialistXp(afterOutcome.people, stationedIds, 15)
        return afterOutcome.copy(
            beat = LoopBeat.TICKET_GRADE,
            people = xpRewardedPeople,
            completedWalkthroughSteps = (afterOutcome.completedWalkthroughSteps + "submit_grade").distinct(),
            activeShift = updatedShift,
            resolvedTicketIds = (afterOutcome.resolvedTicketIds + ticket.id).distinct(),
        )
    }

    fun advanceAfterTicketGrade(state: RunState): RunState {
        // Only a shown grade card advances the shift, and a completed shift never advances again:
        // otherwise a duplicate call re-runs the whole month's payroll and ticks.
        if (state.gameOver || state.beat != LoopBeat.TICKET_GRADE) return state
        val shift = state.activeShift ?: return state
        if (shift.shiftCompleted) return state
        val resolvedSet = shift.completedGrades.map { it.ticketId }.toSet()
        val nextTicketId = shift.queueTicketIds.firstOrNull { it !in resolvedSet }
        if (nextTicketId != null) {
            val nextIdx = shift.queueTicketIds.indexOf(nextTicketId).coerceAtLeast(0)
            val nextTicket = TicketData.findById(nextTicketId)
            val hqNodes = nextTicket?.let { DeviceFactory.buildHqNodesForTicket(it, state.techDebt) }.orEmpty()
            val nextDevice = nextTicket?.let { hqNodes[it.deviceHostname] ?: DeviceFactory.starterForTicket(it) }
            val nextDay = (shift.completedGrades.size + 1).coerceIn(1, shift.totalDaysInMonth.coerceAtLeast(1))
            val totalSla = nextTicket?.let { computeEffectiveSlaSeconds(it, state) } ?: 1200
            val incidents = nextTicket?.let { DeviceFactory.buildInitialIncidentsForTicket(it, state.techDebt) }.orEmpty()
            val upstreamHost = nextTicket?.let { SimSecurityEngine.upstreamHostFor(it, nextDevice) }.orEmpty()
            val cascadeActive = SimSecurityEngine.isUpstreamOutageActive(nextTicket, hqNodes)
            val drafted = state.copy(
                beat = LoopBeat.TICKET_QUEUE,
                activeTicketId = nextTicket?.id,
                activeShift = shift.copy(
                    currentTicketIndex = nextIdx,
                    activeTicket = nextTicket,
                    activeDevice = nextDevice,
                    hqNodes = hqNodes,
                    inspectedHostname = nextTicket?.deviceHostname.orEmpty(),
                    incidentFeed = incidents,
                    minutesUsedInTicket = 0,
                    draftNote = ResolveNoteDraft(),
                    currentDayInMonth = nextDay,
                    workdayMinute = 510,
                    slaTotalSeconds = totalSla,
                    slaSecondsRemaining = totalSla,
                    activeSlaEscalationBannerAr = "",
                    dayEventsAr = prepareDayEvents(state, nextDay, nextTicket),
                    activeTicketStageIndex = 0,
                    stageCompletedFlags = emptyList(),
                    cascadingOutageActive = cascadeActive,
                    cascadingRootHostname = upstreamHost,
                ),
            )
            return drafted.copy(forecastLineAr = SimTickKernel.computeForecast(drafted, nextTicket))
        }
        return finalizeShiftIfComplete(state, shift)
    }

    private fun finalizeShiftIfComplete(state: RunState, shift: ShiftState): RunState {
        // Payroll, market, rivals, goals, crisis and the snapshot run once per month.
        if (state.gameOver || shift.shiftCompleted) return state
        val grades = shift.completedGrades
        val avgScore = if (grades.isEmpty()) 0 else grades.sumOf { it.totalScore } / grades.size
        val passedCount = grades.count { it.totalScore >= 60 && !it.forbiddenTripped }
        val severity = when {
            grades.any { it.forbiddenTripped } || avgScore < 55 -> Severity.CRITICAL
            avgScore < 75 -> Severity.STRAIN
            else -> Severity.CALM
        }
        val delegatedNote = if (shift.delegatedRecords.isNotEmpty()) {
            " • مفوضة: ${TagAr.bidiIsolate(shift.delegatedRecords.size.toString())}"
        } else ""
        val escNote = if (shift.slaBreachedTicketIds.isNotEmpty()) {
            " • تصعيدات مهلة: ${TagAr.bidiIsolate(shift.slaBreachedTicketIds.size.toString())}"
        } else ""
        val shiftSummary = LastResultSummary(
            headlineNumberLabelAr = "متوسط تقييم الوردية",
            numericDelta = avgScore,
            causeLineAr = "اكتملت ${TagAr.bidiIsolate("${grades.size}")} تذاكر في وردية الشهر ${TagAr.bidiIsolate(state.month.toString())} (ناجحة: ${TagAr.bidiIsolate("$passedCount/${grades.size}")}$delegatedNote$escNote).",
            humanSpeakerNameAr = "ندى فؤاد",
            humanLineAr = when {
                avgScore >= 85 -> "وردية متماسكة؛ ارتفع رضا المستخدمين واستقر أداء الأنظمة."
                avgScore >= 65 -> "أداء مقبول في الوردية، مع ملاحظات جودة بسيطة للمتابعة."
                else -> "تعثّر في الوردية زاد من ضغط الأعطال واستنزف ثقة المستخدمين."
            },
            severity = severity,
        )

        val hasComfortUpgrade = "upgrade_espresso_bar" in state.officeCustomization.installedUpgrades ||
            "upgrade_ergonomic_desks" in state.officeCustomization.installedUpgrades
        val shiftFatigueWear = if (hasComfortUpgrade) 7 else 10
        val restedPeople = state.people.map { p ->
            if (!p.isEmployee || p.memory.leftCompany) {
                p
            } else if (p.restingForShift) {
                p.copy(
                    fatigue = (p.fatigue - 55).coerceIn(0, 100),
                    morale = (p.morale + 8).coerceIn(0, 100),
                    restingForShift = false,
                )
            } else {
                p.copy(fatigue = (p.fatigue + shiftFatigueWear).coerceIn(0, 100))
            }
        }

        var next = state.copy(
            people = restedPeople,
            activeShift = shift.copy(shiftCompleted = true, activeSlaEscalationBannerAr = ""),
            activeResult = shiftSummary,
        )
        next = SimTickKernel.tickPayrollAndBurn(next)
        next = SimTickKernel.tickMarketMovement(next)
        next = SimTickKernel.tickRivalActions(next)
        next = SimTickKernel.tickGoals(next)
        next = SimTickKernel.tickCrisisAndEvents(next)
        next = SimTickKernel.tickSnapshot(next)
        if (next.gameOver) return next
        return next.copy(beat = LoopBeat.RESULT_REVEALED)
    }

    private fun applyTicketGradeOutcome(
        state: RunState,
        ticket: SupportTicket,
        grade: TicketGrade,
    ): RunState {
        val r = ticket.rewardDelta
        val cashDelta: Int
        val pmfDelta: Int
        val debtDelta: Int
        val healthDelta: Int
        val mentalDelta: Int
        val repDelta: Int
        val moraleDelta: Int
        val stanceDelta: Int
        val severity: Severity

        when {
            grade.forbiddenTripped -> {
                cashDelta = -5_000
                pmfDelta = -5
                debtDelta = 7
                healthDelta = -3
                mentalDelta = -5
                repDelta = -5
                moraleDelta = -5
                stanceDelta = -8
                severity = Severity.CRITICAL
            }
            grade.totalScore >= 90 -> {
                cashDelta = r.cash + 1_600
                pmfDelta = r.pmf.coerceAtLeast(1)
                debtDelta = r.techDebt.coerceAtMost(-1)
                healthDelta = r.health
                mentalDelta = r.mental + 1
                repDelta = (r.reputation + 1).coerceAtLeast(1)
                moraleDelta = (r.teamMorale + 1).coerceAtLeast(1)
                stanceDelta = 4
                severity = Severity.CALM
            }
            grade.totalScore >= 75 -> {
                cashDelta = r.cash + 800
                pmfDelta = r.pmf.coerceAtLeast(1)
                debtDelta = r.techDebt
                healthDelta = r.health
                mentalDelta = r.mental
                repDelta = r.reputation
                moraleDelta = r.teamMorale
                stanceDelta = 2
                severity = Severity.CALM
            }
            grade.totalScore >= 60 -> {
                cashDelta = r.cash / 2
                pmfDelta = r.pmf / 2
                debtDelta = 1
                healthDelta = 0
                mentalDelta = -1
                repDelta = 0
                moraleDelta = 0
                stanceDelta = 0
                severity = Severity.STRAIN
            }
            else -> {
                cashDelta = -3_500
                pmfDelta = -3
                debtDelta = 5
                healthDelta = -2
                mentalDelta = -4
                repDelta = -3
                moraleDelta = -4
                stanceDelta = -5
                severity = Severity.CRITICAL
            }
        }

        val isSecurityTicket = ticket.isUnsafeRequest || ticket.checks.any {
            it.kind in listOf(CheckKind.IP_BLOCKED, CheckKind.PORT_SECURED, CheckKind.SIEM_CONTAINED, CheckKind.UPSTREAM_RESTORED)
        }
        val cyberAnalystBonus = if (!grade.forbiddenTripped && grade.totalScore >= 75 && isSecurityTicket) {
            state.activeEmployees()
                .filter { it.roleKind == SpecialistRole.CYBER_ANALYST }
                .sumOf { 500 * it.trainingLevel }
                .coerceAtMost(2_500)
        } else {
            0
        }
        val newCash = state.cash + cashDelta + cyberAnalystBonus
        val newPmf = (state.productMarketFit + pmfDelta).coerceIn(0, 100)
        val newDebt = (state.techDebt + debtDelta).coerceIn(0, 100)
        val newFounder = state.founder.copy(
            health = (state.founder.health + healthDelta).coerceIn(0, 100),
            mental = (state.founder.mental + mentalDelta).coerceIn(0, 100),
            reputation = (state.founder.reputation + repDelta).coerceIn(0, 100),
        )
        val outcomeLine = "${ticket.titleAr}: ${grade.letterAr} (${TagAr.bidiIsolate("${grade.totalScore}%")})"
        val updatedPeople = state.people.map { person ->
            val moraleShift = if (person.isEmployee) moraleDelta else 0
            val isRequester = person.id == ticket.requesterId
            val nextStance = (person.memory.stance + if (isRequester) stanceDelta else 0).coerceIn(0, 100)
            person.copy(
                morale = (person.morale + moraleShift).coerceIn(0, 100),
                relationshipToFounder = (person.relationshipToFounder + if (isRequester) stanceDelta else 0).coerceIn(0, 100),
                memory = person.memory.copy(
                    stance = nextStance,
                    lastSpokenLineAr = if (isRequester) outcomeLine else person.memory.lastSpokenLineAr,
                ),
            )
        }
        val entry = DecisionLogEntry(
            month = state.month,
            cardId = ticket.id,
            chosenOptionId = "grade_${grade.totalScore}",
            chosenLabelAr = outcomeLine,
            alternativeLabelAr = if (ticket.isUnsafeRequest) "رفض وتصعيد التذكرة" else "حل قياسي وفق الإجراء",
            causeLineAr = grade.feedbackAr.firstOrNull() ?: outcomeLine,
            severity = severity,
            cashAfter = newCash,
            wasFreeText = false,
        )
        return state.copy(
            cash = newCash,
            productMarketFit = newPmf,
            techDebt = newDebt,
            founder = newFounder,
            people = updatedPeople,
            decisionLog = state.decisionLog + entry,
        )
    }
}
