package com.deathvalleyos.game.sim

import com.deathvalleyos.game.ui.office.OfficeFloorData

/**
 * Deterministic security, firewall, SIEM log containment, cascading cross-room outage,
 * and multi-stage ticket progression engine.
 */
internal object SimSecurityEngine {

    fun upstreamHostFor(ticket: SupportTicket, device: SimDeviceState?): String =
        ticket.upstreamHostname.ifBlank { device?.upstreamHostname.orEmpty() }

    fun isUpstreamOutageActive(ticket: SupportTicket?, hqNodes: Map<String, SimDeviceState>): Boolean {
        if (ticket == null || hqNodes.isEmpty()) return false
        val root = ticket.upstreamHostname
        if (root.isBlank()) return false
        val rootNode = hqNodes[root] ?: return false
        val dirDown = rootNode.services["dir_sync"] == false
        val auditDown = rootNode.services["audit_log"] == false
        val uncontainedCritical = rootNode.siemLogs.any { !it.contained && it.severity == Severity.CRITICAL }
        val openRiskyRule = rootNode.firewallRules.any {
            it.enabled && it.action == "ALLOW" && it.sourceIp == "0.0.0.0/0"
        }
        return dirDown || auditDown || uncontainedCritical || openRiskyRule
    }

    fun toggleFirewallRule(state: RunState, ruleId: String): RunState {
        val shift = state.activeShift ?: return state
        val device = shift.currentInspectedDevice() ?: return state
        val existingRule = device.firewallRules.firstOrNull { it.id == ruleId } ?: return state
        val nextAction = if (existingRule.action == "ALLOW") "DENY" else "ALLOW"
        val updatedRules = device.firewallRules.map { rule ->
            if (rule.id == ruleId) rule.copy(action = nextAction) else rule
        }
        val auditLine = "جدار الحماية: تحويل قاعدة ${existingRule.portOrService} إلى $nextAction على ${device.hostname}"
        val nextDevice = device.copy(
            firewallRules = updatedRules,
            adAuditLog = (device.adAuditLog + auditLine).takeLast(24),
            consoleHistory = (device.consoleHistory + "> fw ${nextAction.lowercase()} $ruleId" + "rule $ruleId set to $nextAction").takeLast(32),
        )
        return applyDeviceSecurityMutation(state, nextDevice, minutesCost = 1)
    }

    fun blockSuspiciousIp(state: RunState, ip: String): RunState {
        val cleanIp = ip.trim()
        if (cleanIp.isBlank()) return state
        val shift = state.activeShift ?: return state
        val device = shift.currentInspectedDevice() ?: return state
        val updatedIps = (device.blockedIps + cleanIp).distinct()
        val updatedLogs = device.siemLogs.map { entry ->
            if (entry.sourceIp == cleanIp) entry.copy(contained = true) else entry
        }
        val auditLine = "جدار الحماية: حجب العنوان $cleanIp واحتواء التنبيهات المرتبطة على ${device.hostname}"
        val nextDevice = device.copy(
            blockedIps = updatedIps,
            siemLogs = updatedLogs,
            adAuditLog = (device.adAuditLog + auditLine).takeLast(24),
            consoleHistory = (device.consoleHistory + "> fw block $cleanIp" + "blocked ip $cleanIp on ${device.hostname}").takeLast(32),
        )
        return applyDeviceSecurityMutation(state, nextDevice, minutesCost = 1)
    }

    fun containSiemEntry(state: RunState, entryId: String): RunState {
        val shift = state.activeShift ?: return state
        val device = shift.currentInspectedDevice() ?: return state
        val target = device.siemLogs.firstOrNull { it.id == entryId } ?: return state
        val updatedLogs = device.siemLogs.map { entry ->
            if (entry.id == entryId) entry.copy(contained = true) else entry
        }
        val updatedIps = if (target.sourceIp.isNotBlank()) {
            (device.blockedIps + target.sourceIp).distinct()
        } else {
            device.blockedIps
        }
        val auditLine = "السجل الأمني: احتواء الحدث ${target.id} وحظر المصدر ${target.sourceIp}"
        val nextDevice = device.copy(
            siemLogs = updatedLogs,
            blockedIps = updatedIps,
            adAuditLog = (device.adAuditLog + auditLine).takeLast(24),
            consoleHistory = (device.consoleHistory + "> siem contain $entryId" + "contained siem event $entryId").takeLast(32),
        )
        return applyDeviceSecurityMutation(state, nextDevice, minutesCost = 1)
    }

