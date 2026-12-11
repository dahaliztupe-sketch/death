package com.deathvalleyos.game.sim

/**
 * Conversations, investments, and crisis tables for Chapters 2-4
 * in Neutral Modern Standard Arabic.
 */
internal object LateChaptersAssets {

    val lateConversations: List<ConversationBeat> = listOf(
        ConversationBeat(
            id = "conv_valley_salma",
            personId = "salma",
            personNameAr = "سلمى الشاذلي",
            personRoleAr = "مؤسِّسة الشركة المنافِسة",
            skipCostNoteAr = "الانصراف عن المواجهة يخصم من السمعة ومن العلاقة التنافسية (-12).",
            exchanges = listOf(
                ConversationExchange(
                    speakerLineAr = "أرى أنكما غادرتما المرآب أخيراً؛ السوق في الوادي لا يرحم البطء.",
                    choices = listOf(
                        ConversationChoice(
                            id = "s_compete_value",
                            lineAr = "ننافس بثبات المنتج وثقة العملاء لا بحرق الإعلانات.",
                            costNoteAr = "يثبّت الحضور (+7 موقف)",
                            replyAr = "جملة واثقة؛ سنرى من يصمد حين تجف ميزانيات الترويج.",
                            stanceDelta = 7,
                            moraleDelta = 3,
                        ),
                        ConversationChoice(
                            id = "s_match_aggression",
                            lineAr = "لدينا خزينة وإرادة لمجاراتكم في كل شريحة.",
                            costNoteAr = "يرفع التوتر (-4 موقف)",
                            replyAr = "إذن فلتبقِ أعينك على مؤشر السيولة في الربع القادم.",
                            stanceDelta = -4,
                            moraleDelta = 1,
                        ),
                    ),
                ),
            ),
        ),
        ConversationBeat(
            id = "conv_desert_layla",
            personId = "layla",
            personNameAr = "ليلى حسن",
            personRoleAr = "شريكة الحياة خارج الشركة",
            skipCostNoteAr = "تجاهل هذا الحديث يخصم من علاقتك مع ليلى (-12) ومن ثباتك (-5).",
            exchanges = listOf(
                ConversationExchange(
                    speakerLineAr = "في منتصف الطريق تصبح الشركة كائناً يطلب الوقت كله؛ متى نستعيد إجازة حقيقية؟",
                    choices = listOf(
                        ConversationChoice(
                            id = "ld_promise_weekend",
                            lineAr = "أعدك بتسليم المناوبات الأسبوعية وأخذ عطلة صافية قريباً.",
                            costNoteAr = "يُسجّل وعداً جديداً أمام ليلى ويرفع الثقة (+9)",
                            replyAr = "سأنتظر تنفيذ هذا الوعد، لا تكراره في كل فصل.",
                            stanceDelta = 9,
                            moraleDelta = 5,
                            setsPromise = "ترتيب إجازة عائلية دون عمل",
                        ),
                        ConversationChoice(
                            id = "ld_defer_to_legacy",
                            lineAr = "الصحراء المفتوحة قاسية؛ لنهدأ بعد عبور هذا الفصل.",
                            costNoteAr = "يزيد القلق العائلي (-7 موقف)",
                            replyAr = "أخشى أن يتحول التأجيل إلى عادة دائمة.",
                            stanceDelta = -7,
                            moraleDelta = -4,
                        ),
                    ),
                ),
            ),
        ),
        ConversationBeat(
            id = "conv_legacy_kareem",
            personId = "kareem",
            personNameAr = "كريم الدسوقي",
            personRoleAr = "مستثمر ومستشار مبكر",
            skipCostNoteAr = "تجاهل مراجعة الإرث يخصم من ثقة كريم (-12) ومن السمعة.",
            exchanges = listOf(
                ConversationExchange(
                    speakerLineAr = "دخلنا مرحلة الإرث؛ القيمة لم تعد في سرعة النمو بل في صلابة العوائد والحوكمة.",
                    choices = listOf(
                        ConversationChoice(
                            id = "lk_commit_governance",
                            lineAr = "ألتزم بتقارير رباعية منضبطة وخفض الدين التقني دون تهاون.",
                            costNoteAr = "يعزّز ثقة كريم (+10) والانضباط",
                            replyAr = "هذه هي اللغة التي تحوّل المشروع الصغير إلى مؤسسة طويلة العمر.",
                            stanceDelta = 10,
                            moraleDelta = 4,
                        ),
                        ConversationChoice(
                            id = "lk_chase_valuation",
                            lineAr = "نريد مضاعفة التقييم سريعاً ولو عبر توسع مرتفع الكلفة.",
                            costNoteAr = "يثير تحفّظ كريم (-6)",
                            replyAr = "التضخم غير المنضبط في السنة الخامسة قد يبدد جهد أربع سنوات.",
                            stanceDelta = -6,
                            moraleDelta = -2,
                        ),
                    ),
                ),
            ),
        ),
        ConversationBeat(
            id = "conv_legacy_tariq",
            personId = "tariq",
            personNameAr = "طارق المنصور",
            personRoleAr = "المهندس المؤسس الأول",
            skipCostNoteAr = "تجاهل حوار القيادة الهندسية يخصم من ثقة طارق (-12) ومعنوياته (-10).",
            exchanges = listOf(
                ConversationExchange(
                    speakerLineAr = "بعد كل هذه السنوات، حان الوقت لتوثيق المعمارية وتسليم القيادة الفنية لصفٍّ ثانٍ.",
                    choices = listOf(
                        ConversationChoice(
                            id = "lt_promise_handoff",
                            lineAr = "أعدك بدعم خطة التوثيق وتدريب قادة الفرق هذا الفصل.",
                            costNoteAr = "يسجل وعداً هندسياً ويرفع ولاء طارق (+10)",
                            replyAr = "هذا أرقى ما نختم به رحلة البناء من المرآب إلى الإرث.",
                            stanceDelta = 10,
                            moraleDelta = 8,
                            setsPromise = "توثيق المعمارية وتدريب الصف الثاني",
                        ),
                        ConversationChoice(
                            id = "lt_keep_firefighting",
                            lineAr = "السوق ما زال ساخناً؛ دع التوثيق لما بعد الشهر الستين.",
                            costNoteAr = "يُضعف معنويات طارق (-7)",
                            replyAr = "سنظل ندفع ثمن الاعتماد على ذاكرة الأفراد لا على الأنظمة.",
                            stanceDelta = -7,
                            moraleDelta = -6,
                        ),
                    ),
                ),
            ),
        ),
    )

