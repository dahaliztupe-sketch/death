package com.deathvalleyos.game.sim

import com.deathvalleyos.game.i18n.TagAr

internal object Chapter1SupportData {

    fun initialPeople(): List<PersonRecord> = listOf(
        PersonRecord(
            id = "tariq",
            nameAr = "طارق المنصور",
            roleAr = "المهندس المؤسس الأول",
            isEmployee = true,
            salary = BalanceConfig.BASE_ENGINEER_SALARY,
            skill = 74,
            morale = 78,
            relationshipToFounder = 72,
            memory = MemoryRecord(lastSpokenLineAr = "الخادم المبدئي يعمل الآن؛ نحتاج إلى أول مستخدم حقيقي خلال أسبوعين."),
            roleKind = SpecialistRole.SYSTEMS_ARCHITECT,
            trainingLevel = 1,
            assignedRoomId = "zone_noc_servers",
        ),
        PersonRecord(
            id = "nada",
            nameAr = "ندى فؤاد",
            roleAr = "أخصائية المنتج والعملاء",
            isEmployee = false,
            salary = BalanceConfig.BASE_SPECIALIST_SALARY,
            skill = 68,
            morale = 70,
            relationshipToFounder = 60,
            memory = MemoryRecord(lastSpokenLineAr = "العملاء يريدون حلاً لمشكلتهم لا قائمة مزايا معقدة."),
            roleKind = SpecialistRole.HELPDESK_LEAD,
            trainingLevel = 1,
            assignedRoomId = "zone_helpdesk",
        ),
        PersonRecord(
            id = "kareem",
            nameAr = "كريم الدسوقي",
            roleAr = "مستثمر ومستشار مبكر",
            isEmployee = false,
            salary = 0,
            skill = 82,
            morale = 65,
            relationshipToFounder = 58,
            memory = MemoryRecord(lastSpokenLineAr = "أرقام السيولة لا تجامل؛ راقب أشهر البقاء قبل كل توسّع."),
        ),
        PersonRecord(
            id = "salma",
            nameAr = "سلمى الشاذلي",
            roleAr = "مؤسِّسة الشركة المنافِسة",
            isEmployee = false,
            salary = 0,
            skill = 80,
            morale = 80,
            relationshipToFounder = 40,
            memory = MemoryRecord(lastSpokenLineAr = "أطلقنا نسختنا التجريبية صباح اليوم؛ السوق لا ينتظر المترددين."),
        ),
        PersonRecord(
            id = "layla",
            nameAr = "ليلى حسن",
            roleAr = "شريكة الحياة خارج الشركة",
            isEmployee = false,
            salary = 0,
            skill = 75,
            morale = 72,
            relationshipToFounder = 76,
            memory = MemoryRecord(lastSpokenLineAr = "الساعة تقترب من منتصف الليل وما زلت أمام الشاشة."),
        ),
    )

    fun initialRivals(): List<RivalRecord> = listOf(
        RivalRecord(
            id = "rival_atlas",
            nameAr = "سلمى الشاذلي",
            companyNameAr = "منصة مدار",
            aggression = 62,
            marketShare = 14,
            hostilityToPlayer = 45,
            lastMoveAr = "تستهدف شريحة المتاجر الصغيرة بعرض مجاني.",
        ),
    )

    val investments: List<InvestmentOption> = listOf(
        InvestmentOption(
            id = "inv_hire_nada",
            categoryAr = "توظيف",
            titleAr = "ضم ندى فؤاد لتجربة العملاء",
            costCash = 9_000,
            effectWordsAr = "يرفع ملاءمة السوق ويضيف راتباً شهرياً",
            delta = MeterDelta(pmf = 10, reputation = 4, teamMorale = 5),
            hiresEmployeeId = "nada",
            addsMark = HistoryMark.FRAMED_MILESTONE,
        ),
        InvestmentOption(
            id = "inv_refactor_core",
            categoryAr = "إصلاح تقني",
            titleAr = "إعادة هيكلة قاعدة البيانات",
            costCash = 6_000,
            effectWordsAr = "يُخفض الدين التقني بوضوح ويحمي الخوادم",
            delta = MeterDelta(techDebt = -14, teamMorale = 5),
            addsMark = HistoryMark.SERVER_PATCH,
        ),
        InvestmentOption(
            id = "inv_monitoring_tool",
            categoryAr = "أداة",
            titleAr = "أتمتة الفواتير والمراقبة",
            costCash = 5_000,
            effectWordsAr = "يوفر وقت المؤسِّس ويُقلّص الأعطال",
            delta = MeterDelta(techDebt = -7, mental = 7, pmf = 3),
        ),
        InvestmentOption(
            id = "inv_book_pricing",
            categoryAr = "درس عملي",
            titleAr = "تطبيق منهجية تسعير القيمة",
            costCash = 2_500,
            effectWordsAr = "يرفع ملاءمة السوق والسمعة دون دين إضافي",
            delta = MeterDelta(pmf = 7, reputation = 5),
        ),
        InvestmentOption(
            id = "inv_founder_recovery",
            categoryAr = "وقاية",
            titleAr = "برنامج تعافٍ وتنظيم ساعات العمل",
            costCash = 3_500,
            effectWordsAr = "يرفع الصحة والثبات النفسي للمؤسِّس",
            delta = MeterDelta(health = 10, mental = 10),
        ),
        InvestmentOption(
            id = "inv_customer_sprint",
            categoryAr = "سوق",
            titleAr = "مختبر مقابلات أسبوعي مع العملاء",
            costCash = 4_000,
            effectWordsAr = "يرفع ملاءمة السوق ويُوجّه خارطة المنتج",
            delta = MeterDelta(pmf = 9, reputation = 3, mental = -2),
        ),
    )

