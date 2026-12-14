package com.deathvalleyos.game.sim

import com.deathvalleyos.game.i18n.TagAr
import com.squareup.moshi.JsonClass

enum class MissionCadence(val labelAr: String) {
    MONTHLY("شهادة شهرية"),
    ANNUAL("هدف سنوي"),
}

enum class MissionMetricType {
    NET_PROFIT,
    CASH_RESERVE,
    PMF_SCORE,
    TECH_DEBT_MAX,
    FOUNDER_STABILITY,
    EXPANDED_LOCATIONS,
    MONTHLY_REVENUE,
}

@JsonClass(generateAdapter = true)
data class MissionReward(
    val cash: Int = 0,
    val pmf: Int = 0,
    val techDebt: Int = 0,
    val health: Int = 0,
    val mental: Int = 0,
    val reputation: Int = 0,
    val summaryAr: String,
)

data class StrategicMissionSpec(
    val id: String,
    val cadence: MissionCadence,
    val titleAr: String,
    val descriptionAr: String,
    val periodLabelAr: String,
    val minMonth: Int,
    val maxMonth: Int,
    val metricType: MissionMetricType,
    val targetValue: Int,
    val reward: MissionReward,
)

object MissionsData {

    val allMissions: List<StrategicMissionSpec> = listOf(
        // Monthly Certifications
        StrategicMissionSpec(
            id = "mission_m_lean_ops",
            cadence = MissionCadence.MONTHLY,
            titleAr = "شهادة انضباط البنية التقنية",
            descriptionAr = "حافظ على الدين التقني عند 20 نقطة أو أقل عبر قرارات الصيانة المبكرة.",
            periodLabelAr = "شهادة شهرية • بدءاً من الشهر 1",
            minMonth = 1,
            maxMonth = 60,
            metricType = MissionMetricType.TECH_DEBT_MAX,
            targetValue = 20,
            reward = MissionReward(
                cash = 6_000,
                reputation = 2,
                summaryAr = "+6,000 وحدة • +2 سمعة",
            ),
        ),
        StrategicMissionSpec(
            id = "mission_m_market_fit",
            cadence = MissionCadence.MONTHLY,
            titleAr = "شهادة ملاءمة السوق وجودة الدعم",
            descriptionAr = "ارفع مؤشر ملاءمة السوق إلى 28 نقطة على الأقل للاستعداد للتوسع.",
            periodLabelAr = "شهادة شهرية • بدءاً من الشهر 2",
            minMonth = 2,
            maxMonth = 60,
            metricType = MissionMetricType.PMF_SCORE,
            targetValue = 28,
            reward = MissionReward(
                cash = 8_000,
                health = 3,
                mental = 3,
                summaryAr = "+8,000 وحدة • +3 ثبات",
            ),
        ),
        StrategicMissionSpec(
            id = "mission_m_positive_cashflow",
            cadence = MissionCadence.MONTHLY,
            titleAr = "شهادة الاستدامة المالية والتشغيلية",
            descriptionAr = "حقق صافي ربح شهري موجب يغطي الإيجار والرواتب والمصاريف.",
            periodLabelAr = "شهادة شهرية • بدءاً من الشهر 4",
            minMonth = 4,
            maxMonth = 60,
            metricType = MissionMetricType.NET_PROFIT,
            targetValue = 1,
            reward = MissionReward(
                cash = 12_000,
                pmf = 4,
                summaryAr = "+12,000 وحدة • +4 سوق",
            ),
        ),
        StrategicMissionSpec(
            id = "mission_m_resilient_founder",
            cadence = MissionCadence.MONTHLY,
            titleAr = "شهادة قيادة العمليات ومنع الاحتراق",
            descriptionAr = "أنهِ الشهر بثبات مؤسس يبلغ 75% على الأقل لحماية وتيرة التنفيذ.",
            periodLabelAr = "شهادة شهرية • بدءاً من الشهر 6",
            minMonth = 6,
            maxMonth = 60,
            metricType = MissionMetricType.FOUNDER_STABILITY,
            targetValue = 75,
            reward = MissionReward(
                cash = 7_500,
                techDebt = -4,
                summaryAr = "+7,500 وحدة • -4 دين تقني",
            ),
        ),

        // Annual Objectives across the 5-year (60-month) campaign
        StrategicMissionSpec(
            id = "mission_y1_foundation",
            cadence = MissionCadence.ANNUAL,
            titleAr = "هدف السنة الأولى: قاعدة المرآب",
            descriptionAr = "الوصول إلى ملاءمة سوق 32+ مع الحفاظ على سيولة تفوق 95,000 وحدة.",
            periodLabelAr = "السنة 1 (الأشهر 1–12)",
            minMonth = 1,
            maxMonth = 12,
            metricType = MissionMetricType.PMF_SCORE,
            targetValue = 32,
            reward = MissionReward(
                cash = 16_000,
                pmf = 4,
                reputation = 4,
                summaryAr = "+16,000 وحدة • +4 سوق • +4 سمعة",
            ),
        ),
        StrategicMissionSpec(
            id = "mission_y2_network",
            cadence = MissionCadence.ANNUAL,
            titleAr = "هدف السنة الثانية: التوسع الجغرافي",
            descriptionAr = "تفعيل موقعين استراتيجيين على الأقل ضمن خريطة القيادة.",
            periodLabelAr = "السنة 2 (الأشهر 13–24)",
            minMonth = 13,
            maxMonth = 24,
            metricType = MissionMetricType.EXPANDED_LOCATIONS,
            targetValue = 2,
            reward = MissionReward(
                cash = 22_000,
                techDebt = -6,
                reputation = 5,
                summaryAr = "+22,000 وحدة • -6 دين تقني • +5 سمعة",
            ),
        ),
        StrategicMissionSpec(
            id = "mission_y3_scale_rev",
            cadence = MissionCadence.ANNUAL,
            titleAr = "هدف السنة الثالثة: قفزة الإيراد",
            descriptionAr = "بلوغ إيراد شهري قدره 24,000 وحدة أو أكثر عبر المنتج والشبكة.",
            periodLabelAr = "السنة 3 (الأشهر 25–36)",
            minMonth = 25,
            maxMonth = 36,
            metricType = MissionMetricType.MONTHLY_REVENUE,
            targetValue = 24_000,
            reward = MissionReward(
                cash = 28_000,
                pmf = 5,
                health = 5,
                mental = 5,
                summaryAr = "+28,000 وحدة • +5 سوق • +5 ثبات",
            ),
        ),
        StrategicMissionSpec(
            id = "mission_y4_team_network",
            cadence = MissionCadence.ANNUAL,
            titleAr = "هدف السنة الرابعة: الانتشار الإقليمي",
            descriptionAr = "تشغيل 4 مواقع استراتيجية على الأقل عبر الصحراء المفتوحة.",
            periodLabelAr = "السنة 4 (الأشهر 37–48)",
            minMonth = 37,
            maxMonth = 48,
            metricType = MissionMetricType.EXPANDED_LOCATIONS,
            targetValue = 4,
            reward = MissionReward(
                cash = 34_000,
                techDebt = -8,
                reputation = 6,
                summaryAr = "+34,000 وحدة • -8 دين تقني • +6 سمعة",
            ),
        ),
        StrategicMissionSpec(
            id = "mission_y5_legacy_peak",
            cadence = MissionCadence.ANNUAL,
            titleAr = "هدف السنة الخامسة: قمة الإرث",
            descriptionAr = "ترسيخ ملاءمة سوق تبلغ 65 نقطة على الأقل في مرحلة الإرث.",
            periodLabelAr = "السنة 5 (الأشهر 49–60)",
            minMonth = 49,
            maxMonth = 60,
            metricType = MissionMetricType.PMF_SCORE,
            targetValue = 65,
            reward = MissionReward(
                cash = 50_000,
                reputation = 10,
                health = 8,
                mental = 8,
                summaryAr = "+50,000 وحدة • +10 سمعة • +8 ثبات",
            ),
        ),
    )

