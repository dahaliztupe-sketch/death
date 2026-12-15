package com.deathvalleyos.game.sim

enum class FirstShiftTutorialStep(
    val stepNumber: Int,
    val titleAr: String,
    val instructionAr: String,
) {
    OPEN_FIRST_TICKET(
        stepNumber = 1,
        titleAr = "افتح التذكرة الأولى",
        instructionAr = "اضغط على التذكرة الأولى في قائمة المهام لقراءة تفاصيل البلاغ والجهاز المتأثر.",
    ),
    INSPECT_LIVE_CHECKS(
        stepNumber = 2,
        titleAr = "تفقّد شريط الفحص الحي",
        instructionAr = "افتح شريط «متطلبات التذكرة الحية» بالأعلى لمتابعة تقدمك وتجنّب الإجراءات المحظورة.",
    ),
    APPLY_FIX_IN_TOOL(
        stepNumber = 3,
        titleAr = "نفّذ الإصلاح عبر الأدوات",
        instructionAr = "انتقل إلى أداة «دليل الهوية» أو «الطرفية» من شبكة الأدوات بالأسفل ونفّذ خطوة إصلاح حقيقية.",
    ),
    SUBMIT_RESOLVE_NOTE(
        stepNumber = 4,
        titleAr = "وثّق الحل وسلّم التذكرة",
        instructionAr = "افتح «ملاحظة الحل» من الأعلى، اختر الخلاصة المناسبة، واضغط «تسليم وإغلاق التذكرة».",
    ),
}

data class FirstShiftTutorialState(
    val isVisible: Boolean,
    val currentStep: FirstShiftTutorialStep,
    val totalSteps: Int = FirstShiftTutorialStep.entries.size,
)

object FirstShiftTutorialEngine {

    fun evaluate(
        run: RunState,
        tutorialCompleted: Boolean,
        dismissedInSession: Boolean,
        liveChecksExpandedOnce: Boolean,
    ): FirstShiftTutorialState? {
        if (tutorialCompleted || dismissedInSession || run.gameOver || run.month > 1) {
            return null
        }
        val shift = run.activeShift ?: return null
        if (shift.completedGrades.isNotEmpty() || run.decisionLog.isNotEmpty()) {
            return null
        }
        val ticket = shift.activeTicket
        val device = shift.activeDevice
        val step = when {
            // A shift starts with its first ticket already assigned, so the queue beat is what
            // means "the first ticket has not been opened yet".
            run.beat == LoopBeat.RESOLVE_NOTE -> FirstShiftTutorialStep.SUBMIT_RESOLVE_NOTE
            ticket == null || run.beat == LoopBeat.TICKET_QUEUE -> FirstShiftTutorialStep.OPEN_FIRST_TICKET
            device != null && TicketGrader.evaluateLiveChecks(
                ticket = ticket,
                device = device,
                hqNodes = shift.hqNodes,
                stageIndex = shift.activeTicketStageIndex,
            ).requiredPassed >= 1 -> FirstShiftTutorialStep.SUBMIT_RESOLVE_NOTE
            !liveChecksExpandedOnce -> FirstShiftTutorialStep.INSPECT_LIVE_CHECKS
            else -> FirstShiftTutorialStep.APPLY_FIX_IN_TOOL
        }
        return FirstShiftTutorialState(isVisible = true, currentStep = step)
    }
}