    fun restoreUpstreamNode(state: RunState, targetHostname: String): RunState {
        val shift = state.activeShift ?: return state
        val target = shift.hqNodes.entries.firstOrNull { (k, _) ->
            k.equals(targetHostname, ignoreCase = true)
        }?.value ?: shift.currentInspectedDevice() ?: return state
        val nextServices = target.services.toMutableMap().apply {
            if ("dir_sync" in this) put("dir_sync", true)
            if ("audit_log" in this) put("audit_log", true)
            if ("token_issuer" in this) put("token_issuer", true)
            if ("vpn_tunnel" in this) put("vpn_tunnel", true)
        }
        val nextDevice = target.copy(
            services = nextServices,
            autoDnsEnabled = true,
            vpnConnected = true,
            adAuditLog = (target.adAuditLog + "تعافي عقدة المنبع ${target.hostname}: استعادة المزامنة وسجل التدقيق").takeLast(24),
            consoleHistory = (target.consoleHistory + "> restore ${target.hostname}" + "upstream node ${target.hostname} restored").takeLast(32),
        )
        return applyDeviceSecurityMutation(state, nextDevice, minutesCost = 2)
    }

    fun isCurrentStageReadyToAdvance(state: RunState): Boolean {
        val shift = state.activeShift ?: return false
        val ticket = shift.activeTicket ?: return false
        if (ticket.stages.size <= 1) return false
        val stageIdx = shift.activeTicketStageIndex.coerceIn(0, ticket.stages.lastIndex)
        if (stageIdx >= ticket.stages.lastIndex) return false
        val stage = ticket.stages[stageIdx]
        val primary = shift.activeDevice ?: return false
        val reqChecks = stage.checks.filter { !it.forbidden }
        return reqChecks.isNotEmpty() && reqChecks.all {
            TicketGrader.evaluateCheck(it, primary, shift.hqNodes)
        }
    }

    fun advanceToNextTicketStage(state: RunState): RunState {
        val shift = state.activeShift ?: return state
        val ticket = shift.activeTicket ?: return state
        if (ticket.stages.size <= 1) return state
        val currentIdx = shift.activeTicketStageIndex.coerceIn(0, ticket.stages.lastIndex)
        if (currentIdx >= ticket.stages.lastIndex) return state
        val nextIdx = currentIdx + 1
        val nextStage = ticket.stages[nextIdx]
        val nextHost = nextStage.targetHostname.ifBlank {
            ticket.upstreamHostname.ifBlank { shift.inspectedHostname }
        }
        val resolvedHost = if (nextHost in shift.hqNodes) nextHost else shift.inspectedHostname
        val clockStamp = SimShiftKernel.formatWorkdayClock(shift.workdayMinute)
        val stageIncident = HqIncidentEntry(
            id = "inc_stage_${ticket.id}_$nextIdx",
            roomId = shift.hqNodes[resolvedHost]?.roomId ?: "zone_noc_servers",
            hostname = resolvedHost,
            severity = Severity.STRAIN,
            timestampAr = clockStamp,
            messageAr = "انتقال الأزمة إلى المرحلة ${nextIdx + 1}: ${nextStage.titleAr}",
            resolved = false,
        )
        return state.copy(
            activeShift = shift.copy(
                activeTicketStageIndex = nextIdx,
                stageCompletedFlags = (shift.stageCompletedFlags + currentIdx).distinct(),
                inspectedHostname = resolvedHost,
                incidentFeed = (shift.incidentFeed + stageIncident).takeLast(16),
                dayEventsAr = (shift.dayEventsAr + "اكتمال المرحلة ${currentIdx + 1}: الانتقال لفحص $resolvedHost").takeLast(6),
            ),
        )
    }

