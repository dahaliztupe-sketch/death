package com.deathvalleyos.game.sim

enum class Chapter(val startMonth: Int, val endMonth: Int, val titleAr: String) {
    GARAGE(1, 12, "المرآب"),
    VALLEY(13, 24, "الوادي"),
    OPEN_DESERT(25, 42, "الصحراء المفتوحة"),
    LEGACY(43, 60, "الإرث"),
}

enum class LoopBeat {
    TICKET_QUEUE,
    TICKET_OPEN,
    SOP_BINDER,
    DEVICE_CONSOLE,
    REMOTE_DESKTOP,
    ADUC_PANEL,
    EMPLOYEE_CHAT,
    FIREWALL_SIEM,
    RESOLVE_NOTE,
    TICKET_GRADE,
    RESULT_PAUSE,
    RESULT_REVEALED,
    CONVERSATION,
    RECEIPT,
    INVESTMENT,
    ECONOMIC_SHOCK,
    BOARD_MEETING,
    EDGE_RESCUE,
    CHAPTER_COMPLETE,
    GAME_OVER,
}

enum class MeterTier {
    HEALTHY,
    WARNING,
    DANGER,
}

enum class Severity {
    CALM,
    STRAIN,
    CRITICAL,
}

enum class FailureEnding(val titleAr: String, val category: String) {
    CASH_DEPLETION("نفاد السيولة", "cash"),
    HEALTH_COLLAPSE("انهيار الصحة الجسدية", "health"),
    MENTAL_COLLAPSE("الاحتراق النفسي", "mental"),
    TEAM_REVOLT("تمرد الفريق ورحيله", "team"),
    MARKET_OBSOLESCENCE("فقدان ملاءمة السوق", "market"),
}

enum class HistoryMark {
    EMPTY_CHAIR,
    FRAMED_MILESTONE,
    RIVAL_BILLBOARD,
    COFFEE_CLUTTER,
    SERVER_PATCH,
}

enum class RivalCounterMoveType {
    CUSTOMER_RETENTION,
    QUALITY_SPRINT,
}

enum class CampaignDifficulty(
    val id: String,
    val labelAr: String,
    val summaryAr: String,
    val startingCashDelta: Int,
    val startingDebtDelta: Int,
    val postureBadgeAr: String,
) {
    STANDARD(
        id = "standard",
        labelAr = "المسار القياسي المتوازن",
        summaryAr = "توازن واقعي يطابق المعايير المرجعية في وادي الموت عبر الفصول الأربعة.",
        startingCashDelta = 0,
        startingDebtDelta = 0,
        postureBadgeAr = "توازن قياسي",
    ),
    GENEROUS_SEED(
        id = "generous_seed",
        labelAr = "تمويل أولي مرن",
        summaryAr = "رصيد تأسيسي أعلى وبداية تقنية أخف لمنح مساحة أوسع للتجريب.",
        startingCashDelta = 35_000,
        startingDebtDelta = -4,
        postureBadgeAr = "سيولة مريحة",
    ),
    BOOTSTRAPPED_STRICT(
        id = "strict_bootstrapped",
        labelAr = "تأسيس تقشّفي صارم",
        summaryAr = "سيولة أقل ودين تقني أشد لاختبار الانضباط التشغيلي الكامل.",
        startingCashDelta = -25_000,
        startingDebtDelta = 6,
        postureBadgeAr = "تحدٍّ صارم",
    ),
}

enum class ProductSprintType(
    val id: String,
    val titleAr: String,
    val summaryAr: String,
    val cashCost: Int,
    val debtDelta: Int,
    val pmfDelta: Int,
    val stabilityDelta: Int,
    val moraleDelta: Int,
) {
    REFACTOR_SPRINT(
        id = "sprint_refactor",
        titleAr = "سباق تنظيف البنية التقنية",
        summaryAr = "يعالج الديون البرمجية المتراكمة ويخفّض أعطال الخادم ويريح الفريق.",
        cashCost = 7_000,
        debtDelta = -12,
        pmfDelta = 0,
        stabilityDelta = 2,
        moraleDelta = 6,
    ),
    QA_HARDENING(
        id = "sprint_qa",
        titleAr = "تدقيق الجودة والاختبارات",
        summaryAr = "يرفع ملاءمة السوق ويقلّص الأخطاء الحرجة أمام العملاء المباشرين.",
        cashCost = 5_000,
        debtDelta = -7,
        pmfDelta = 4,
        stabilityDelta = 0,
        moraleDelta = 4,
    ),
    ARCHITECTURE_STABILIZATION(
        id = "sprint_arch",
        titleAr = "مراجعة الأداء بمجهود القيادة",
        summaryAr = "يخفّض الدين التقني ويرفع الجودة دون سحب نقدي مقابل جهد المؤسِّس.",
        cashCost = 0,
        debtDelta = -9,
        pmfDelta = 2,
        stabilityDelta = -7,
        moraleDelta = 3,
    ),
    AUTOMATION_RUNBOOK(
        id = "sprint_automation",
        titleAr = "دفتر أتمتة الفحوصات والصيانة",
        summaryAr = "يبني سكربتات فحص وإصلاح سريعة تمنح رصيد أتمتة مضاعف في الورديات.",
        cashCost = 4_500,
        debtDelta = -5,
        pmfDelta = 2,
        stabilityDelta = 1,
        moraleDelta = 4,
    ),
}

enum class SpecialistRole(
    val titleAr: String,
    val buffSummaryAr: String,
    val preferredRoomId: String,
) {
    NONE(
        titleAr = "عمليات عامة",
        buffSummaryAr = "يدعم تشغيل المكتب والمهام المشتركة",
        preferredRoomId = "zone_helpdesk",
    ),
    CYBER_ANALYST(
        titleAr = "محلل أمن سيبراني",
        buffSummaryAr = "يعزز كشف التسلل ويبطئ تصاعد الحوادث الأمنية",
        preferredRoomId = "zone_noc_servers",
    ),
    NETWORK_ENGINEER(
        titleAr = "مهندس شبكات وبنية",
        buffSummaryAr = "يحدّ من الأعطال المتسلسلة بين الغرف ويدعم الأتمتة",
        preferredRoomId = "zone_engineering",
    ),
    HELPDESK_LEAD(
        titleAr = "قائد دعم فني",
        buffSummaryAr = "يوسّع مهلة الاستجابة ويرفع دقة تفويض التذاكر",
        preferredRoomId = "zone_helpdesk",
    ),
    SYSTEMS_ARCHITECT(
        titleAr = "مهندس أنظمة وخوادم",
        buffSummaryAr = "يحافظ على استقرار خوادم المالية والملفات والهوية",
        preferredRoomId = "zone_finance_hr",
    ),
}

enum class CampaignMode(
    val id: String,
    val labelAr: String,
    val summaryAr: String,
) {
    STORY(
        id = "story",
        labelAr = "حملة الفصول الأربعة (60 شهراً)",
        summaryAr = "القصة الكاملة عبر أربعة فصول وتوازن الاقتصاد والمنافسين حتى الشهر 60.",
    ),
    ENDLESS_NOC(
        id = "endless_noc",
        labelAr = "مركز العمليات اللانهائي (NOC)",
        summaryAr = "موجات حوادث متولّدة تتصاعد صعوبتها شهراً بعد شهر مع تهديدات عابرة للغرف.",
    ),
}

