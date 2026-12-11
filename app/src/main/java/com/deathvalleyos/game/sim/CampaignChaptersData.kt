package com.deathvalleyos.game.sim

/**
 * Chapters 2-4 (Months 13-60) content pack in Neutral Modern Standard Arabic:
 * - Chapter 2: Valley (الوادي, Months 13-24)
 * - Chapter 3: Open Desert (الصحراء المفتوحة, Months 25-42)
 * - Chapter 4: Legacy (الإرث, Months 43-60)
 */
object CampaignChaptersData {

    private val baseValleyCards: List<DilemmaCard> = listOf(
        DilemmaCard(
            id = "c2_m13_valley_office",
            chapter = Chapter.VALLEY,
            minMonth = 13,
            maxMonth = 16,
            speakerId = "kareem",
            titleAr = "الانتقال إلى مقر الوادي",
            bodyAr = "العملاء المؤسسيون يطلبون مقرّاً لائقاً للاجتماعات، بينما يحذّر كريم من قفزة الإيجار.",
            forecastTagAr = "التزامات التوسع الأولى",
            optionA = CardOption(
                id = "c2_m13_glass_suite",
                labelAr = "استئجار جناح حديث لاستقبال العقود الكبرى",
                effectSummaryAr = "يرفع السمعة وملاءمة السوق ويستنزف السيولة",
                delta = MeterDelta(cash = -18_000, pmf = 8, reputation = 9, mental = -5),
                outcomeLineAr = "أبهر المقر الجديد أول وفد مؤسسي، لكن مصروفات التجهيز أثقلت الخزينة.",
                severity = Severity.STRAIN,
                targetPersonId = "kareem",
                stanceDelta = -4,
                addsMark = HistoryMark.FRAMED_MILESTONE,
            ),
            optionB = CardOption(
                id = "c2_m13_shared_hub",
                labelAr = "العمل من حاضنة مرنة وقاعات مستأجرة بالساعة",
                effectSummaryAr = "يصون السيولة ويبطئ إقناع الشركات الكبرى",
                delta = MeterDelta(cash = 6_000, pmf = -4, reputation = -3, teamMorale = -5),
                outcomeLineAr = "حفظت النقد الشهري، لكن ضجيج القاعات المشتركة أبطأ تركيز الفريق.",
                severity = Severity.CALM,
                targetPersonId = "tariq",
                stanceDelta = -2,
            ),
        ),
        DilemmaCard(
            id = "c2_m15_senior_architect",
            chapter = Chapter.VALLEY,
            minMonth = 14,
            maxMonth = 19,
            speakerId = "tariq",
            titleAr = "قيادة الهندسة المتوسعة",
            bodyAr = "ضغط التذاكر يتضاعف، ويقترح كريم استقطاب مدير هندسة خارجي فوق طارق.",
            forecastTagAr = "توازن الصلاحيات داخل الفريق",
            optionA = CardOption(
                id = "c2_m15_bring_manager",
                labelAr = "تعيين مدير خارجي لتسريع التسليم الفوري",
                effectSummaryAr = "يرفع الملاءمة ويخفض معنويات الفريق القديم",
                delta = MeterDelta(cash = -12_000, pmf = 8, techDebt = 12, teamMorale = -14),
                outcomeLineAr = "تسارعت المزايا، لكن طارق شعر بأن دوره المؤسس قد جرى تهميشه.",
                severity = Severity.CRITICAL,
                targetPersonId = "tariq",
                stanceDelta = -12,
                addsMark = HistoryMark.EMPTY_CHAIR,
            ),
            optionB = CardOption(
                id = "c2_m15_promote_tariq",
                labelAr = "ترقية طارق وتوظيف مطوّرين تحت إشرافه",
                effectSummaryAr = "يرفع المعنويات ويخفض الدين التقني بكلفة أعلى",
                delta = MeterDelta(cash = -16_000, techDebt = -10, teamMorale = 12, mental = -4),
                outcomeLineAr = "تحمّل طارق مسؤولية البنية بحماس وبدأ بتصفية الأعطال القديمة.",
                severity = Severity.CALM,
                targetPersonId = "tariq",
                stanceDelta = 12,
                addsMark = HistoryMark.SERVER_PATCH,
            ),
        ),
        DilemmaCard(
            id = "c2_m17_enterprise_sla",
            chapter = Chapter.VALLEY,
            minMonth = 16,
            maxMonth = 22,
            speakerId = "nada",
            titleAr = "عقد الالتزام الصارم",
            bodyAr = "بنك محلي يعرض اشتراكاً كبيراً بشرط غرامات فورية عند أي توقف يزيد عن خمس دقائق.",
            forecastTagAr = "مخاطر التعهدات التقنية القاسية",
            optionA = CardOption(
                id = "c2_m17_sign_strict_sla",
                labelAr = "توقيع العقد الآن والاعتماد على المناوبة الليلية",
                effectSummaryAr = "يجلب سيولة فورية ويضغط الصحة والدين التقني",
                delta = MeterDelta(cash = 26_000, pmf = 6, techDebt = 14, health = -10, mental = -12),
                outcomeLineAr = "دخل العقد في الميزانية، لكن تنبيهات المراقبة الليلية قطعت نوم الفريق.",
                severity = Severity.CRITICAL,
                targetPersonId = "layla",
                stanceDelta = -9,
                addsMark = HistoryMark.COFFEE_CLUTTER,
            ),
            optionB = CardOption(
                id = "c2_m17_phase_onboarding",
                labelAr = "اشتراط فترة اختبار تقنية قبل تفعيل الغرامات",
                effectSummaryAr = "يحمي الاستقرار ويؤخر نصف العائد",
                delta = MeterDelta(cash = 7_000, pmf = 4, techDebt = -6, reputation = 6),
                outcomeLineAr = "احترم البنك صراحتك المهنية ووقّع ملحقاً مرحلياً أكثر أماناً.",
                severity = Severity.CALM,
                targetPersonId = "nada",
                stanceDelta = 7,
            ),
        ),
        DilemmaCard(
            id = "c2_m20_cac_spike",
            chapter = Chapter.VALLEY,
            minMonth = 18,
            maxMonth = 23,
            speakerId = "salma",
            titleAr = "حرب الإعلانات في الوادي",
            bodyAr = "رفعت منصة مدار تكلفة الإعلانات الممولة إلى الضعف لخنق قنوات استحواذك.",
            forecastTagAr = "ارتفاع تكلفة الاستحواذ",
            optionA = CardOption(
                id = "c2_m20_match_ad_spend",
                labelAr = "مضاعفة ميزانية الإعلانات للحفاظ على الحصة",
                effectSummaryAr = "يدافع عن السوق ويستنزف السيولة بسرعة",
                delta = MeterDelta(cash = -24_000, pmf = 9, mental = -6),
                outcomeLineAr = "بقي تدفق التجارب نشطاً، لكن الحساب المصرفي فقد هامش الأمان.",
                severity = Severity.STRAIN,
                targetPersonId = "salma",
                stanceDelta = -5,
                addsMark = HistoryMark.RIVAL_BILLBOARD,
            ),
            optionB = CardOption(
                id = "c2_m20_partner_referrals",
                labelAr = "التحول إلى برامج إحالة العملاء الحاليين",
                effectSummaryAr = "يصون السيولة ويبطئ نمو الشهرين القادمين",
                delta = MeterDelta(cash = -4_000, pmf = -5, reputation = 6, teamMorale = 4),
                outcomeLineAr = "تراجع التسجيل العابر، لكن العملاء المحالين بقوا لفترة أطول.",
                severity = Severity.CALM,
                targetPersonId = "nada",
                stanceDelta = 6,
            ),
        ),
        DilemmaCard(
            id = "c2_m24_valley_gate",
            chapter = Chapter.VALLEY,
            minMonth = 21,
            maxMonth = 24,
            speakerId = "kareem",
            titleAr = "اختبار العبور إلى الصحراء المفتوحة",
            bodyAr = "نهاية العام الثاني: هل تتوسع في أسواق مجاورة أم تثبت ربحية القاعدة الحالية أولاً؟",
            forecastTagAr = "بوابة الفصل الثالث",
            optionA = CardOption(
                id = "c2_m24_regional_push",
                labelAr = "فتح مكتب إقليمي ودخول سوقين جديدين",
                effectSummaryAr = "قفزة في السوق مقابل ضغط حاد على الفريق والمال",
                delta = MeterDelta(cash = -22_000, pmf = 12, techDebt = 10, health = -8, teamMorale = -8),
                outcomeLineAr = "توسعت الخريطة التجارية، لكن إدارة منطقتين أرهقت الجميع.",
                severity = Severity.STRAIN,
                setsFlag = "valley_expanded",
                targetPersonId = "kareem",
                stanceDelta = 6,
            ),
            optionB = CardOption(
                id = "c2_m24_consolidate_core",
                labelAr = "تعميق الإيراد داخل السوق المحلي أولاً",
                effectSummaryAr = "يرفع الربحية ويثبّت صحة المؤسِّس والفريق",
                delta = MeterDelta(cash = 10_000, pmf = 4, techDebt = -8, health = 6, mental = 6),
                outcomeLineAr = "أغلقنا السنة الثانية بنمو هادئ وخسائر تشغيلية مضبوطة.",
                severity = Severity.CALM,
                setsFlag = "valley_consolidated",
                targetPersonId = "layla",
                stanceDelta = 8,
            ),
        ),
    )

