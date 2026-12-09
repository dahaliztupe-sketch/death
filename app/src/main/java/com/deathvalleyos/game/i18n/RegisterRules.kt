package com.deathvalleyos.game.i18n

/**
 * Single authoritative Arabic register & character voice specification (Section 8.8).
 * Confirmed register: Neutral Modern Standard Arabic throughout UI, cards, receipts, and dialogue.
 */
object RegisterRules {
    const val REGISTER_NAME = "Neutral Modern Standard Arabic (الفصحى المعاصرة المحايدة)"
    const val MAX_SENTENCE_WORDS = 22
    const val DIGITS_RULE = "Western digits 0-9 isolated inside Bidi markers"

    /**
     * Banned colloquialisms, filler hype, or broken mechanical phrases that must never appear
     * in player-facing MSA text.
     */
    val BANNED_CONSTRUCTIONS = listOf(
        "عشان",
        "إيه ده",
        "بصراحة كده",
        "يلا بينا",
        "مش مهم",
        "خلاص بقى",
        "سيتم لاحقاً",
        "TODO",
        "FIXME",
        "Lorem",
        "undefined",
        "null",
    )

    /**
     * Technical/domain allowlist permitted only inside explicit Bidi-isolated badges if ever needed.
     * Player-facing UI text aims for zero English words.
     */
    val ALLOWED_LATIN_TOKENS = setOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9")

    data class VoiceSheet(
        val personId: String,
        val displayName: String,
        val roleAr: String,
        val cadenceRule: String,
        val vocabularyBias: List<String>,
        val forbiddenPhrases: List<String>,
        val signatureTic: String,
    )

    val VOICE_SHEETS = listOf(
        VoiceSheet(
            personId = "tariq",
            displayName = "طارق المنصور",
            roleAr = "المهندس المؤسس الأول",
            cadenceRule = "جمل قصيرة ومباشرة تركز على البنية التقنية والديون البرمجية.",
            vocabularyBias = listOf("الخادم", "البنية", "الدين التقني", "الاستقرار"),
            forbiddenPhrases = listOf("التسويق أولاً", "لا بأس بالتأجيل"),
            signatureTic = "يختم عباراته بتقدير زمني دقيق.",
        ),
        VoiceSheet(
            personId = "salma",
            displayName = "سلمى الشاذلي",
            roleAr = "مؤسِّسة الشركة المنافِسة",
            cadenceRule = "نبرة حاسمة واثقة تقيس كل شيء بسرعة السوق والحصة.",
            vocabularyBias = listOf("السوق", "السباق", "العملاء", "الفرصة"),
            forbiddenPhrases = listOf("لننتظر شهراً آخر"),
            signatureTic = "تشير دائماً إلى ما تفعله شركتها الآن.",
        ),
        VoiceSheet(
            personId = "kareem",
            displayName = "كريم الدسوقي",
            roleAr = "مستثمر ومستشار مبكر",
            cadenceRule = "لغة هادئة متزنة تربط كل قرار بعمر السيولة ومعدل الحرق.",
            vocabularyBias = listOf("السيولة", "الأشهر المتبقية", "العائد", "الانضباط"),
            forbiddenPhrases = listOf("أنفق بلا حساب"),
            signatureTic = "يعيد أي نقاش إلى رقم السيولة.",
        ),
        VoiceSheet(
            personId = "nada",
            displayName = "ندى فؤاد",
            roleAr = "أخصائية المنتج والعملاء",
            cadenceRule = "تركز على صوت المستخدمين وإرهاق الفريق اليومي.",
            vocabularyBias = listOf("العميل", "الثقة", "الضغط", "الوضوح"),
            forbiddenPhrases = listOf("الأرقام أهم من الفريق"),
            signatureTic = "تبدأ ملاحظاتها بما سمعته من المستخدمين.",
        ),
        VoiceSheet(
            personId = "layla",
            displayName = "ليلى حسن",
            roleAr = "شريكة الحياة خارج الشركة",
            cadenceRule = "جمل دافئة لكنها حازمة تقيس ثمن السهر والغياب.",
            vocabularyBias = listOf("الصحة", "البيت", "الساعة", "الراحة"),
            forbiddenPhrases = listOf("الشركة أولاً دائماً"),
            signatureTic = "تذكّر بالوقت الذي يمر خارج الشاشة.",
        ),
    )

    fun auditText(text: String, isExpositionTagged: Boolean = false): List<String> {
        val violations = mutableListOf<String>()
        if (isExpositionTagged) {
            violations += "النص موسوم كشرح سردي مباشر مخالف لقاعدة المنع."
        }
        BANNED_CONSTRUCTIONS.forEach { banned ->
            if (text.contains(banned, ignoreCase = true)) {
                violations += "تعبير محظور: $banned"
            }
        }
        val latinWords = Regex("[A-Za-z]{2,}").findAll(text).map { it.value }.toList()
        latinWords.forEach { word ->
            if (word !in ALLOWED_LATIN_TOKENS) {
                violations += "كلمة لاتينية غير مسموحة في واجهة اللاعب: $word"
            }
        }
        return violations
    }
}
