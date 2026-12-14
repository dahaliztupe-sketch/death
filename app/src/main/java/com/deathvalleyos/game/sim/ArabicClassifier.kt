package com.deathvalleyos.game.sim

/**
 * Deterministic offline Arabic free-text classifier (Section 10.4 & 10.8).
 * Maps free-form Arabic strategy text into the bounded simulation outcome space with zero network calls.
 */
object ArabicClassifier {
    enum class IntentBucket(val labelAr: String) {
        COST_CUT("تقليص النفقات وحماية السيولة"),
        PRODUCT_PUSH("تطوير المنتج ومعالجة الدين التقني"),
        RUSH_GROWTH("تسريع النمو والتسويق الهجومي"),
        TEAM_CARE("دعم الفريق وتخفيف الضغط"),
        RECKLESS_GAMBLE("مغامرة غير محسوبة عالية المخاطر"),
    }

    data class ClassificationResult(
        val bucket: IntentBucket,
        val confidenceLabelAr: String,
        val option: CardOption,
    )

    internal val costKeywords = listOf(
        "خفض", "تقليص", "توفير", "إيجار", "مصروف", "ميزانية", "نفقات", "تأجيل", "سيولة", "اقتصاد", "وفر",
    )
    internal val productKeywords = listOf(
        "منتج", "كود", "برمج", "إصلاح", "أعطال", "دين", "تقني", "جودة", "اختبار", "تحديث", "هندس", "خادم",
    )
    internal val growthKeywords = listOf(
        "تسويق", "عملاء", "إعلان", "مبيع", "إطلاق", "توسع", "شراكة", "سوق", "نمو", "صفقة", "مستثمر", "حملة",
    )
    internal val teamKeywords = listOf(
        "فريق", "راحة", "إجازة", "مكافأة", "توظيف", "صحة", "نوم", "توازن", "حوار", "اجتماع", "استماع", "رواتب",
    )

    fun classify(rawInput: String, state: RunState): ClassificationResult {
        val text = rawInput.trim()
        if (text.length < 4) {
            return buildResult(IntentBucket.RECKLESS_GAMBLE, "ثقة منخفضة (عبارة قصيرة جداً)", text)
        }

        val scores = mapOf(
            IntentBucket.COST_CUT to costKeywords.count { text.contains(it) },
            IntentBucket.PRODUCT_PUSH to productKeywords.count { text.contains(it) },
            IntentBucket.RUSH_GROWTH to growthKeywords.count { text.contains(it) },
            IntentBucket.TEAM_CARE to teamKeywords.count { text.contains(it) },
        )
        val best = scores.maxByOrNull { it.value }
        val bucket = if (best == null || best.value == 0) {
            // Deterministic fallback tied to state parity when no keyword matches
            if (state.runwayMonths() <= 4) IntentBucket.COST_CUT else IntentBucket.RECKLESS_GAMBLE
        } else {
            best.key
        }
        val confidence = if ((best?.value ?: 0) >= 2) "تطابق واضح" else "تقدير مبدئي"
        return buildResult(bucket, confidence, text)
    }

    private fun buildResult(
        bucket: IntentBucket,
        confidenceLabelAr: String,
        rawText: String,
    ): ClassificationResult {
        val option = when (bucket) {
            IntentBucket.COST_CUT -> CardOption(
                id = "ft_cost_cut",
                labelAr = rawText.ifBlank { bucket.labelAr },
                effectSummaryAr = "يرفع السيولة ويُبطئ وتيرة السوق قليلاً",
                delta = MeterDelta(cash = 14_000, pmf = -3, techDebt = 2, mental = -3, teamMorale = -4),
                outcomeLineAr = "ضغطت النفقات هذا الشهر فاستعادت الخزينة بعض الأنفاس على حساب حماس الفريق.",
                severity = Severity.STRAIN,
                targetPersonId = "kareem",
                stanceDelta = 6,
            )
            IntentBucket.PRODUCT_PUSH -> CardOption(
                id = "ft_product_push",
                labelAr = rawText.ifBlank { bucket.labelAr },
                effectSummaryAr = "يُصلح الدين التقني ويرفع الملاءمة مقابل الجهد",
                delta = MeterDelta(cash = -5_000, pmf = 7, techDebt = -10, health = -4, mental = -4),
                outcomeLineAr = "انكب الفريق على تنظيف البنية التقنية فهدأت الأعطال واقترب المنتج من السوق.",
                severity = Severity.CALM,
                targetPersonId = "tariq",
                stanceDelta = 8,
                addsMark = HistoryMark.SERVER_PATCH,
            )
            IntentBucket.RUSH_GROWTH -> CardOption(
                id = "ft_rush_growth",
                labelAr = rawText.ifBlank { bucket.labelAr },
                effectSummaryAr = "قفزة سريعة في السوق مقابل حرق مالي ودين تقني",
                delta = MeterDelta(cash = -14_000, pmf = 11, techDebt = 12, reputation = 6, mental = -6),
                outcomeLineAr = "دفعت بحملة جريئة جذبت عملاء جدداً، لكن الخوادم تئن تحت الضغط.",
                severity = Severity.STRAIN,
                targetPersonId = "salma",
                stanceDelta = -5,
                addsMark = HistoryMark.FRAMED_MILESTONE,
            )
            IntentBucket.TEAM_CARE -> CardOption(
                id = "ft_team_care",
                labelAr = rawText.ifBlank { bucket.labelAr },
                effectSummaryAr = "يرفع ثبات المؤسِّس والفريق مقابل كلفة مالية",
                delta = MeterDelta(cash = -7_000, pmf = -2, health = 9, mental = 11, teamMorale = 12),
                outcomeLineAr = "خفّفت وتيرة العمل وأصغيت للفريق، فاستعاد الجميع توازنهم قبل العاصفة التالية.",
                severity = Severity.CALM,
                targetPersonId = "nada",
                stanceDelta = 10,
            )
            IntentBucket.RECKLESS_GAMBLE -> CardOption(
                id = "ft_reckless_gamble",
                labelAr = rawText.ifBlank { bucket.labelAr },
                effectSummaryAr = "تقلب حاد غير مضمون بين الملاءمة والإرهاق",
                delta = MeterDelta(cash = -9_000, pmf = 5, techDebt = 9, health = -7, mental = -9, reputation = 2),
                outcomeLineAr = "تحركت بخطوة مرتجلة أربكت التخطيط الداخلي رغم لفتها لأنظار السوق.",
                severity = Severity.CRITICAL,
                targetPersonId = "layla",
                stanceDelta = -8,
                addsMark = HistoryMark.COFFEE_CLUTTER,
            )
        }
        return ClassificationResult(bucket, confidenceLabelAr, option)
    }
}