    fun findById(id: String): StrategicMissionSpec? = allMissions.firstOrNull { it.id == id }

    fun currentMetricValue(state: RunState, spec: StrategicMissionSpec): Int = when (spec.metricType) {
        MissionMetricType.NET_PROFIT -> state.monthlyRevenue - state.monthlyBurn
        MissionMetricType.CASH_RESERVE -> state.cash
        MissionMetricType.PMF_SCORE -> state.productMarketFit
        MissionMetricType.TECH_DEBT_MAX -> state.techDebt
        MissionMetricType.FOUNDER_STABILITY -> state.founder.stability
        MissionMetricType.EXPANDED_LOCATIONS -> state.expandedLocationIds.distinct().size
        MissionMetricType.MONTHLY_REVENUE -> state.monthlyRevenue
    }

    fun isConditionMet(state: RunState, spec: StrategicMissionSpec): Boolean {
        if (state.month < spec.minMonth) return false
        val value = currentMetricValue(state, spec)
        val baseMet = when (spec.metricType) {
            MissionMetricType.TECH_DEBT_MAX -> value <= spec.targetValue
            else -> value >= spec.targetValue
        }
        return if (spec.id == "mission_y1_foundation") {
            baseMet && state.cash >= 95_000
        } else {
            baseMet
        }
    }

    fun progressFraction(state: RunState, spec: StrategicMissionSpec): Float {
        if (spec.id in state.claimedMissionIds || isConditionMet(state, spec)) return 1f
        val value = currentMetricValue(state, spec)
        return when (spec.metricType) {
            MissionMetricType.TECH_DEBT_MAX -> {
                if (value <= spec.targetValue) 1f else (spec.targetValue.toFloat() / value.coerceAtLeast(1)).coerceIn(0.08f, 0.95f)
            }
            MissionMetricType.NET_PROFIT -> {
                val burn = state.monthlyBurn.coerceAtLeast(1)
                (state.monthlyRevenue.toFloat() / burn).coerceIn(0.05f, 0.98f)
            }
            else -> (value.toFloat() / spec.targetValue.coerceAtLeast(1)).coerceIn(0.05f, 0.98f)
        }
    }

    fun progressLabelAr(state: RunState, spec: StrategicMissionSpec): String {
        val current = currentMetricValue(state, spec)
        return when (spec.metricType) {
            MissionMetricType.TECH_DEBT_MAX ->
                "الدين الحالي: ${TagAr.bidiIsolate(current.toString())} / الهدف <= ${TagAr.bidiIsolate(spec.targetValue.toString())}"
            MissionMetricType.NET_PROFIT ->
                "الصافي الشهري: ${TagAr.formatCurrencyAr(current)}"
            MissionMetricType.CASH_RESERVE, MissionMetricType.MONTHLY_REVENUE ->
                "${TagAr.formatCurrencyAr(current)} / ${TagAr.formatCurrencyAr(spec.targetValue)}"
            else ->
                "${TagAr.bidiIsolate(current.toString())} / ${TagAr.bidiIsolate(spec.targetValue.toString())}"
        }
    }
}
