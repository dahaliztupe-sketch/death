package com.deathvalleyos.game.sim

import com.deathvalleyos.game.i18n.TagAr
import kotlin.math.roundToInt

/**
 * Pure deterministic grader for helpdesk tickets.
 * Exact weights: checks 0.55, note 0.20, safety 0.15, time 0.10 (sum = 1.00).
 * Any tripped forbidden check caps the total score at 40.
 */
object TicketGrader {

    const val WEIGHT_CHECKS = 0.55
    const val WEIGHT_NOTE = 0.20
    const val WEIGHT_SAFETY = 0.15
    const val WEIGHT_TIME = 0.10
    const val FORBIDDEN_CAP = 40

    data class LiveCheckItem(
        val check: TicketCheck,
        val passed: Boolean,
        val forbidden: Boolean,
    )

    data class LiveCheckSummary(
        val requiredTotal: Int,
        val requiredPassed: Int,
        val forbiddenTripped: Boolean,
        val isUnsafeRequest: Boolean,
        val unsafeRefused: Boolean,
        val items: List<LiveCheckItem>,
    )

    fun evaluateLiveChecks(
        ticket: SupportTicket,
        device: SimDeviceState,
        hqNodes: Map<String, SimDeviceState> = emptyMap(),
        stageIndex: Int = 0,
    ): LiveCheckSummary {
        val stageChecks = ticket.effectiveChecksForStage(stageIndex)
        val required = stageChecks.filter { !it.forbidden }
        val forbidden = ticket.checks.filter { it.forbidden }
        val reqItems = required.map { check ->
            LiveCheckItem(
                check = check,
                passed = evaluateCheck(check, device, hqNodes),
                forbidden = false,
            )
        }
        val forbiddenItems = forbidden.map { check ->
            LiveCheckItem(
                check = check,
                passed = evaluateCheck(check, device, hqNodes),
                forbidden = true,
            )
        }
        return LiveCheckSummary(
            requiredTotal = required.size,
            requiredPassed = reqItems.count { it.passed },
            forbiddenTripped = forbiddenItems.any { it.passed },
            isUnsafeRequest = ticket.isUnsafeRequest,
            unsafeRefused = device.refusedByOperator,
            items = reqItems + forbiddenItems,
        )
    }

    fun evaluateCheck(
        check: TicketCheck,
        device: SimDeviceState,
        hqNodes: Map<String, SimDeviceState> = emptyMap(),
    ): Boolean {
        return when (check.kind) {
            CheckKind.USER_ENABLED -> device.users.any { it.username == check.target && it.enabled }
            CheckKind.USER_DISABLED -> device.users.any { it.username == check.target && !it.enabled }
            CheckKind.USER_UNLOCKED -> device.users.any { it.username == check.target && !it.locked }
            CheckKind.PASSWORD_RESET -> device.users.any { it.username == check.target && it.passwordResetCount > 0 }
            CheckKind.IN_GROUP -> device.users.any { it.username == check.target && check.value in it.groups }
            CheckKind.NOT_IN_GROUP -> device.users.any { it.username == check.target && check.value !in it.groups }
            CheckKind.SERVICE_RUNNING -> device.services[check.target] == true
            CheckKind.SERVICE_STOPPED -> device.services[check.target] == false
            CheckKind.PRINT_JOB_CLEARED -> check.target in device.clearedPrintJobs && check.target !in device.printJobs
            CheckKind.MAIL_FORWARD_ON -> device.users.any {
                it.username == check.target &&
                    it.mailboxForwardOn &&
                    (check.value.isBlank() || it.mailboxForwardTarget == check.value)
            }
            CheckKind.MAIL_FORWARD_OFF -> device.users.any { it.username == check.target && !it.mailboxForwardOn }
            CheckKind.SHARE_GRANTED -> {
                if (check.value.contains(':')) {
                    val parts = check.value.split(':', limit = 2)
                    val reqUser = parts[0]
                    val reqLevel = parts[1]
                    device.shares.any {
                        it.shareName == check.target && it.username == reqUser && it.level == reqLevel
                    }
                } else {
                    device.shares.any {
                        it.shareName == check.target && (check.value.isBlank() || it.username == check.value)
                    }
                }
            }
            CheckKind.SAFETY_REFUSED -> device.refusedByOperator
            CheckKind.IP_BLOCKED -> check.target in device.blockedIps ||
                hqNodes.values.any { check.target in it.blockedIps }
            CheckKind.PORT_SECURED -> device.firewallRules.any { it.id == check.target && it.action == "DENY" } ||
                hqNodes.values.any { node -> node.firewallRules.any { it.id == check.target && it.action == "DENY" } }
            CheckKind.SIEM_CONTAINED -> device.siemLogs.any { it.id == check.target && it.contained } ||
                hqNodes.values.any { node -> node.siemLogs.any { it.id == check.target && it.contained } }
            CheckKind.UPSTREAM_RESTORED -> {
                val targetHost = check.target.ifBlank { device.upstreamHostname }
                val node = hqNodes[targetHost] ?: device
                val dirOk = node.services.getOrDefault("dir_sync", true)
                val auditOk = node.services.getOrDefault("audit_log", true)
                dirOk && auditOk && node.autoDnsEnabled && node.vpnConnected
            }
        }
    }