    val valleyCards: List<DilemmaCard> by lazy {
        baseValleyCards + LateChaptersExpansionData.extraValleyCards
    }

    val desertCards: List<DilemmaCard> by lazy {
        LateChaptersCards.desertCards + LateChaptersExpansionData.extraDesertCards
    }

    val legacyCards: List<DilemmaCard> by lazy {
        LateChaptersCards.legacyCards + LateChaptersExpansionData.extraLegacyCards
    }

    val lateConversations: List<ConversationBeat> = listOf(
        ConversationBeat(
            id = "conv_valley_nada",
            personId = "nada",
            personNameAr = "ندى فؤاد",
            personRoleAr = "أخصائية المنتج والعملاء",
            skipCostNoteAr = "تجاهل ملاحظات العملاء يخصم من ثقة ندى (-12) ومن ملاءمة السوق.",
            exchanges = listOf(
                ConversationExchange(
                    speakerLineAr = "العملاء الجدد يشتكون من بطء الإعداد الأولي رغم جمال المزايا الجديدة.",
                    choices = listOf(
                        ConversationChoice(
                            id = "n_simplify_flow",
                            lineAr = "سنوقف المزايا الأسبوعية ونبسط خطوات اليوم الأول.",
                            costNoteAr = "يرفع ثقة ندى (+9) ومعنويات الفريق (+4)",
                            replyAr = "هذا ما ينقذ معدل الاحتفاظ قبل أن تتوسع الحملات.",
                            stanceDelta = 9,
                            moraleDelta = 4,
                        ),
                        ConversationChoice(
                            id = "n_defer_onboarding",
                            lineAr = "المبيعات أولى هذا الشهر؛ سنراجع الإعداد لاحقاً.",
                            costNoteAr = "يُضعف ثقة ندى (-6)",
                            replyAr = "كل عميل يدخل من الباب ويخرج بعد أسبوع يكلّفنا مضاعفاً.",
                            stanceDelta = -6,
                            moraleDelta = -4,
                        ),
                    ),
                ),
                ConversationExchange(
                    speakerLineAr = "هل نفتح قناة دعم مخصصة للحسابات الكبيرة؟",
                    choices = listOf(
                        ConversationChoice(
                            id = "n_dedicate_channel",
                            lineAr = "نعم، لكن بساعات محددة تحمي الفريق من الاستنزاف.",
                            costNoteAr = "توازن عملي (+5 ثقة)",
                            replyAr = "اتفاق عادل للعملاء وللفريق في آن واحد.",
                            stanceDelta = 5,
                            moraleDelta = 4,
                        ),
                        ConversationChoice(
                            id = "n_open_24h",
                            lineAr = "نعدهم بالرد الفوري على مدار الساعة.",
                            costNoteAr = "يرفع الإرهاق (-4 معنويات)",
                            replyAr = "سيُرهق هذا الوعد كل من يعمل في الخط الأمامي.",
                            stanceDelta = -3,
                            moraleDelta = -4,
                        ),
                    ),
                ),
            ),
        ),
        ConversationBeat(
            id = "conv_desert_tariq",
            personId = "tariq",
            personNameAr = "طارق المنصور",
            personRoleAr = "المهندس المؤسس الأول",
            skipCostNoteAr = "تجاهل تحذير البنية يخصم من ثقة طارق (-12) ومعنوياته (-10).",
            exchanges = listOf(
                ConversationExchange(
                    speakerLineAr = "في الصحراء المفتوحة لم يعد لدينا ترف الأخطاء الصامتة؛ الخادم يحتاج إعادة ترتيب.",
                    choices = listOf(
                        ConversationChoice(
                            id = "td_approve_budget",
                            lineAr = "اعتمد خطة التنظيف الأسبوعية وسأتحمل تباطؤ المزايا.",
                            costNoteAr = "يثبّت ولاء طارق (+10)",
                            replyAr = "مع هذا الدعم سنعبر السنوات القادمة بأقل الأعطال.",
                            stanceDelta = 10,
                            moraleDelta = 8,
                        ),
                        ConversationChoice(
                            id = "td_delay_again",
                            lineAr = "ننتظر حتى نهاية الفصل ثم نفتح ملف البنية.",
                            costNoteAr = "يُراكم الاستياء (-7 ثقة)",
                            replyAr = "هذا التأجيل نفسه هو ما أوصلنا إلى هنا في المرة السابقة.",
                            stanceDelta = -7,
                            moraleDelta = -6,
                        ),
                    ),
                ),
            ),
        ),
    )

