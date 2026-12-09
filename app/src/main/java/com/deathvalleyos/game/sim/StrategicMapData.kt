package com.deathvalleyos.game.sim

import com.deathvalleyos.game.i18n.TagAr

data class StrategicLocationSpec(
    val id: String,
    val nameAr: String,
    val shortNameAr: String,
    val regionTypeAr: String,
    val chapter: Chapter,
    val minMonth: Int,
    val minPmf: Int,
    val expansionCost: Int,
    val immediatePmfDelta: Int,
    val immediateDebtDelta: Int,
    val immediateRepDelta: Int,
    val rivalShareDelta: Int,
    val monthlyRevenueBonus: Int,
    val monthlyBurnCost: Int,
    val xFraction: Float,
    val yFraction: Float,
    val strategicRoleAr: String,
    val expansionBenefitAr: String,
)

data class ExpansionFootprintSummary(
    val activeCount: Int,
    val totalCount: Int,
    val totalMonthlyRevenueBonus: Int,
    val totalMonthlyBurnCost: Int,
    val netMonthlyImpact: Int,
    val coveragePercent: Int,
)

object StrategicMapData {
    const val STARTER_LOCATION_ID = "loc_garage_hub"

    val locations: List<StrategicLocationSpec> = listOf(
        StrategicLocationSpec(
            id = STARTER_LOCATION_ID,
            nameAr = "المقر التأسيسي — حي الابتكار",
            shortNameAr = "حي الابتكار",
            regionTypeAr = "مركز التأسيس",
            chapter = Chapter.GARAGE,
            minMonth = 1,
            minPmf = 0,
            expansionCost = 0,
            immediatePmfDelta = 0,
            immediateDebtDelta = 0,
            immediateRepDelta = 0,
            rivalShareDelta = 0,
            monthlyRevenueBonus = 0,
            monthlyBurnCost = 0,
            xFraction = 0.20f,
            yFraction = 0.58f,
            strategicRoleAr = "نقطة الانطلاق الأولى حيث تتجمع فرق التطوير وتُدار تجارب العملاء المباشرة.",
            expansionBenefitAr = "مقر القيادة الدائم للشركة ويربط بقية المواقع الإقليمية.",
        ),
        StrategicLocationSpec(
            id = "loc_logistics_corridor",
            nameAr = "ممر الميناء واللوجستيات",
            shortNameAr = "ممر الميناء",
            regionTypeAr = "بوابة توريد",
            chapter = Chapter.GARAGE,
            minMonth = 3,
            minPmf = 18,
            expansionCost = 14_000,
            immediatePmfDelta = 5,
            immediateDebtDelta = 0,
            immediateRepDelta = 3,
            rivalShareDelta = -2,
            monthlyRevenueBonus = 1_100,
            monthlyBurnCost = 450,
            xFraction = 0.80f,
            yFraction = 0.28f,
            strategicRoleAr = "محطة شحن وتعاقد مبكر تربط المنتج بشركات التوزيع الساحلية.",
            expansionBenefitAr = "تفتح إيراداً شهرياً ثابتاً من عقود التوريد وترفع ملاءمة السوق.",
        ),
        StrategicLocationSpec(
            id = "loc_cloud_oasis",
            nameAr = "واحة البيانات والخوادم",
            shortNameAr = "واحة البيانات",
            regionTypeAr = "بنية تقنية",
            chapter = Chapter.GARAGE,
            minMonth = 6,
            minPmf = 22,
            expansionCost = 16_000,
            immediatePmfDelta = 4,
            immediateDebtDelta = -10,
            immediateRepDelta = 2,
            rivalShareDelta = -1,
            monthlyRevenueBonus = 950,
            monthlyBurnCost = 400,
            xFraction = 0.50f,
            yFraction = 0.24f,
            strategicRoleAr = "مركز استضافة قريب يخفّض الأعطال الحرجة ويحسّن سرعة الخدمة.",
            expansionBenefitAr = "يقلّص الدين التقني فوراً ويمنح استقراراً مستمراً للبنية التحتية.",
        ),
        StrategicLocationSpec(
            id = "loc_capital_financial",
            nameAr = "الحي المالي والعاصمة",
            shortNameAr = "الحي المالي",
            regionTypeAr = "عاصمة الأعمال",
            chapter = Chapter.VALLEY,
            minMonth = 13,
            minPmf = 30,
            expansionCost = 24_000,
            immediatePmfDelta = 7,
            immediateDebtDelta = 0,
            immediateRepDelta = 5,
            rivalShareDelta = -3,
            monthlyRevenueBonus = 2_100,
            monthlyBurnCost = 900,
            xFraction = 0.80f,
            yFraction = 0.66f,
            strategicRoleAr = "مركز العقود الكبرى والمؤسسات المالية ذات الدورات الطويلة.",
            expansionBenefitAr = "يضاعف العائد الشهري المتكرر ويعزز حضور الشركة أمام المنافسين.",
        ),
        StrategicLocationSpec(
            id = "loc_desert_foundry",
            nameAr = "واحة التصنيع والتقنية العميقة",
            shortNameAr = "المركز الصناعي",
            regionTypeAr = "منطقة صناعية",
            chapter = Chapter.OPEN_DESERT,
            minMonth = 25,
            minPmf = 40,
            expansionCost = 34_000,
            immediatePmfDelta = 8,
            immediateDebtDelta = -8,
            immediateRepDelta = 4,
            rivalShareDelta = -3,
            monthlyRevenueBonus = 3_200,
            monthlyBurnCost = 1_350,
            xFraction = 0.22f,
            yFraction = 0.24f,
            strategicRoleAr = "مختبر تكامل صناعي واسع النطاق يخدم شراكات التشغيل الثقيل.",
            expansionBenefitAr = "يخفض كلفة الأعطال المتراكمة ويدعم توسع الإيرادات في الصحراء المفتوحة.",
        ),
        StrategicLocationSpec(
            id = "loc_regional_exchange",
            nameAr = "البوابة الإقليمية الكبرى",
            shortNameAr = "البوابة الإقليمية",
            regionTypeAr = "توسع إقليمي",
            chapter = Chapter.LEGACY,
            minMonth = 43,
            minPmf = 50,
            expansionCost = 48_000,
            immediatePmfDelta = 10,
            immediateDebtDelta = 0,
            immediateRepDelta = 8,
            rivalShareDelta = -5,
            monthlyRevenueBonus = 4_800,
            monthlyBurnCost = 1_900,
            xFraction = 0.50f,
            yFraction = 0.78f,
            strategicRoleAr = "المحطة العليا للتصدير والهيمنة على الحصة السوقية الإقليمية.",
            expansionBenefitAr = "يقضم حصة المنافس المباشر ويرسّخ إرث الشركة عبر الأسواق المجاورة.",
        ),
    )

