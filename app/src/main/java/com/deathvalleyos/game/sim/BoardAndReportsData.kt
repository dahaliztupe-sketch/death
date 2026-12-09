package com.deathvalleyos.game.sim

import com.deathvalleyos.game.i18n.TagAr
import com.squareup.moshi.JsonClass

enum class BoardVerdict(val labelAr: String) {
    EXCEPTIONAL("أداء استثنائي"),
    SOLID("نمو متزن"),
    CAUTIOUS("حذر مالي"),
    AT_RISK("تحت المساءلة"),
}

enum class NegotiationStance(
    val id: String,
    val labelAr: String,
    val descriptionAr: String,
) {
    FAIR_ROUND(
        id = "negotiate_fair",
        labelAr = "قبول التقييم العادل وجولة التمويل",
        descriptionAr = "ضخ سيولة متوازنة وفق تقييم المجلس الحالي مقابل تنازل مدروس عن الحصة.",
    ),
    BOLD_VALUATION(
        id = "negotiate_bold",
        labelAr = "تفاوض جريء لرفع التقييم",
        descriptionAr = "المطالبة بتمويل أكبر وحصة أقل؛ يتوقف النجاح على ثقة المجلس وسمعة المؤسِّس.",
    ),
    VENTURE_DEBT(
        id = "negotiate_bridge",
        labelAr = "تسهيل تمويلي مرحلي دون بيع حصص",
        descriptionAr = "زيادة رأس المال الفوري عبر تمويل مشروط يضيف التزاماً شهرياً دون تخفيف الملكية.",
    ),
    BOOTSTRAP_HOLD(
        id = "negotiate_bootstrap",
        labelAr = "رفض التمويل والاحتفاظ بالملكية",
        descriptionAr = "تأجيل زيادة رأس المال لتعزيز استقلالية القرار ومعنويات الفريق والسمعة.",
    ),
}

@JsonClass(generateAdapter = true)
data class InvestorProfile(
    val id: String,
    val nameAr: String,
    val firmAr: String,
    val focusAr: String,
    val confidence: Int,
    val stanceNoteAr: String,
)

@JsonClass(generateAdapter = true)
data class QuarterlyFinancialReport(
    val quarterNumber: Int,
    val startMonth: Int,
    val endMonth: Int,
    val chapter: Chapter,
    val totalRevenue: Int,
    val totalBurn: Int,
    val netProfit: Int,
    val endingCash: Int,
    val pmfAtClose: Int,
    val techDebtAtClose: Int,
    val founderStability: Int,
    val valuationEstimate: Int,
    val investorConfidence: Int,
    val verdict: BoardVerdict,
    val boardSummaryAr: String,
    val negotiationCompleted: Boolean = false,
    val chosenStanceId: String? = null,
    val capitalRaised: Int = 0,
    val equityDilutedPercent: Int = 0,
    val negotiationOutcomeAr: String = "",
)

@JsonClass(generateAdapter = true)
data class BoardMeetingSession(
    val quarterNumber: Int,
    val report: QuarterlyFinancialReport,
    val investors: List<InvestorProfile>,
    val recommendedRaiseCash: Int,
    val fairDilutionPercent: Int,
    val boldRaiseCash: Int,
    val boldDilutionPercent: Int,
    val boldSuccessChancePercent: Int,
    val bridgeCash: Int,
    val bridgeMonthlyBurnDelta: Int,
)

object BoardAndReportsData {
    const val INITIAL_INVESTOR_EQUITY_PERCENT = 10
    const val MAX_INVESTOR_EQUITY_PERCENT = 75

    fun quarterForMonth(month: Int): Int = ((month - 1).coerceAtLeast(0) / 3) + 1

    fun quarterTitleAr(quarterNumber: Int): String =
        "الربع ${TagAr.bidiIsolate(quarterNumber.toString())}"

    fun quarterRangeAr(startMonth: Int, endMonth: Int): String =
        "الأشهر ${TagAr.bidiIsolate(startMonth.toString())}–${TagAr.bidiIsolate(endMonth.toString())}"
}