    val scenes: List<StorySceneNode> = listOf(
        StorySceneNode("scene_m1_open", Chapter.GARAGE, 1, 1, once = true, peopleIds = listOf("tariq"), titleAr = "افتتاح المرآب", lineAr = "طاولة خشبية وخادم تجريبي ورصيد محدود يبدأ العد التنازلي.", exits = listOf("scene_m2_price"), cardId = "c1_m1_launch_prototype"),
        StorySceneNode("scene_m2_price", Chapter.GARAGE, 2, 2, once = true, peopleIds = listOf("kareem"), titleAr = "اختبار السعر", lineAr = "أول عميل يطلب سعراً استثنائياً وأول مستشار يراقب الهامش.", exits = listOf("scene_m3_night"), cardId = "c1_m2_pricing_bet"),
        StorySceneNode("scene_m3_night", Chapter.GARAGE, 3, 3, once = true, peopleIds = listOf("layla"), titleAr = "الليلة الثالثة", lineAr = "تتعلّم هنا أن ثبات المؤسِّس مورد غير قابل للشراء.", exits = listOf("scene_m4_rival", "scene_m4_debt_conv"), cardId = "c1_m3_midnight_outage"),
        StorySceneNode("scene_m4_rival", Chapter.GARAGE, 4, 5, once = true, peopleIds = listOf("salma"), titleAr = "إشارة المنافِسة", lineAr = "تظهر لوحة شركة مدار في الجهة المقابلة من السوق.", exits = listOf("scene_m5_custom", "scene_m6_bridge"), cardId = "c1_m4_rival_billboard"),
        StorySceneNode("scene_m4_debt_conv", Chapter.GARAGE, 4, 6, once = true, requiredFlag = "shipped_early", peopleIds = listOf("tariq"), titleAr = "حوار الكود المتراكم", lineAr = "يطلب طارق جلسة صريحة حول ما تراكم عند الإطلاق السريع.", exits = listOf("scene_m5_custom", "scene_m6_bridge"), conversationId = "conv_tariq_debt"),
        StorySceneNode("scene_m5_custom", Chapter.GARAGE, 5, 7, once = true, peopleIds = listOf("tariq"), titleAr = "إغراء العميل الكبير", lineAr = "صفقة كبيرة تهدد بتحويل المنتج إلى مشروع مخصص.", exits = listOf("scene_m6_bridge", "scene_m7_morale"), cardId = "c1_m5_big_client_custom"),
        StorySceneNode("scene_m6_bridge", Chapter.GARAGE, 5, 8, once = true, peopleIds = listOf("kareem"), titleAr = "عرض التمويل المشروط", lineAr = "كريم يطرح شريان سيولة مقابل قيود حوكمة مبكرة.", exits = listOf("scene_m7_morale", "scene_m6_kareem_talk"), cardId = "c1_m6_investor_coffee"),
        StorySceneNode("scene_m6_kareem_talk", Chapter.GARAGE, 6, 9, once = true, peopleIds = listOf("kareem"), titleAr = "مراجعة الحرق المالي", lineAr = "جلسة محاسبة صريحة حول معدل الحرق وتجدّد الاشتراكات.", exits = listOf("scene_m7_morale", "scene_m8_crack"), conversationId = "conv_kareem_runway"),
        StorySceneNode("scene_m7_morale", Chapter.GARAGE, 6, 9, once = true, peopleIds = listOf("tariq", "nada"), titleAr = "إرهاق المرآب", lineAr = "تبدأ أسئلة البقاء بالظهور داخل الفريق الصغير.", exits = listOf("scene_m8_crack", "scene_m9_rent"), cardId = "c1_m7_team_burnout"),
        StorySceneNode("scene_m8_crack", Chapter.GARAGE, 7, 10, once = true, peopleIds = listOf("tariq"), titleAr = "أزمة الفواتير", lineAr = "يتحول الدين التقني المؤجل إلى أخطاء يراها العملاء.", exits = listOf("scene_m9_rent", "scene_m9_layla_talk"), cardId = "c1_m8_tech_debt_crack"),
        StorySceneNode("scene_m9_layla_talk", Chapter.GARAGE, 8, 11, once = true, peopleIds = listOf("layla"), titleAr = "ثمن السهر المستمر", lineAr = "تذكّر ليلى بأن الشركة تلتهم الساعات خارج العمل أيضاً.", exits = listOf("scene_m9_rent", "scene_m10_partner"), conversationId = "conv_layla_hours"),
        StorySceneNode("scene_m9_rent", Chapter.GARAGE, 8, 11, once = true, peopleIds = listOf("layla"), titleAr = "إنذار الإيجار", lineAr = "تتبدل شروط المكان مع اقتراب نهاية العام الأول.", exits = listOf("scene_m10_partner", "scene_m11_health"), cardId = "c1_m9_garage_eviction"),
        StorySceneNode("scene_m10_partner", Chapter.GARAGE, 9, 12, once = true, peopleIds = listOf("kareem", "nada"), titleAr = "عرض الحصرية", lineAr = "فرصة توزيع سريعة تفصلك عن سماع عملائك مباشرة.", exits = listOf("scene_m11_health", "scene_m12_close"), cardId = "c1_m10_partnership_trap"),
        StorySceneNode("scene_m11_health", Chapter.GARAGE, 10, 12, once = true, peopleIds = listOf("layla"), titleAr = "إنذار الجسد", lineAr = "فحص طبي يضع حدوداً واضحة قبل بوابة الوادي.", exits = listOf("scene_m12_close"), cardId = "c1_m11_health_alarm"),
        StorySceneNode("scene_m12_close", Chapter.GARAGE, 12, 12, once = true, peopleIds = listOf("kareem", "tariq"), titleAr = "بوابة الوادي", lineAr = "إغلاق الفصل الأول وتقرير المصير نحو الوادي.", exits = listOf("ending_chapter_1", "ending_failure"), cardId = "c1_m12_chapter_close"),
        StorySceneNode("ending_chapter_1", Chapter.GARAGE, 12, 12, once = true, peopleIds = listOf("tariq", "kareem"), titleAr = "عبور المرآب", lineAr = "نجحت في إبقاء الشركة حية خلال الاثني عشر شهراً الأولى.", exits = listOf("ending_chapter_1")),
        StorySceneNode("ending_failure", Chapter.GARAGE, 1, 12, once = false, peopleIds = listOf("kareem", "layla"), titleAr = "توقّف المسار", lineAr = "أحد المؤشرات الحرجة بلغ الصفر بعد إنذاراته المتتالية.", exits = listOf("ending_failure")),
    )