    fun findById(id: String): StrategicLocationSpec? = locations.firstOrNull { it.id == id }

    fun totalMonthlyRevenueBonus(expandedIds: List<String>): Int =
        expandedIds.distinct().sumOf { findById(it)?.monthlyRevenueBonus ?: 0 }

    fun totalMonthlyBurnCost(expandedIds: List<String>): Int =
        expandedIds.distinct().sumOf { findById(it)?.monthlyBurnCost ?: 0 }

    fun summarizeFootprint(expandedIds: List<String>): ExpansionFootprintSummary {
        val active = expandedIds.distinct().filter { findById(it) != null }
        val rev = totalMonthlyRevenueBonus(active)
        val burn = totalMonthlyBurnCost(active)
        val coverage = ((active.size * 100) / locations.size.coerceAtLeast(1)).coerceIn(0, 100)
        return ExpansionFootprintSummary(
            activeCount = active.size,
            totalCount = locations.size,
            totalMonthlyRevenueBonus = rev,
            totalMonthlyBurnCost = burn,
            netMonthlyImpact = rev - burn,
            coveragePercent = coverage,
        )
    }

    fun formatImmediateImpactAr(spec: StrategicLocationSpec): String {
        val parts = buildList {
            if (spec.immediatePmfDelta != 0) add("+${TagAr.bidiIsolate(spec.immediatePmfDelta.toString())} سوق")
            if (spec.immediateDebtDelta != 0) add("${TagAr.bidiIsolate(spec.immediateDebtDelta.toString())} دين تقني")
            if (spec.immediateRepDelta != 0) add("+${TagAr.bidiIsolate(spec.immediateRepDelta.toString())} سمعة")
            if (spec.rivalShareDelta != 0) add("${TagAr.bidiIsolate(spec.rivalShareDelta.toString())}% حصة المنافس")
        }
        return if (parts.isEmpty()) "موقع تأسيس أساسي" else parts.joinToString(" • ")
    }
}
