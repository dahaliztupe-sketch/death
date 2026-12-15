package com.deathvalleyos.game.sim

import com.deathvalleyos.game.i18n.TagAr

data class ClientContractSpec(
    val id: String,
    val clientNameAr: String,
    val sectorAr: String,
    val monthlyRevenue: Int,
    val minAvgScore: Int,
    val penaltyCash: Int,
    val durationMonths: Int,
    val minChapter: Chapter,
)

data class SecurityGearSpec(
    val id: String,
    val titleAr: String,
    val summaryAr: String,
    val costCash: Int,
    val monthlyBurn: Int,
    val minChapter: Chapter,
    val spreadMitigationPercent: Int,
    val automationCreditBonus: Int = 0,
)

object ContractsAndGearData {

    const val MAX_ACTIVE_CONTRACTS = 2

    val availableContracts: List<ClientContractSpec> = listOf(
        ClientContractSpec(
            id = "contract_oasis_retail",
            clientNameAr = "متاجر الواحة المحلية",
            sectorAr = "التجزئة ونقاط البيع",
            monthlyRevenue = 3_200,
            minAvgScore = 70,
            penaltyCash = 1_800,
            durationMonths = 3,
            minChapter = Chapter.GARAGE,
        ),
        ClientContractSpec(
            id = "contract_alwadi_clinic",
            clientNameAr = "عيادات الوادي التخصصية",
            sectorAr = "الرعاية الصحية والملفات",
            monthlyRevenue = 4_400,
            minAvgScore = 75,
            penaltyCash = 2_600,
            durationMonths = 4,
            minChapter = Chapter.GARAGE,
        ),
        ClientContractSpec(
            id = "contract_delta_logistics",
            clientNameAr = "شركة المسار اللوجستي",
            sectorAr = "النقل والمستودعات",
            monthlyRevenue = 5_800,
            minAvgScore = 78,
            penaltyCash = 3_400,
            durationMonths = 4,
            minChapter = Chapter.VALLEY,
        ),
        ClientContractSpec(
            id = "contract_qimam_fintech",
            clientNameAr = "قمم للمدفوعات الرقمية",
            sectorAr = "التقنية المالية والأمن",
            monthlyRevenue = 7_600,
            minAvgScore = 82,
            penaltyCash = 4_800,
            durationMonths = 5,
            minChapter = Chapter.OPEN_DESERT,
        ),
        ClientContractSpec(
            id = "contract_sovereign_cloud",
            clientNameAr = "ائتلاف السحابة الإقليمية",
            sectorAr = "البنية التحتية الحرجة",
            monthlyRevenue = 9_800,
            minAvgScore = 86,
            penaltyCash = 6_200,
            durationMonths = 6,
            minChapter = Chapter.LEGACY,
        ),
    )

    val securityGearCatalog: List<SecurityGearSpec> = listOf(
        SecurityGearSpec(
            id = "gear_ids_sensors",
            titleAr = "مجسّات كشف التسلل الشبكي",
            summaryAr = "تراقب حركة المرور بين غرف المقر وتخفّض احتمال انتشار التهديدات بنسبة 22%.",
            costCash = 6_500,
            monthlyBurn = 600,
            minChapter = Chapter.GARAGE,
            spreadMitigationPercent = 22,
            automationCreditBonus = 0,
        ),
        SecurityGearSpec(
            id = "gear_fw_auto_patch",
            titleAr = "مرقّع جدار الحماية التلقائي",
            summaryAr = "يسدّ الثغرات المتكررة ويمنح +1 رصيد أتمتة شهرياً مع خفض الانتشار 18%.",
            costCash = 8_000,
            monthlyBurn = 750,
            minChapter = Chapter.GARAGE,
            spreadMitigationPercent = 18,
            automationCreditBonus = 1,
        ),
        SecurityGearSpec(
            id = "gear_zerotrust_nac",
            titleAr = "بوابة التحقق الصفري للغرف",
            summaryAr = "تقيد الحركة الجانبية بين الأقسام وتخفّض الانتشار بنسبة 28%.",
            costCash = 13_500,
            monthlyBurn = 1_100,
            minChapter = Chapter.VALLEY,
            spreadMitigationPercent = 28,
            automationCreditBonus = 0,
        ),
        SecurityGearSpec(
            id = "gear_redundant_spine",
            titleAr = "مبدّلات العمود الفقري المزدوجة",
            summaryAr = "تعزز صمود عقدة الهوية المركزية وتخفّض الانتشار 25% وتضيف +1 رصيد أتمتة.",
            costCash = 18_000,
            monthlyBurn = 1_400,
            minChapter = Chapter.OPEN_DESERT,
            spreadMitigationPercent = 25,
            automationCreditBonus = 1,
        ),
        SecurityGearSpec(
            id = "gear_hsm_vault",
            titleAr = "خزنة المفاتيح والنسخ المعزول",
            summaryAr = "تؤمّن مفاتيح المؤسسة بأقصى درجة وتخفّض الانتشار 30% مع +1 أتمتة.",
            costCash = 22_000,
            monthlyBurn = 1_600,
            minChapter = Chapter.LEGACY,
            spreadMitigationPercent = 30,
            automationCreditBonus = 1,
        ),
    )