    fun edgeRescueFor(ending: FailureEnding, state: RunState): EdgeRescueCard = when (ending) {
        FailureEnding.CASH_DEPLETION -> EdgeRescueCard(
            meterNameAr = TagAr.METER_CASH,
            threatRuleAr = "إن هبطت السيولة إلى الصفر قبل الشهر ${TagAr.bidiIsolate((state.month + 2).coerceAtMost(state.chapter.endMonth).toString())} ستتوقف الشركة عن الدفع.",
            optionA = CardOption(
                id = "edge_cash_cut",
                labelAr = "تجميد المصروفات غير الحرجة وتحصيل مقدم اشتراكات",
                effectSummaryAr = "يُمدّد السيولة شهراً إضافياً ويُخفض المعنويات",
                delta = MeterDelta(cash = 18_000, pmf = -2, mental = -6, teamMorale = -8),
                outcomeLineAr = "أمّنت دفعات مقدّمة أنقذت الخزينة هذا الشهر على حساب ضغط الفريق.",
                severity = Severity.CRITICAL,
            ),
            optionB = CardOption(
                id = "edge_cash_personal",
                labelAr = "ضخّ مدخراتك الشخصية وتخفيض معيشة المؤسِّس",
                effectSummaryAr = "يحافظ على معنويات الفريق ويُنهك ثبات المؤسِّس",
                delta = MeterDelta(cash = 15_000, health = -6, mental = -10),
                outcomeLineAr = "وضعت آخر ما تملك في حساب الشركة لتشتري وقتاً إضافياً.",
                severity = Severity.CRITICAL,
            ),
        )
        FailureEnding.HEALTH_COLLAPSE, FailureEnding.MENTAL_COLLAPSE -> EdgeRescueCard(
            meterNameAr = TagAr.METER_FOUNDER,
            threatRuleAr = "إن وصلت الصحة أو الثبات النفسي إلى الصفر خلال الأشهر الثلاثة القادمة سيتوقف المشروع قسراً.",
            optionA = CardOption(
                id = "edge_founder_pause",
                labelAr = "تسليم التشغيل اليومي مؤقتاً وأخذ راحة علاجية",
                effectSummaryAr = "يعيد الصحة والثبات مقابل تراجع مؤقت في السوق",
                delta = MeterDelta(cash = -7_000, pmf = -4, health = 16, mental = 16),
                outcomeLineAr = "ابتعدت أربعة أيام عن الشاشات فاستعدت القدرة على إكمال الطريق.",
                severity = Severity.STRAIN,
            ),
            optionB = CardOption(
                id = "edge_founder_delegate",
                labelAr = "إلغاء المزايا غير الأساسية وتقليص ساعات العمل",
                effectSummaryAr = "يُخفّض الضغط ويُؤجّل العائد",
                delta = MeterDelta(pmf = -5, techDebt = -4, health = 11, mental = 13),
                outcomeLineAr = "خفّفت جدول العمل إلى النصف فهدأ الإرهاق الحاد.",
                severity = Severity.STRAIN,
            ),
        )
        FailureEnding.TEAM_REVOLT, FailureEnding.MARKET_OBSOLESCENCE -> EdgeRescueCard(
            meterNameAr = if (ending == FailureEnding.TEAM_REVOLT) "معنويات الفريق" else TagAr.METER_MARKET,
            threatRuleAr = "إن لم يتوقف التدهور قبل الشهر ${TagAr.bidiIsolate((state.month + 2).coerceAtMost(state.chapter.endMonth).toString())} ستنهار القدرة التشغيلية.",
            optionA = CardOption(
                id = "edge_team_reset",
                labelAr = "جلسة مصارحة وإصلاح فوري لأولوية الفريق",
                effectSummaryAr = "يرفع المعنويات ويُصلح الدين مقابل كلفة نقدية",
                delta = MeterDelta(cash = -8_000, techDebt = -8, teamMorale = 18, mental = 4),
                outcomeLineAr = "استعاد الفريق ثقته بعد تعديل الأولويات وإيقاف الضغط العشوائي.",
                severity = Severity.STRAIN,
            ),
            optionB = CardOption(
                id = "edge_market_pivot",
                labelAr = "توجيه كل الجهد نحو الشريحة الأكثر استعداداً للدفع",
                effectSummaryAr = "يرفع الملاءمة على حساب الجهد والسمعة القديمة",
                delta = MeterDelta(pmf = 12, techDebt = 5, reputation = -3, mental = -5),
                outcomeLineAr = "أعدت تموضع المنتج سريعاً فارتفع التجاوب المباشر من العملاء.",
                severity = Severity.STRAIN,
            ),
        )
    }