    val valleyInvestments: List<InvestmentOption> = listOf(
        InvestmentOption(
            id = "inv_v_automation",
            categoryAr = "بنية هندسية",
            titleAr = "منظومة اختبارات ونشر آلي متكاملة",
            costCash = 12_000,
            effectWordsAr = "يخفض الدين التقني (-12) ويرفع معنويات الفريق",
            delta = MeterDelta(techDebt = -12, teamMorale = 6),
            addsMark = HistoryMark.SERVER_PATCH,
        ),
        InvestmentOption(
            id = "inv_v_enterprise_sales",
            categoryAr = "توسع تجاري",
            titleAr = "وحدة إقناع وإعداد العقود المؤسسية",
            costCash = 14_000,
            effectWordsAr = "يرفع ملاءمة السوق (+9) والسمعة (+5)",
            delta = MeterDelta(pmf = 9, reputation = 5),
            addsMark = HistoryMark.FRAMED_MILESTONE,
        ),
        InvestmentOption(
            id = "inv_v_wellness",
            categoryAr = "استدامة",
            titleAr = "توازن القيادات وبرامج الوقاية من الاحتراق",
            costCash = 9_000,
            effectWordsAr = "يرفع الصحة والثبات (+10) ومعنويات الفريق (+5)",
            delta = MeterDelta(health = 10, mental = 10, teamMorale = 5),
        ),
    )

    val desertInvestments: List<InvestmentOption> = listOf(
        InvestmentOption(
            id = "inv_d_cloud_mesh",
            categoryAr = "بنية سحابية",
            titleAr = "عنقود خوادم إقليمي وتوزيع أحمال",
            costCash = 18_000,
            effectWordsAr = "يخفض الدين التقني (-14) ويرفع السوق (+4)",
            delta = MeterDelta(pmf = 4, techDebt = -14, reputation = 4),
            addsMark = HistoryMark.SERVER_PATCH,
        ),
        InvestmentOption(
            id = "inv_d_retention_lab",
            categoryAr = "نمو العملاء",
            titleAr = "مركز نجاح العملاء والاحتفاظ الإقليمي",
            costCash = 16_000,
            effectWordsAr = "يرفع ملاءمة السوق (+10) والسمعة (+4)",
            delta = MeterDelta(pmf = 10, reputation = 4, teamMorale = 3),
        ),
        InvestmentOption(
            id = "inv_d_leadership_bench",
            categoryAr = "القيادة",
            titleAr = "تفويض العمليات وبناء الصف القيادي الثاني",
            costCash = 13_000,
            effectWordsAr = "يرفع الصحة والثبات (+11) ومعنويات الفريق (+7)",
            delta = MeterDelta(health = 11, mental = 11, teamMorale = 7),
        ),
    )

    val legacyInvestments: List<InvestmentOption> = listOf(
        InvestmentOption(
            id = "inv_l_institutional_core",
            categoryAr = "حوكمة وإرث",
            titleAr = "تحديث النواة المعيارية ومعايير الاعتمادية",
            costCash = 24_000,
            effectWordsAr = "يخفض الدين (-15) ويرفع السمعة (+7)",
            delta = MeterDelta(pmf = 4, techDebt = -15, reputation = 7),
            addsMark = HistoryMark.SERVER_PATCH,
        ),
        InvestmentOption(
            id = "inv_l_regional_brand",
            categoryAr = "مكانة السوق",
            titleAr = "تحالف الشركاء الاستراتيجيين والعلامة الإقليمية",
            costCash = 26_000,
            effectWordsAr = "يرفع ملاءمة السوق (+11) والسمعة (+8)",
            delta = MeterDelta(pmf = 11, reputation = 8),
            addsMark = HistoryMark.FRAMED_MILESTONE,
        ),
        InvestmentOption(
            id = "inv_l_executive_retreat",
            categoryAr = "استدامة الإرث",
            titleAr = "رعاية القيادات واستقرار المؤسسة طويل الأجل",
            costCash = 18_000,
            effectWordsAr = "يرفع الصحة (+12) والثبات (+12) والمعنويات (+8)",
            delta = MeterDelta(health = 12, mental = 12, teamMorale = 8),
        ),
    )

    val lateMarketCrises: List<Pair<String, MeterDelta>> = listOf(
        "أطلقت منصة منافسة خصماً موسمياً أبطأ نمو العقود السنوية." to MeterDelta(pmf = -5, reputation = -2),
    )
    val lateCashCrises: List<Pair<String, MeterDelta>> = listOf(
        "ارتفاع تكاليف التشغيل الإقليمية وضرائب التراخيص هذا الشهر." to MeterDelta(cash = -9_500, mental = -3),
    )
    val lateTeamCrises: List<Pair<String, MeterDelta>> = listOf(
        "تفاوت التنسيق بين الفرق المتوسعة أحدث ضغطاً إضافياً في التسليم." to MeterDelta(teamMorale = -7, techDebt = 3),
    )
}