    fun findContractById(id: String): ClientContractSpec? =
        availableContracts.firstOrNull { it.id == id }

    fun findGearById(id: String): SecurityGearSpec? =
        securityGearCatalog.firstOrNull { it.id == id }

    fun totalSpreadMitigationPercent(installedIds: List<String>): Int =
        securityGearCatalog
            .filter { it.id in installedIds }
            .sumOf { it.spreadMitigationPercent }
            .coerceIn(0, 85)

    fun totalMonthlyGearBurn(installedIds: List<String>): Int =
        securityGearCatalog
            .filter { it.id in installedIds }
            .sumOf { it.monthlyBurn }

    fun totalMonthlyAutomationBonus(installedIds: List<String>): Int =
        securityGearCatalog
            .filter { it.id in installedIds }
            .sumOf { it.automationCreditBonus }

    fun pickLiveTeamRequest(state: RunState): TeamLiveRequest? {
        val employees = state.activeEmployees()
        if (employees.isEmpty()) return null
        val pickIdx = Mulberry32.nextInt(state.rngState, employees.size).value
        val emp = employees.maxByOrNull { it.fatigue }?.takeIf { it.fatigue >= 45 } ?: employees[pickIdx]
        val reqId = "req_m${state.month}_${emp.id}"
        if (reqId in state.resolvedTeamRequestIds) return null

        val templateIdx = (state.month + pickIdx) % 3
        return when (templateIdx) {
            0 -> TeamLiveRequest(
                id = reqId,
                personId = emp.id,
                personNameAr = emp.nameAr,
                titleAr = "طلب دعم ومعدات من ${emp.nameAr}",
                bodyAr = "يشير ${emp.nameAr} إلى ضغط الورديات في ${SpecialistRecruitmentData.roomTitleAr(emp.assignedRoomId)} ويقترح تخصيص ميزانية أدوات مساعدة.",
                optionALabelAr = "اعتماد الأدوات (${TagAr.formatCurrencyAr(1_800)}): -25 إرهاق، +8 معنويات، +20 خبرة",
                optionACashCost = 1_800,
                optionAFatigueDelta = -25,
                optionAMoraleDelta = 8,
                optionAXpBonus = 20,
                optionBLabelAr = "مواصلة بالوضع الحالي: ضغط إضافي (+12 إرهاق، +15 خبرة)",
                optionBCashCost = 0,
                optionBFatigueDelta = 12,
                optionBMoraleDelta = -6,
                optionBXpBonus = 15,
            )
            1 -> TeamLiveRequest(
                id = reqId,
                personId = emp.id,
                personNameAr = emp.nameAr,
                titleAr = "مبادرة تدريب عملي يقترحها ${emp.nameAr}",
                bodyAr = "يرغب ${emp.nameAr} في تطبيق معمل محاكاة مصغّر للأعطال المترابطة قبل تصاعد الوردية القادمة.",
                optionALabelAr = "تمويل المعمل (${TagAr.formatCurrencyAr(2_200)}): +35 خبرة، +6 معنويات",
                optionACashCost = 2_200,
                optionAFatigueDelta = 5,
                optionAMoraleDelta = 6,
                optionAXpBonus = 35,
                optionBLabelAr = "تأجيل المعمل وتوزيع جدول مناوبة مرن (-15 إرهاق)",
                optionBCashCost = 0,
                optionBFatigueDelta = -15,
                optionBMoraleDelta = 2,
                optionBXpBonus = 5,
            )
            else -> TeamLiveRequest(
                id = reqId,
                personId = emp.id,
                personNameAr = emp.nameAr,
                titleAr = "استراحة تنشيطية للفريق بإشراف ${emp.nameAr}",
                bodyAr = "مع تسارع الحوادث هذا الشهر، يطلب ${emp.nameAr} وقتاً قصيراً لتصفية التراكم وتحديث الأدلة.",
                optionALabelAr = "رعاية جلسة الاستشفاء (${TagAr.formatCurrencyAr(1_200)}): -30 إرهاق، +10 معنويات",
                optionACashCost = 1_200,
                optionAFatigueDelta = -30,
                optionAMoraleDelta = 10,
                optionAXpBonus = 15,
                optionBLabelAr = "التركيز على تسريع الإنجاز (+18 إرهاق، +25 خبرة)",
                optionBCashCost = 0,
                optionBFatigueDelta = 18,
                optionBMoraleDelta = -7,
                optionBXpBonus = 25,
            )
        }
    }
}