    val marketCrises: List<Pair<String, MeterDelta>> = listOf(
        "أظهر استطلاع الاستخدام أن شريحة كاملة تتجاهل الميزة الأساسية." to MeterDelta(pmf = -6, techDebt = 4),
        "تباطأت المنظومة وقت الذروة فتراجع تحويل التجارب المجانية." to MeterDelta(pmf = -5, techDebt = 7, reputation = -3),
    )
    val cashCrises: List<Pair<String, MeterDelta>> = listOf(
        "تأخّر سداد فاتورتين مؤسسيتين حتى الشهر المقبل." to MeterDelta(cash = -8_000, mental = -3),
        "ارتفعت فاتورة الاستضافة السحابية مع زيادة البيانات." to MeterDelta(cash = -6_500, techDebt = 3),
    )
    val teamCrises: List<Pair<String, MeterDelta>> = listOf(
        "تصادم حول أولويات السباق أدى إلى إبطاء الإنجاز." to MeterDelta(teamMorale = -8, pmf = -2),
        "سوء تفاهم في مواعيد التسليم أرهق الفريق هذا الأسبوع." to MeterDelta(teamMorale = -7, mental = -3),
    )
    val founderCrises: List<Pair<String, MeterDelta>> = listOf(
        "أرق متواصل قلّص التركيز في مراجعة الأرقام." to MeterDelta(health = -5, mental = -7),
    )
}