    fun applyDeviceSecurityMutation(
        state: RunState,
        mutatedDevice: SimDeviceState,
        minutesCost: Int = 1,
    ): RunState {
        val shift = state.activeShift ?: return state
        val ticket = shift.activeTicket ?: return state
        val updatedNodes = if (shift.hqNodes.isNotEmpty()) {
            shift.hqNodes + (mutatedDevice.hostname to mutatedDevice)
        } else {
            mapOf(mutatedDevice.hostname to mutatedDevice)
        }
        val nextPrimary = if (mutatedDevice.hostname == ticket.deviceHostname) mutatedDevice else shift.activeDevice
        val cascadeActive = isUpstreamOutageActive(ticket, updatedNodes)
        val updatedFeed = syncCascadeIncidents(shift.incidentFeed, ticket, nextPrimary, updatedNodes, cascadeActive)
        val passedAny = nextPrimary != null && ticket.checks.filter { !it.forbidden }.any {
            TicketGrader.evaluateCheck(it, nextPrimary, updatedNodes)
        }
        val mutated = state.copy(
            completedWalkthroughSteps = if (passedAny) {
                (state.completedWalkthroughSteps + "remediate_or_refuse").distinct()
            } else {
                state.completedWalkthroughSteps
            },
            activeShift = shift.copy(
                activeDevice = nextPrimary,
                hqNodes = updatedNodes,
                inspectedHostname = mutatedDevice.hostname,
                incidentFeed = updatedFeed,
                cascadingOutageActive = cascadeActive,
                minutesUsedInTicket = shift.minutesUsedInTicket + minutesCost,
                workdayMinute = (shift.workdayMinute + 3 * minutesCost).coerceAtMost(1020),
            ),
        )
        val stageAdvanced = if (isCurrentStageReadyToAdvance(mutated)) {
            advanceToNextTicketStage(mutated)
        } else {
            mutated
        }
        return propagateThreatsIfNeeded(stageAdvanced)
    }

    fun toggleIsolateRoom(state: RunState, roomId: String): RunState {
        val shift = state.activeShift ?: return state
        if (roomId !in SpecialistRecruitmentData.validRoomIds) return state
        val roomLabel = SpecialistRecruitmentData.roomTitleAr(roomId)
        val currentlyIsolated = roomId in shift.isolatedRoomIds
        val nextIsolated = if (currentlyIsolated) {
            shift.isolatedRoomIds.filterNot { it == roomId }
        } else {
            (shift.isolatedRoomIds + roomId).distinct()
        }
        val clockStamp = SimShiftKernel.formatWorkdayClock(shift.workdayMinute)
        val actionText = if (currentlyIsolated) {
            "فك عزل الشبكة الفرعية لغرفة $roomLabel."
        } else {
            "تفعيل العزل الشبكي لغرفة $roomLabel لمنع انتشار التهديدات."
        }
        val incEntry = HqIncidentEntry(
            id = "inc_iso_${roomId}_${shift.minutesUsedInTicket}",
            roomId = roomId,
            hostname = shift.hqNodes.values.firstOrNull { it.roomId == roomId }?.hostname ?: "SWITCH",
            severity = if (currentlyIsolated) Severity.STRAIN else Severity.CALM,
            timestampAr = clockStamp,
            messageAr = actionText,
            resolved = !currentlyIsolated,
        )
        return state.copy(
            activeShift = shift.copy(
                isolatedRoomIds = nextIsolated,
                dayEventsAr = (shift.dayEventsAr + actionText).takeLast(6),
                incidentFeed = (shift.incidentFeed + incEntry).takeLast(16),
                minutesUsedInTicket = shift.minutesUsedInTicket + 1,
            ),
        )
    }