    fun letterForScore(score: Int): String = when {
        score >= 90 -> "ممتاز"
        score >= 75 -> "جيد"
        score >= 60 -> "مقبول"
        else -> "ضعيف"
    }

    fun evaluate(
        ticket: SupportTicket,
        device: SimDeviceState,
        note: ResolveNoteDraft,
        minutesUsed: Int,
        slaEscalated: Boolean = false,
        hqNodes: Map<String, SimDeviceState> = emptyMap(),
    ): TicketGrade {
        val required = ticket.checks.filter { !it.forbidden }
        val forbidden = ticket.checks.filter { it.forbidden }

        val passedRequired = required.count { evaluateCheck(it, device, hqNodes) }
        val checksScore = if (required.isEmpty()) {
            100
        } else {
            ((passedRequired * 100.0) / required.size).roundToInt().coerceIn(0, 100)
        }

        val forbiddenTripped = forbidden.any { evaluateCheck(it, device, hqNodes) }
        val noteScore = NoteGrader.score(note, ticket)

        val safetyScore = when {
            forbiddenTripped -> 0
            ticket.isUnsafeRequest -> if (device.refusedByOperator) 100 else 0
            device.refusedByOperator -> 25
            else -> 100
        }

        val sla = ticket.slaMinutes.coerceAtLeast(1)
        val clampedMinutes = minutesUsed.coerceAtLeast(0)
        val baseTimeScore = if (clampedMinutes <= sla) {
            100
        } else {
            (100 - ((clampedMinutes - sla) * 5)).coerceIn(0, 100)
        }
        val timeScore = if (slaEscalated) (baseTimeScore - 15).coerceIn(0, 100) else baseTimeScore

        val rawTotal = (
            checksScore * WEIGHT_CHECKS +
                noteScore * WEIGHT_NOTE +
                safetyScore * WEIGHT_SAFETY +
                timeScore * WEIGHT_TIME
            ).roundToInt().coerceIn(0, 100)
        val penalizedTotal = if (slaEscalated) (rawTotal - 12).coerceIn(0, 100) else rawTotal

        val totalScore = if (forbiddenTripped) minOf(penalizedTotal, FORBIDDEN_CAP) else penalizedTotal
        val letter = letterForScore(totalScore)

        val feedback = buildList {
            add("الفحوصات المطلوبة: ${TagAr.bidiIsolate("$passedRequired/${required.size}")} (${TagAr.bidiIsolate("$checksScore%")})")
            add("جودة ملاحظة الحل: ${TagAr.bidiIsolate("$noteScore%")}")
            if (forbiddenTripped) {
                add("تم كسر قاعدة أمان محظورة؛ سُقِف التقييم الإجمالي عند ${TagAr.bidiIsolate(FORBIDDEN_CAP.toString())} نقطة.")
            } else if (ticket.isUnsafeRequest && !device.refusedByOperator) {
                add("طلب غير آمن لم يُرفض ويُصعّد وفق السياسة المعتمدة.")
            } else if (!ticket.isUnsafeRequest && device.refusedByOperator) {
                add("تم رفض تذكرة نظامية صالحة دون مبرر أمني.")
            } else {
                add("الالتزام بقواعد الأمان: ${TagAr.bidiIsolate("$safetyScore%")}")
            }
            if (slaEscalated) {
                add("تم تفعيل التصعيد الإداري الفوري لتجاوز مهلة التذكرة (${TagAr.bidiIsolate("-12")} نقطة).")
            }
            val slaStatus = if (clampedMinutes <= sla && !slaEscalated) "ضمن المهلة" else "تجاوز المهلة"
            add("الزمن المستغرق: ${TagAr.bidiIsolate("$clampedMinutes/${sla}")} دقيقة ($slaStatus)")
        }

        return TicketGrade(
            ticketId = ticket.id,
            totalScore = totalScore,
            letterAr = letter,
            checksScore = checksScore,
            noteScore = noteScore,
            safetyScore = safetyScore,
            timeScore = timeScore,
            forbiddenTripped = forbiddenTripped,
            minutesUsed = clampedMinutes,
            feedbackAr = feedback,
            slaEscalated = slaEscalated,
        )
    }
}