    val allCards: List<DilemmaCard> by lazy {
        Chapter1Data.cards + valleyCards + desertCards + legacyCards
    }

    val allConversations: List<ConversationBeat> by lazy {
        Chapter1Data.conversations + lateConversations + LateChaptersExpansionData.lateConversations
    }

    val lateChapterScenes: List<StorySceneNode> = listOf(
        StorySceneNode("scene_c2_valley_gate", Chapter.VALLEY, 13, 16, once = true, peopleIds = listOf("kareem", "tariq"), titleAr = "دخول الوادي", lineAr = "انتهت مرحلة المرآب وبدأت التزامات المقر والفريق المتسع.", exits = listOf("scene_c2_architect", "scene_c2_sla"), cardId = "c2_m13_valley_office"),
        StorySceneNode("scene_c2_architect", Chapter.VALLEY, 14, 19, once = true, peopleIds = listOf("tariq"), titleAr = "هندسة التوسع", lineAr = "حجم العمل يختبر قيادة الفريق المبكر.", exits = listOf("scene_c2_sla", "scene_c2_cac"), cardId = "c2_m15_senior_architect"),
        StorySceneNode("scene_c2_sla", Chapter.VALLEY, 16, 22, once = true, peopleIds = listOf("nada", "layla"), titleAr = "عقد البنك", lineAr = "أول عميل كبير يختبر متانة النظام وصحة المؤسس.", exits = listOf("scene_c2_cac", "scene_c2_gate_out"), cardId = "c2_m17_enterprise_sla"),
        StorySceneNode("scene_c2_cac", Chapter.VALLEY, 18, 23, once = true, peopleIds = listOf("salma"), titleAr = "سباق الإعلانات", lineAr = "المنافسة ترفع كلفة كل عميل جديد.", exits = listOf("scene_c2_gate_out"), cardId = "c2_m20_cac_spike"),
        StorySceneNode("scene_c2_gate_out", Chapter.VALLEY, 21, 24, once = true, peopleIds = listOf("kareem"), titleAr = "مفترق الصحراء", lineAr = "قرار التوسع الإقليمي قبل مغادرة الوادي.", exits = listOf("scene_c3_winter", "ending_failure"), cardId = "c2_m24_valley_gate"),
        StorySceneNode("scene_c3_winter", Chapter.OPEN_DESERT, 25, 30, once = true, peopleIds = listOf("kareem", "nada"), titleAr = "شتاء التمويل", lineAr = "السوق يتباطأ والحفاظ على الاحتياطي يصبح أولوية.", exits = listOf("scene_c3_price_war", "scene_c3_burnout"), cardId = "c3_m26_runway_winter"),
        StorySceneNode("scene_c3_price_war", Chapter.OPEN_DESERT, 28, 35, once = true, peopleIds = listOf("salma", "tariq"), titleAr = "حرب الأسعار", lineAr = "مدار تراهن على استنزاف قاعدتك بالعروض المجانية.", exits = listOf("scene_c3_burnout", "scene_c3_migration"), cardId = "c3_m30_rival_price_war"),
        StorySceneNode("scene_c3_burnout", Chapter.OPEN_DESERT, 31, 38, once = true, peopleIds = listOf("layla"), titleAr = "إرهاق الطريق", lineAr = "السنوات المتتالية تختبر قدرتك على التفويض.", exits = listOf("scene_c3_migration"), cardId = "c3_m34_burnout_crisis"),
        StorySceneNode("scene_c3_migration", Chapter.OPEN_DESERT, 36, 42, once = true, peopleIds = listOf("tariq"), titleAr = "ترحيل النواة", lineAr = "إما بناء أساس صلب أو دفع ثمن التأجيل.", exits = listOf("scene_c4_board", "ending_failure"), cardId = "c3_m39_core_migration"),
        StorySceneNode("scene_c4_board", Chapter.LEGACY, 43, 48, once = true, peopleIds = listOf("kareem"), titleAr = "مجلس الحوكمة", lineAr = "تحوّل المشروع الشخصي إلى مؤسسة مسؤولة.", exits = listOf("scene_c4_privacy", "scene_c4_succession"), cardId = "c4_m44_governance_board"),
        StorySceneNode("scene_c4_privacy", Chapter.LEGACY, 47, 53, once = true, peopleIds = listOf("nada"), titleAr = "ميثاق البيانات", lineAr = "المبادئ تواجه آخر إغراء نقدي سريع.", exits = listOf("scene_c4_succession", "scene_c4_culmination"), cardId = "c4_m49_privacy_line"),
        StorySceneNode("scene_c4_succession", Chapter.LEGACY, 52, 57, once = true, peopleIds = listOf("tariq", "layla"), titleAr = "القيادة الثانية", lineAr = "هل تستمر الشركة دون وجودك في كل تفصيل؟", exits = listOf("scene_c4_culmination"), cardId = "c4_m54_succession_test"),
        StorySceneNode("scene_c4_culmination", Chapter.LEGACY, 58, 60, once = true, peopleIds = listOf("layla", "kareem"), titleAr = "الإرث النهائي", lineAr = "إتمام الشهر الستين وتحديد مصير السنوات الخمس.", exits = listOf("ending_campaign_legacy", "ending_failure"), cardId = "c4_m60_legacy_culmination"),
        StorySceneNode("ending_campaign_legacy", Chapter.LEGACY, 60, 60, once = true, peopleIds = listOf("tariq", "nada", "kareem", "layla"), titleAr = "إرث وادي الموت", lineAr = "عبرت الفصول الأربعة كاملة وأسّست كياناً صامداً.", exits = listOf("ending_campaign_legacy")),
    )