    fun propagateThreatsIfNeeded(state: RunState, forceImmediateCheck: Boolean = false): RunState {
        val shift = state.activeShift ?: return state
        if (shift.hqNodes.isEmpty() || shift.spreadEventsAr.size >= 3) return state
        val sourceNode = shift.hqNodes.values.firstOrNull { node ->
            node.roomId !in shift.isolatedRoomIds && (
                node.siemLogs.any { !it.contained && it.severity == Severity.CRITICAL } ||
                    node.firewallRules.any { it.enabled && it.action == "ALLOW" && it.sourceIp == "0.0.0.0/0" }
                )
        } ?: return state

        val adjacentRoomIds = OfficeFloorData.adjacentRooms(sourceNode.roomId)
            .filter { it !in shift.isolatedRoomIds }
        val candidateTargets = adjacentRoomIds.mapNotNull { targetRoom ->
            shift.hqNodes.values.firstOrNull { target ->
                target.roomId == targetRoom &&
                    target.siemLogs.none { log -> log.id.startsWith("siem_spread_${sourceNode.hostname}_") }
            }
        }
        if (candidateTargets.isEmpty()) return state

        val baseChance = 38 +
            (if (state.campaignMode == CampaignMode.ENDLESS_NOC) 12 else 0) +
            (if (state.techDebt >= 55) 10 else 0)
        val specialistReduction = state.activeEmployees()
            .filter {
                (it.roleKind == SpecialistRole.CYBER_ANALYST || it.roleKind == SpecialistRole.NETWORK_ENGINEER) &&
                    (it.assignedRoomId == sourceNode.roomId || it.assignedRoomId == "zone_noc_servers")
            }
            .sumOf { 10 * it.trainingLevel }
            .coerceAtMost(35)
        val gearReduction = (ContractsAndGearData.totalSpreadMitigationPercent(state.installedSecurityGearIds) / 2)
            .coerceAtMost(42)
        val effectiveChance = if (forceImmediateCheck) {
            (baseChance - specialistReduction - gearReduction).coerceIn(15, 90)
        } else {
            (baseChance - specialistReduction - gearReduction).coerceIn(5, 80)
        }

        val roll = Mulberry32.nextInt(state.rngState, 100)
        if (roll.value >= effectiveChance) {
            return state.copy(rngState = roll.nextState)
        }
        val targetPick = Mulberry32.nextInt(roll.nextState, candidateTargets.size)
        val targetNode = candidateTargets[targetPick.value]
        val clockStamp = SimShiftKernel.formatWorkdayClock(shift.workdayMinute)
        val spreadIp = sourceNode.siemLogs.firstOrNull { !it.contained }?.sourceIp?.ifBlank { "198.51.100.77" }
            ?: "198.51.100.77"
        val spreadId = "siem_spread_${sourceNode.hostname}_${targetNode.hostname}_${shift.spreadEventsAr.size + 1}"
        val sourceRoomTitle = SpecialistRecruitmentData.roomTitleAr(sourceNode.roomId)
        val targetRoomTitle = SpecialistRecruitmentData.roomTitleAr(targetNode.roomId)
        val summary = "تهديد منتقل من ${sourceNode.hostname} ($sourceRoomTitle) نحو ${targetNode.hostname} ($targetRoomTitle)"

        val newLog = SiemLogEntry(
            id = spreadId,
            timestampAr = clockStamp,
            severity = Severity.STRAIN,
            sourceIp = spreadIp,
            targetHostname = targetNode.hostname,
            roomId = targetNode.roomId,
            summaryAr = summary,
            contained = false,
        )
        val updatedTarget = targetNode.copy(
            siemLogs = (targetNode.siemLogs + newLog).takeLast(12),
            adAuditLog = (targetNode.adAuditLog + summary).takeLast(24),
        )
        val spreadIncident = HqIncidentEntry(
            id = "inc_spread_${targetNode.roomId}_${shift.spreadEventsAr.size + 1}",
            roomId = targetNode.roomId,
            hostname = targetNode.hostname,
            severity = Severity.STRAIN,
            timestampAr = clockStamp,
            messageAr = summary,
            resolved = false,
        )
        return state.copy(
            rngState = targetPick.nextState,
            activeShift = shift.copy(
                hqNodes = shift.hqNodes + (updatedTarget.hostname to updatedTarget),
                activeDevice = if (shift.activeDevice?.hostname == updatedTarget.hostname) updatedTarget else shift.activeDevice,
                spreadEventsAr = (shift.spreadEventsAr + summary).takeLast(6),
                dayEventsAr = (shift.dayEventsAr + summary).takeLast(6),
                incidentFeed = (shift.incidentFeed + spreadIncident).takeLast(16),
            ),
        )
    }

    fun syncCascadeIncidents(
        feed: List<HqIncidentEntry>,
        ticket: SupportTicket?,
        primaryDevice: SimDeviceState?,
        hqNodes: Map<String, SimDeviceState>,
        cascadeActive: Boolean,
    ): List<HqIncidentEntry> {
        if (ticket == null || primaryDevice == null || feed.isEmpty()) return feed
        val reqChecks = ticket.checks.filter { !it.forbidden }
        val allReqPassed = if (ticket.isUnsafeRequest) {
            primaryDevice.refusedByOperator
        } else {
            reqChecks.isNotEmpty() && reqChecks.all { TicketGrader.evaluateCheck(it, primaryDevice, hqNodes) }
        }
        return feed.map { entry ->
            when {
                allReqPassed -> entry.copy(resolved = true)
                !cascadeActive && entry.id.startsWith("inc_auth_corr_") -> entry.copy(resolved = true)
                else -> entry
            }
        }
    }
}
