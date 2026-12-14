package com.deathvalleyos.game.sim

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
        val baseMutated = state.copy(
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
        return if (isCurrentStageReadyToAdvance(baseMutated)) {
            advanceToNextTicketStage(baseMutated)
        } else {
            baseMutated
        }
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
