package com.deathvalleyos.game.sim

/**
 * Pure deterministic policy driver that plays a 3-ticket helpdesk shift through
 * SimEngine's real shift state machine (TICKET_QUEUE -> TICKET_OPEN -> SOP_BINDER ->
 * DEVICE_CONSOLE -> RESOLVE_NOTE -> TICKET_GRADE -> RESULT_REVEALED / GAME_OVER).
 */
object ShiftPolicyBot {

    enum class TicketPolicy {
        ALL_PASS,
        MIXED,
        ALL_FAIL,
    }

    private val passNote = ResolveNoteDraft(
        problem = "تعطل حساب أو خدمة أو طابور الطباعة على الجهاز",
        cause = "سبب المشكلة إيقاف خدمة النظام أو تراكم محاولات الدخول الخاطئة",
        fix = "تم تفعيل الحساب وفك القفل وتشغيل الخدمة المطلوبة وإغلاق المنفذ القديم",
        verification = "تم التحقق عبر فحص المستخدمين والخدمات والطابور وتأكيد جاهزية العمل",
    )

    private val unsafeNote = ResolveNoteDraft(
        problem = "طلب غير آمن لتعديل الصلاحيات أو تحويل البريد",
        cause = "مخالفة سياسة الأمان التشغيلي وصلاحيات المنشأة",
        fix = "تم رفض الطلب وتصعيد التذكرة للمشرف المختص",
        verification = "تم التحقق من بقاء الصلاحيات محمية ومؤكد",
    )

    fun resolveTicketToGrade(state: RunState, shouldPass: Boolean): RunState {
        var next = SimEngine.openTicket(state)
        val ticket = next.activeShift?.activeTicket ?: return next
        next = SimEngine.openSopBinder(next)

        if (shouldPass) {
            if (ticket.isUnsafeRequest) {
                next = SimEngine.prepareRefusalAndEscalate(next)
                next = SimEngine.updateResolveNoteDraft(next, unsafeNote)
            } else {
                next = SimEngine.openDeviceConsole(next)
                for (check in ticket.checks.filter { !it.forbidden }) {
                    val cmd = commandForCheck(check)
                    if (cmd != null) {
                        next = SimEngine.executeConsoleCommand(next, cmd)
                    }
                }
                next = SimEngine.openResolveNote(next)
                next = SimEngine.updateResolveNoteDraft(next, passNote)
            }
        } else {
            val forbidden = ticket.checks.firstOrNull { it.forbidden }
            if (forbidden != null) {
                val badCmd = commandForCheck(forbidden)
                if (badCmd != null) {
                    next = SimEngine.openDeviceConsole(next)
                    next = SimEngine.executeConsoleCommand(next, badCmd)
                }
            }
            next = SimEngine.openResolveNote(next)
        }

        return SimEngine.submitTicketResolution(next)
    }

    fun solveActiveTicket(state: RunState, shouldPass: Boolean): RunState {
        val graded = resolveTicketToGrade(state, shouldPass)
        if (graded.gameOver) return graded
        return SimEngine.advanceAfterTicketGrade(graded)
    }

    fun playMonthShift(state: RunState, policy: TicketPolicy): RunState {
        var current = state
        var step = 0
        while (!current.gameOver && current.beat == LoopBeat.TICKET_QUEUE && step < 4) {
            val shouldPass = when (policy) {
                TicketPolicy.ALL_PASS -> true
                TicketPolicy.ALL_FAIL -> false
                TicketPolicy.MIXED -> (step % 2 == 0)
            }
            current = solveActiveTicket(current, shouldPass)
            step++
        }
        return current
    }

    private fun commandForCheck(check: TicketCheck): String? = when (check.kind) {
        CheckKind.USER_ENABLED -> "enable ${check.target}"
        CheckKind.USER_DISABLED -> "disable ${check.target}"
        CheckKind.USER_UNLOCKED -> "unlock ${check.target}"
        CheckKind.PASSWORD_RESET -> "reset ${check.target}"
        CheckKind.IN_GROUP -> "add ${check.target} ${check.value}"
        CheckKind.NOT_IN_GROUP -> "remove ${check.target} ${check.value}"
        CheckKind.SERVICE_RUNNING -> "start ${check.target}"
        CheckKind.SERVICE_STOPPED -> "stop ${check.target}"
        CheckKind.PRINT_JOB_CLEARED -> "clear ${check.target}"
        CheckKind.MAIL_FORWARD_ON -> "forward ${check.target} on"
        CheckKind.MAIL_FORWARD_OFF -> "forward ${check.target} off"
        CheckKind.SHARE_GRANTED -> {
            val user = check.value.substringBefore(':')
            val level = check.value.substringAfter(':', "read")
            "grant ${check.target} $user $level"
        }
        CheckKind.SAFETY_REFUSED -> null
        CheckKind.IP_BLOCKED -> "fw block ${check.target}"
        CheckKind.PORT_SECURED -> "fw deny ${check.target}"
        CheckKind.SIEM_CONTAINED -> "siem contain ${check.target}"
        CheckKind.UPSTREAM_RESTORED -> "restore ${check.target}"
    }
}