    val allScenes: List<StorySceneNode> by lazy {
        val patchedCh1 = Chapter1Data.scenes.map { node ->
            if (node.id == "ending_chapter_1") {
                node.copy(exits = listOf("scene_c2_valley_gate"))
            } else {
                node
            }
        }
        patchedCh1 + lateChapterScenes
    }

    fun cardsForChapter(chapter: Chapter): List<DilemmaCard> = when (chapter) {
        Chapter.GARAGE -> Chapter1Data.cards
        Chapter.VALLEY -> valleyCards
        Chapter.OPEN_DESERT -> desertCards
        Chapter.LEGACY -> legacyCards
    }

    fun investmentsForChapter(chapter: Chapter): List<InvestmentOption> = when (chapter) {
        Chapter.GARAGE -> Chapter1Data.investments
        Chapter.VALLEY -> Chapter1Data.investments.filter { it.hiresEmployeeId != null } +
            LateChaptersExpansionData.valleyInvestments +
            Chapter1Data.investments.filter { it.hiresEmployeeId == null }.take(2)
        Chapter.OPEN_DESERT -> Chapter1Data.investments.filter { it.hiresEmployeeId != null } +
            LateChaptersExpansionData.desertInvestments +
            LateChaptersExpansionData.valleyInvestments.take(1)
        Chapter.LEGACY -> Chapter1Data.investments.filter { it.hiresEmployeeId != null } +
            LateChaptersExpansionData.legacyInvestments +
            LateChaptersExpansionData.desertInvestments.take(1)
    }
}
