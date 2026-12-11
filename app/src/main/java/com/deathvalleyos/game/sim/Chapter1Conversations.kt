package com.deathvalleyos.game.sim

internal object Chapter1Conversations {

    val conversations: List<ConversationBeat> = listOf(
        ConversationBeat(
            id = "conv_tariq_debt",
            personId = "tariq",
            personNameAr = "طارق المنصور",
            personRoleAr = "المهندس المؤسس الأول",
            skipCostNoteAr = "تجاهل النقاش يخصم من ثقة طارق (-12) ومعنوياته (-8).",
            exchanges = listOf(
                ConversationExchange(
                    speakerLineAr = "عدد الترقيعات في الخادم تجاوز المعقول؛ سنفقد يوماً كاملاً عند أول ضغط حقيقي.",
                    choices = listOf(
                        ConversationChoice(
                            id = "t_promise_fix",
                            lineAr = "أعدك بتخصيص نصف الأسبوع القادم لتنظيف الكود.",
                            costNoteAr = "يُسجّل وعداً ملزماً أمام طارق",
                            replyAr = "جيد؛ سأدوّن هذا الوعد في خطة العمل وأنتظر تنفيذه.",
                            stanceDelta = 8,
                            moraleDelta = 7,
                            setsPromise = "تخصيص وقت لتنظيف الكود",
                        ),
                        ConversationChoice(
                            id = "t_honest_wait",
                            lineAr = "السيولة لا تسمح بالتوقف الآن؛ سنصمد شهراً إضافياً.",
                            costNoteAr = "يُغضب طارق مؤقتاً (-5) دون كذب",
                            replyAr = "الصراحة أفضل من الوعود الفارغة، لكنني لن أضمن استقرار النسخة.",
                            stanceDelta = -5,
                            moraleDelta = -4,
                        ),
                    ),
                ),
                ConversationExchange(
                    speakerLineAr = "ماذا سنفعل إن أطلقت منصة مدار تحديثاً أسرع أثناء انشغالنا بالإصلاح؟",
                    choices = listOf(
                        ConversationChoice(
                            id = "t_quality_moat",
                            lineAr = "الموثوقية هي ما يبقي العميل بعد انتهاء الضجة الإعلانية.",
                            costNoteAr = "يرفع احترام طارق (+6)",
                            replyAr = "هذا هو المعيار الذي أعمل لأجله؛ سأبدأ المراجعة غداً.",
                            stanceDelta = 6,
                            moraleDelta = 5,
                        ),
                        ConversationChoice(
                            id = "t_split_focus",
                            lineAr = "سنصلح الأعطال الحرجة فقط ونبقي ميزة واحدة في الواجهة.",
                            costNoteAr = "توازن معتدل (+2 ثقة)",
                            replyAr = "حل عملي، بشرط ألا نترك الاختبارات الأساسية.",
                            stanceDelta = 2,
                            moraleDelta = 2,
                        ),
                    ),
                ),
                ConversationExchange(
                    speakerLineAr = "سأحتاج ساعتين إضافيتين غداً لمراجعة سجل الأخطاء معك. هل أنت متاح؟",
                    choices = listOf(
                        ConversationChoice(
                            id = "t_confirm_sync",
                            lineAr = "نعم، الساعة التاسعة صباحاً على مكتب المرآب.",
                            costNoteAr = "يثبّت الالتزام (+4 ثقة)",
                            replyAr = "ممتاز؛ سأجهز القائمة قبل وصولك بعشر دقائق.",
                            stanceDelta = 4,
                            moraleDelta = 4,
                        ),
                        ConversationChoice(
                            id = "t_defer_sync",
                            lineAr = "أرسل لي الملخص مكتوباً ولنختصر الاجتماع.",
                            costNoteAr = "يُشعر طارق بالبعد (-3 ثقة)",
                            replyAr = "حسناً؛ ستجد الملخص في بريدك المسائي.",
                            stanceDelta = -3,
                            moraleDelta = -2,
                        ),
                    ),
                ),
            ),
        ),
        ConversationBeat(
            id = "conv_layla_hours",
            personId = "layla",
            personNameAr = "ليلى حسن",
            personRoleAr = "شريكة الحياة خارج الشركة",
            skipCostNoteAr = "إغلاق الحديث يخصم من ثباتك (-6) ومن علاقتك مع ليلى (-12).",
            exchanges = listOf(
                ConversationExchange(
                    speakerLineAr = "مرت ثلاثة أسابيع ولم تتناول وجبة واحدة دون متابعة رسائل العملاء.",
                    choices = listOf(
                        ConversationChoice(
                            id = "l_set_boundary",
                            lineAr = "معك حق؛ سأغلق الهاتف بعد الثامنة مساءً مرتين في الأسبوع.",
                            costNoteAr = "يُسجّل وعداً عائلياً أمام ليلى",
                            replyAr = "لا أطلب معجزة؛ أطلب فقط أن تعود قبل أن تنفد طاقتك.",
                            stanceDelta = 10,
                            moraleDelta = 6,
                            setsPromise = "إغلاق الهاتف مساءً مرتين أسبوعياً",
                        ),
                        ConversationChoice(
                            id = "l_explain_pressure",
                            lineAr = "هذه أشهر التأسيس الحاسمة؛ لا أملك ترف التوقّف الآن.",
                            costNoteAr = "يزيد التوتر العائلي (-8 ثقة)",
                            replyAr = "كل شهر تقول إنه الحاسم؛ انتبه قبل أن تدفع صحتك الفاتورة.",
                            stanceDelta = -8,
                            moraleDelta = -5,
                        ),
                    ),
                ),
                ConversationExchange(
                    speakerLineAr = "هل تثق أن الفريق قادر على حمل يوم واحد دون تدخلك الفوري؟",
                    choices = listOf(
                        ConversationChoice(
                            id = "l_trust_team",
                            lineAr = "نعم، عليّ أن أعلّمهم الاعتماد على أنفسهم.",
                            costNoteAr = "يحسّن التوازن (+6 ثقة)",
                            replyAr = "هذه أول علامة على أنك تبني شركة حقيقية لا وظيفة شاقة.",
                            stanceDelta = 6,
                            moraleDelta = 4,
                        ),
                        ConversationChoice(
                            id = "l_solo_burden",
                            lineAr = "في المرآب، كل عطل صغير يرتد إليّ مباشرة.",
                            costNoteAr = "يثبّت القلق (-4 ثقة)",
                            replyAr = "إذا بقيت وحدك في كل تفصيل فلن تصمد لنهاية السنة.",
                            stanceDelta = -4,
                            moraleDelta = -2,
                        ),
                    ),
                ),
                ConversationExchange(
                    speakerLineAr = "سأمر صباح السبت بقهوة هادئة خارج المرآب، هل ستأتي؟",
                    choices = listOf(
                        ConversationChoice(
                            id = "l_join_saturday",
                            lineAr = "سآتي بالتأكيد لساعة كاملة دون حاسوب.",
                            costNoteAr = "يدعم العلاقة (+5 ثقة)",
                            replyAr = "انتهى الأمر؛ السبت الساعة العاشرة.",
                            stanceDelta = 5,
                            moraleDelta = 5,
                        ),
                        ConversationChoice(
                            id = "l_maybe_later",
                            lineAr = "سأحاول إن سمحت مكالمات العملاء.",
                            costNoteAr = "يُخيّب الظن (-5 ثقة)",
                            replyAr = "سأنتظر حتى العاشرة والربع كما في المرة السابقة.",
                            stanceDelta = -5,
                            moraleDelta = -4,
                        ),
                    ),
                ),
            ),
        ),
        ConversationBeat(
            id = "conv_kareem_runway",
            personId = "kareem",
            personNameAr = "كريم الدسوقي",
            personRoleAr = "مستثمر ومستشار مبكر",
            skipCostNoteAr = "تجاهل نصيحة المستشار يخصم من علاقته بك (-12) ومن السمعة (-4).",
            exchanges = listOf(
                ConversationExchange(
                    speakerLineAr = "أرى مصروفات ثابتة ترتفع أسرع من نمو الإيراد المتكرر.",
                    choices = listOf(
                        ConversationChoice(
                            id = "k_show_discipline",
                            lineAr = "أضع سقفاً صارماً لأي مصروف لا يجلب إيراداً خلال شهرين.",
                            costNoteAr = "يرفع ثقة كريم (+8)",
                            replyAr = "انضباط السيولة هو ما يبقيك على الطاولة حين يتعثر منافسوك.",
                            stanceDelta = 8,
                            moraleDelta = 3,
                        ),
                        ConversationChoice(
                            id = "k_defend_growth",
                            lineAr = "نحن نشتري السرعة قبل أن تغلق منافستنا السوق.",
                            costNoteAr = "يثير قلق كريم (-6)",
                            replyAr = "السرعة دون وقود تنتهي على جانب الطريق في الشهر العاشر.",
                            stanceDelta = -6,
                            moraleDelta = -2,
                        ),
                    ),
                ),
                ConversationExchange(
                    speakerLineAr = "كم عميلاً سيدفع لك الشهر المقبل لو توقفت عن التسويق اليوم؟",
                    choices = listOf(
                        ConversationChoice(
                            id = "k_measure_retention",
                            lineAr = "أغلب إيرادنا الحالي يتجدد تلقائياً دون حملات.",
                            costNoteAr = "يُقنع المستشار (+5)",
                            replyAr = "هذا هو الرقم الوحيد الذي يستحق التباهي به.",
                            stanceDelta = 5,
                            moraleDelta = 3,
                        ),
                        ConversationChoice(
                            id = "k_admit_churn",
                            lineAr = "ما زلنا نعتمد على الإقناع المباشر في كل تجديد.",
                            costNoteAr = "شفافية مكلفة (-2 ثقة، تغذي الواقعية)",
                            replyAr = "اعتراف شجاع؛ أصلح الاحتفاظ بالعملاء قبل البحث عن أموال جديدة.",
                            stanceDelta = -2,
                            moraleDelta = 2,
                        ),
                    ),
                ),
                ConversationExchange(
                    speakerLineAr = "راجع كشف الشهر القادم بدقة؛ سأتصل بك بعد إغلاق الحسابات.",
                    choices = listOf(
                        ConversationChoice(
                            id = "k_send_ledger",
                            lineAr = "سأرسل لك الأرقام واضحة في موعدها.",
                            costNoteAr = "يعزّز الانضباط (+4 ثقة)",
                            replyAr = "جيد؛ الأرقام الواضحة تصنع قرارات واضحة.",
                            stanceDelta = 4,
                            moraleDelta = 2,
                        ),
                        ConversationChoice(
                            id = "k_keep_distance",
                            lineAr = "سنركز على التنفيذ أولاً ثم نشارك الملخص لاحقاً.",
                            costNoteAr = "يُقلّل التواصل (-4 ثقة)",
                            replyAr = "كما تشاء، لكن السيولة لا تنتظر الملخصات.",
                            stanceDelta = -4,
                            moraleDelta = -1,
                        ),
                    ),
                ),
            ),
        ),
    )
}
