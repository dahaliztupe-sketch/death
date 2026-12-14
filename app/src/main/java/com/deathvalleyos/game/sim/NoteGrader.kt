package com.deathvalleyos.game.sim

/**
 * Pure deterministic grader for the four-field helpdesk resolution note:
 * problem, cause, fix, and verification.
 * Reuses ArabicClassifier keyword collections for cause matching.
 */
object NoteGrader {

    private val problemKeywords = listOf(
        "مشكلة", "تعطل", "توقف", "قفل", "مقفل", "حساب", "طابعة", "بريد", "مجلد", "مشاركة",
        "صلاحية", "خدمة", "توجيه", "دخول", "كلمة", "مرور", "طلب", "مستخدم", "جهاز", "غير آمن",
    )

    private val helpdeskCauseKeywords = listOf(
        "سبب", "بسبب", "نتيجة", "تراكم", "انتهاء", "تعطيل", "قفل", "محاولة", "خاطئة",
        "صلاحية", "إعداد", "توجيه", "طابور", "معلق", "موقوف", "سياسة", "خطر", "أمان", "غير مصرح",
    )

    private val fixActionKeywords = listOf(
        "تم", "تفعيل", "تعطيل", "فك", "فتح", "إعادة", "تعيين", "إضافة", "إزالة", "تشغيل",
        "إيقاف", "تنظيف", "مسح", "إلغاء", "منح", "رفض", "تصعيد", "تحديث",
        "enable", "disable", "unlock", "reset", "start", "stop", "clear", "grant", "forward",
    )

    private val verificationKeywords = listOf(
        "تم التحقق", "تحقق", "فحص", "اختبار", "تأكد", "مؤكد", "نشط", "يعمل", "جاهز", "مستقر",
        "مكتمل", "حالة", "أمر", "استعلام", "مغلق", "تم الإبلاغ",
        "users", "services", "queue", "shares", "mailboxes", "groups",
    )

    fun score(note: ResolveNoteDraft, ticket: SupportTicket): Int {
        val problemScore = scoreProblem(note.problem.trim(), ticket)
        val causeScore = scoreCause(note.cause.trim())
        val fixScore = scoreFix(note.fix.trim())
        val verificationScore = scoreVerification(note.verification.trim())
        return (problemScore + causeScore + fixScore + verificationScore).coerceIn(0, 100)
    }

    private fun scoreProblem(text: String, ticket: SupportTicket): Int {
        if (text.isEmpty()) return 0
        var pts = 0
        if (text.length >= 6) pts += 10
        if (text.length >= 16) pts += 3
        val lower = text.lowercase()
        val hasKeyword = problemKeywords.any { lower.contains(it) } ||
            lower.contains(ticket.deviceHostname.lowercase()) ||
            ticket.checks.any { it.target.isNotBlank() && lower.contains(it.target.lowercase()) }
        if (hasKeyword) pts += 12
        return pts.coerceIn(0, 25)
    }

    private fun scoreCause(text: String): Int {
        if (text.isEmpty()) return 0
        var pts = 0
        if (text.length >= 6) pts += 8
        if (text.length >= 14) pts += 2
        val lower = text.lowercase()
        val classifierPool = ArabicClassifier.productKeywords +
            ArabicClassifier.costKeywords +
            ArabicClassifier.growthKeywords +
            ArabicClassifier.teamKeywords
        val matchesClassifier = classifierPool.any { lower.contains(it) }
        val matchesHelpdesk = helpdeskCauseKeywords.any { lower.contains(it) }
        if (matchesClassifier || matchesHelpdesk) pts += 15
        return pts.coerceIn(0, 25)
    }

    private fun scoreFix(text: String): Int {
        if (text.isEmpty()) return 0
        var pts = 0
        if (text.length >= 6) pts += 8
        if (text.length >= 14) pts += 2
        val lower = text.lowercase()
        if (fixActionKeywords.any { lower.contains(it) }) pts += 15
        return pts.coerceIn(0, 25)
    }

    private fun scoreVerification(text: String): Int {
        if (text.isEmpty()) return 0
        var pts = 0
        if (text.length >= 6) pts += 10
        if (text.length >= 14) pts += 2
        val lower = text.lowercase()
        if (verificationKeywords.any { lower.contains(it) }) pts += 13
        return pts.coerceIn(0, 25)
    }
}
