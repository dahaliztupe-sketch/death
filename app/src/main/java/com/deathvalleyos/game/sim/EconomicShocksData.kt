package com.deathvalleyos.game.sim

import com.squareup.moshi.JsonClass

enum class EconomicShockCategory(val labelAr: String) {
    INFLATION("تضخم مفاجئ"),
    REGULATION("تغييرات تشريعية"),
    ENERGY("أزمة طاقة"),
    CREDIT("انكماش الائتمان"),
    SUPPLY_CHAIN("اضطراب الإمدادات"),
    CURRENCY("تقلّب الصرف"),
}

@JsonClass(generateAdapter = true)
data class EconomicShockOption(
    val id: String,
    val labelAr: String,
    val effectSummaryAr: String,
    val outcomeLineAr: String,
    val delta: MeterDelta,
    val burnDelta: Int = 0,
    val severity: Severity,
)

@JsonClass(generateAdapter = true)
data class EconomicShockEvent(
    val id: String,
    val category: EconomicShockCategory,
    val titleAr: String,
    val descriptionAr: String,
    val urgencyNoteAr: String,
    val options: List<EconomicShockOption>,
    val timeoutFallbackIndex: Int = 1,
)

object EconomicShocksData {

    val allShocks: List<EconomicShockEvent> = listOf(
        EconomicShockEvent(
            id = "shock_inflation",
            category = EconomicShockCategory.INFLATION,
            titleAr = "موجة تضخم مفاجئة في السوق",
            descriptionAr = "ارتفعت أسعار الخدمات السحابية ومستلزمات التشغيل بنسبة حادة هذا الصباح؛ تأخير التحرّك سيستنزف سيولة الشركة سريعاً.",
            urgencyNoteAr = "قرار مالي عاجل خلال ثوانٍ لحماية عمر السيولة",
            options = listOf(
                EconomicShockOption(
                    id = "inf_absorb",
                    labelAr = "امتصاص التضخم من الاحتياطي وتثبيت الأسعار",
                    effectSummaryAr = "-12,000 وحدة سيولة • +3 سوق • +3 سمعة",
                    outcomeLineAr = "تحمّلت الشركة فارق التضخم مؤقتاً فارتفع ولاء العملاء واستقرت الحصة السوقية.",
                    delta = MeterDelta(cash = -12_000, pmf = 3, reputation = 3),
                    severity = Severity.STRAIN,
                ),
                EconomicShockOption(
                    id = "inf_reprice",
                    labelAr = "رفع الأسعار فوراً وتقليص الحرق الشهري",
                    effectSummaryAr = "+6,000 وحدة سيولة • -4 سوق • +400 حرق",
                    outcomeLineAr = "حافظت الخزينة على تدفقها الفوري رغم تذمر شريحة من العملاء السعريين.",
                    delta = MeterDelta(cash = 6_000, pmf = -4, teamMorale = -2),
                    burnDelta = 400,
                    severity = Severity.STRAIN,
                ),
                EconomicShockOption(
                    id = "inf_cut_perks",
                    labelAr = "إعادة جدولة عقود الموردين وتقشف تشغيلي",
                    effectSummaryAr = "-4,000 وحدة سيولة • -4 معنويات • -3 دين تقني",
                    outcomeLineAr = "تمّت مراجعة العقود وإيقاف الهدر، لكن الفريق شعر بضغط التقشف المفاجئ.",
                    delta = MeterDelta(cash = -4_000, techDebt = -3, teamMorale = -4, mental = -3),
                    severity = Severity.CALM,
                ),
            ),
            timeoutFallbackIndex = 1,
        ),
        EconomicShockEvent(
            id = "shock_regulation",
            category = EconomicShockCategory.REGULATION,
            titleAr = "تغييرات تشريعية وضريبية فورية",
            descriptionAr = "صدرت لائحة تنظيمية جديدة لحماية البيانات ورسوم التراخيص تلزم الشركات بالتكيّف قبل إقفال دورة الشهر.",
            urgencyNoteAr = "تحرّك تشريعي مصيري لتفادي الغرامات والإيقاف",
            options = listOf(
                EconomicShockOption(
                    id = "reg_comply",
                    labelAr = "الامتثال الكامل وتحديث الضوابط فوراً",
                    effectSummaryAr = "-11,000 وحدة سيولة • +5 سمعة • -4 دين تقني",
                    outcomeLineAr = "استوفت الشركة الشروط التنظيمية مبكراً وحظيت بثقة الشركاء المؤسسيين.",
                    delta = MeterDelta(cash = -11_000, techDebt = -4, reputation = 5),
                    severity = Severity.CALM,
                ),
                EconomicShockOption(
                    id = "reg_workaround",
                    labelAr = "تعديل المسار التقني سريعاً لتفادي الرسوم",
                    effectSummaryAr = "+8 دين تقني • -3 سوق • -4 ثبات نفسي",
                    outcomeLineAr = "نجت الخزينة من دفع الرسوم الفورية لكن الترقيع البرمجي رفع الدين التقني.",
                    delta = MeterDelta(pmf = -3, techDebt = 8, mental = -4),
                    severity = Severity.CRITICAL,
                ),
                EconomicShockOption(
                    id = "reg_counsel",
                    labelAr = "توكيل مستشار قانوني لطلب مهلة انتقالية",
                    effectSummaryAr = "-6,000 وحدة سيولة • +2 سوق • -2 سمعة",
                    outcomeLineAr = "منح التفاوض القانوني مهلة مؤقتة حافظت على نمو المنتج دون توقف.",
                    delta = MeterDelta(cash = -6_000, pmf = 2, reputation = -2),
                    severity = Severity.STRAIN,
                ),
            ),
            timeoutFallbackIndex = 1,
        ),
        EconomicShockEvent(
            id = "shock_energy",
            category = EconomicShockCategory.ENERGY,
            titleAr = "أزمة طاقة وانقطاع إمدادات الكهرباء",
            descriptionAr = "قفزت تعرفة الطاقة الصناعية مع انقطاعات متكررة تهدد استقرار الخوادم وأيام العمل داخل المقر.",
            urgencyNoteAr = "تأمين التشغيل الآن يمنع توقف المنتج والعملاء",
            options = listOf(
                EconomicShockOption(
                    id = "eng_generators",
                    labelAr = "شراء منظومة طاقة احتياطية للمقر والخوادم",
                    effectSummaryAr = "-14,000 وحدة سيولة • +3 معنويات • +2 سوق",
                    outcomeLineAr = "بقيت الأنظمة متصلة بلا انقطاع في وقت تعطّلت فيه خدمات المنافسين.",
                    delta = MeterDelta(cash = -14_000, pmf = 2, techDebt = -3, teamMorale = 3),
                    severity = Severity.STRAIN,
                ),
                EconomicShockOption(
                    id = "eng_shifts",
                    labelAr = "جدولة العمل في نوبات ليلية وتقليص الأحمال",
                    effectSummaryAr = "-6 معنويات • -5 صحة • -2 سوق",
                    outcomeLineAr = "وفّرت الشركة تكلفة التجهيزات لكن الإرهاق والسهر ضغطا على المؤسس والفريق.",
                    delta = MeterDelta(pmf = -2, health = -5, mental = -4, teamMorale = -6),
                    severity = Severity.CRITICAL,
                ),
                EconomicShockOption(
                    id = "eng_cloud_failover",
                    labelAr = "نقل مؤقت إلى مركز بيانات بديل",
                    effectSummaryAr = "-8,000 وحدة سيولة • +4 دين تقني • +3 سوق",
                    outcomeLineAr = "استمرت الخدمة أمام العملاء بكفاءة مع كلفة ربط تقنية مؤقتة.",
                    delta = MeterDelta(cash = -8_000, pmf = 3, techDebt = 4),
                    severity = Severity.STRAIN,
                ),
            ),
            timeoutFallbackIndex = 1,
        ),
        EconomicShockEvent(
            id = "shock_credit",
            category = EconomicShockCategory.CREDIT,
            titleAr = "انكماش الائتمان وتأخر تحصيل الفواتير",
            descriptionAr = "أعلن كبار الشركاء تأجيل سداد المستحقات 60 يوماً بسبب شح السيولة المصرفية في السوق.",
            urgencyNoteAr = "إدارة الفجوة النقدية الفورية ضرورية لتغطية الرواتب",
            options = listOf(
                EconomicShockOption(
                    id = "crd_discount",
                    labelAr = "منح خصم تعجيل دفع لتحصيل السيولة اليوم",
                    effectSummaryAr = "+7,500 وحدة سيولة • -3 سوق • -2 سمعة",
                    outcomeLineAr = "دخلت السيولة فوراً إلى الخزينة مقابل التنازل عن هامش ربحي إضافي.",
                    delta = MeterDelta(cash = 7_500, pmf = -3, reputation = -2),
                    severity = Severity.STRAIN,
                ),
                EconomicShockOption(
                    id = "crd_wait",
                    labelAr = "التمسّك بالعقود وتحمّل الفجوة من الاحتياطي",
                    effectSummaryAr = "-9,500 وحدة سيولة • +4 سمعة • +2 معنويات",
                    outcomeLineAr = "احتفظت الشركة بقيمة عقودها الكاملة وتعززت صورتها كمؤسسة متماسكة.",
                    delta = MeterDelta(cash = -9_500, reputation = 4, teamMorale = 2),
                    severity = Severity.CALM,
                ),
                EconomicShockOption(
                    id = "crd_bridge",
                    labelAr = "تجميد المصروفات غير الأساسية وتقليص الحرق",
                    effectSummaryAr = "-3,000 وحدة سيولة • -4 دين تقني • -3 صحة",
                    outcomeLineAr = "مرّ الشهر بأقل خسائر نقدية مع جهد إضافي على المؤسس لإدارة التدفقات.",
                    delta = MeterDelta(cash = -3_000, techDebt = -4, health = -3),
                    severity = Severity.STRAIN,
                ),
            ),
            timeoutFallbackIndex = 0,
        ),
        EconomicShockEvent(
            id = "shock_supply",
            category = EconomicShockCategory.SUPPLY_CHAIN,
            titleAr = "اضطراب سلاسل الإمداد وتجهيزات الخوادم",
            descriptionAr = "تأخرت شحنات المعدات والرقاقات التقنية اللازمة للتوسع مع قفزة في أجور الشحن.",
            urgencyNoteAr = "تحديد بديل التشغيلة يحمي خطة الإطلاق",
            options = listOf(
                EconomicShockOption(
                    id = "sup_airfreight",
                    labelAr = "دفع علاوة الشحن العاجل لتثبيت الموعد",
                    effectSummaryAr = "-10,000 وحدة سيولة • +4 سوق • +3 سمعة",
                    outcomeLineAr = "وصلت التجهيزات في موعدها وأبقت ثقة العملاء في ذروتها.",
                    delta = MeterDelta(cash = -10_000, pmf = 4, reputation = 3),
                    severity = Severity.CALM,
                ),
                EconomicShockOption(
                    id = "sup_overclock",
                    labelAr = "ضغط العتاد الحالي وتأجيل الصيانة",
                    effectSummaryAr = "+9 دين تقني • -4 معنويات • +1 سوق",
                    outcomeLineAr = "استمرت المهام دون شحنات جديدة لكن الأنظمة تعمل تحت حرارة وضغط عاليين.",
                    delta = MeterDelta(pmf = 1, techDebt = 9, teamMorale = -4),
                    severity = Severity.CRITICAL,
                ),
                EconomicShockOption(
                    id = "sup_redesign",
                    labelAr = "إعادة هندسة البنية لتعمل بعتاد أخف",
                    effectSummaryAr = "-4,500 وحدة سيولة • -5 دين تقني • -4 ثبات",
                    outcomeLineAr = "تحررت الشركة من اختناق التوريد عبر هندسة رشيقة كلفت جهداً ذهنياً مضاعفاً.",
                    delta = MeterDelta(cash = -4_500, techDebt = -5, mental = -4),
                    severity = Severity.STRAIN,
                ),
            ),
            timeoutFallbackIndex = 1,
        ),
        EconomicShockEvent(
            id = "shock_currency",
            category = EconomicShockCategory.CURRENCY,
            titleAr = "تقلّب حاد في أسعار الصرف والتراخيص",
            descriptionAr = "ارتفعت تكلفة الاشتراكات الدولية والتراخيص البرمجية فجأة مع تقلب أسعار العملات.",
            urgencyNoteAr = "التحرّك السريع يمنع تآكل هوامش الربح",
            options = listOf(
                EconomicShockOption(
                    id = "cur_hedge",
                    labelAr = "سداد التراخيص السنوية مقدماً لتثبيت السعر",
                    effectSummaryAr = "-11,500 وحدة سيولة • -5 دين تقني • +3 سمعة",
                    outcomeLineAr = "أغلقت الشركة مخاطر الصرف للعام القادم وحمت جودة أدواتها.",
                    delta = MeterDelta(cash = -11_500, techDebt = -5, reputation = 3),
                    severity = Severity.CALM,
                ),
                EconomicShockOption(
                    id = "cur_local_swap",
                    labelAr = "استبدال الأدوات ببدائل محلية خلال عطلة الأسبوع",
                    effectSummaryAr = "+2,500 وحدة سيولة • +6 دين تقني • -3 سوق",
                    outcomeLineAr = "انخفضت الفاتورة فوراً لكن مرحلة الانتقال أربكت جزءاً من سير العمل.",
                    delta = MeterDelta(cash = 2_500, pmf = -3, techDebt = 6),
                    severity = Severity.STRAIN,
                ),
                EconomicShockOption(
                    id = "cur_tier_adjust",
                    labelAr = "ربط عقود المؤسسات بمؤشر التكلفة المرن",
                    effectSummaryAr = "+4,500 وحدة سيولة • -3 سمعة • -3 ثبات",
                    outcomeLineAr = "توازنت الإيرادات مع العملة رغم اعتراض بعض العملاء القدامى.",
                    delta = MeterDelta(cash = 4_500, reputation = -3, mental = -3),
                    severity = Severity.STRAIN,
                ),
            ),
            timeoutFallbackIndex = 1,
        ),
    )

    fun findById(id: String): EconomicShockEvent? = allShocks.firstOrNull { it.id == id }
}
