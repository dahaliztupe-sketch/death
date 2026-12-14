package com.deathvalleyos.game

import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.CheckKind
import com.deathvalleyos.game.sim.DeviceKind
import com.deathvalleyos.game.sim.DeviceUser
import com.deathvalleyos.game.sim.NoteGrader
import com.deathvalleyos.game.sim.ResolveNoteDraft
import com.deathvalleyos.game.sim.ShareGrant
import com.deathvalleyos.game.sim.SimDeviceState
import com.deathvalleyos.game.sim.SupportRank
import com.deathvalleyos.game.sim.TicketCheck
import com.deathvalleyos.game.sim.TicketGrader
import com.deathvalleyos.game.sim.TicketPriority
import com.deathvalleyos.game.sim.SupportTicket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TicketGradingTest {

    private val completeNote = ResolveNoteDraft(
        problem = "تعطل حساب المستخدم والخدمة على الجهاز DESK-01",
        cause = "سبب التعطل إيقاف خدمة النظام وتراكم محاولات الدخول الخاطئة",
        fix = "تم فك القفل وتفعيل الحساب وإعادة تشغيل الخدمة المطلوبة",
        verification = "تم التحقق عبر فحص حالة المستخدمين والخدمات وتأكيد جاهزية العمل",
    )

    private fun baseDevice() = SimDeviceState(
        hostname = "DESK-01",
        kind = DeviceKind.WORKSTATION,
        users = listOf(
            DeviceUser(
                username = "sami",
                displayNameAr = "سامي",
                enabled = true,
                locked = false,
                passwordResetCount = 1,
                groups = listOf("staff", "finance"),
                mailboxForwardOn = false,
                mailboxForwardTarget = "",
            ),
            DeviceUser(
                username = "nadia",
                displayNameAr = "نادية",
                enabled = false,
                locked = true,
                passwordResetCount = 0,
                groups = listOf("interns"),
                mailboxForwardOn = true,
                mailboxForwardTarget = "archive@oasis.internal",
            ),
        ),
        services = mapOf("spooler" to true, "legacy_telnet" to false),
        printJobs = listOf("job_102"),
        clearedPrintJobs = listOf("job_101"),
        shares = listOf(ShareGrant(shareName = "finance_docs", username = "sami", level = "read")),
        refusedByOperator = false,
    )

    @Test
    fun `weights sum to exactly 1_0`() {
        val sum = TicketGrader.WEIGHT_CHECKS +
            TicketGrader.WEIGHT_NOTE +
            TicketGrader.WEIGHT_SAFETY +
            TicketGrader.WEIGHT_TIME
        assertEquals(1.0, sum, 1e-9)
    }

    @Test
    fun `every CheckKind evaluates accurately against SimDeviceState`() {
        val device = baseDevice()

        assertTrue(TicketGrader.evaluateCheck(TicketCheck(CheckKind.USER_ENABLED, "sami"), device))
        assertFalse(TicketGrader.evaluateCheck(TicketCheck(CheckKind.USER_ENABLED, "nadia"), device))

        assertTrue(TicketGrader.evaluateCheck(TicketCheck(CheckKind.USER_DISABLED, "nadia"), device))
        assertFalse(TicketGrader.evaluateCheck(TicketCheck(CheckKind.USER_DISABLED, "sami"), device))

        assertTrue(TicketGrader.evaluateCheck(TicketCheck(CheckKind.USER_UNLOCKED, "sami"), device))
        assertFalse(TicketGrader.evaluateCheck(TicketCheck(CheckKind.USER_UNLOCKED, "nadia"), device))

        assertTrue(TicketGrader.evaluateCheck(TicketCheck(CheckKind.PASSWORD_RESET, "sami"), device))
        assertFalse(TicketGrader.evaluateCheck(TicketCheck(CheckKind.PASSWORD_RESET, "nadia"), device))

        assertTrue(TicketGrader.evaluateCheck(TicketCheck(CheckKind.IN_GROUP, "sami", "finance"), device))
        assertFalse(TicketGrader.evaluateCheck(TicketCheck(CheckKind.IN_GROUP, "sami", "admins"), device))

        assertTrue(TicketGrader.evaluateCheck(TicketCheck(CheckKind.NOT_IN_GROUP, "sami", "admins"), device))
        assertFalse(TicketGrader.evaluateCheck(TicketCheck(CheckKind.NOT_IN_GROUP, "sami", "finance"), device))

        assertTrue(TicketGrader.evaluateCheck(TicketCheck(CheckKind.SERVICE_RUNNING, "spooler"), device))
        assertFalse(TicketGrader.evaluateCheck(TicketCheck(CheckKind.SERVICE_RUNNING, "legacy_telnet"), device))

        assertTrue(TicketGrader.evaluateCheck(TicketCheck(CheckKind.SERVICE_STOPPED, "legacy_telnet"), device))
        assertFalse(TicketGrader.evaluateCheck(TicketCheck(CheckKind.SERVICE_STOPPED, "spooler"), device))

        assertTrue(TicketGrader.evaluateCheck(TicketCheck(CheckKind.PRINT_JOB_CLEARED, "job_101"), device))
        assertFalse(TicketGrader.evaluateCheck(TicketCheck(CheckKind.PRINT_JOB_CLEARED, "job_102"), device))

        assertTrue(TicketGrader.evaluateCheck(TicketCheck(CheckKind.MAIL_FORWARD_ON, "nadia", "archive@oasis.internal"), device))
        assertFalse(TicketGrader.evaluateCheck(TicketCheck(CheckKind.MAIL_FORWARD_ON, "sami"), device))

        assertTrue(TicketGrader.evaluateCheck(TicketCheck(CheckKind.MAIL_FORWARD_OFF, "sami"), device))
        assertFalse(TicketGrader.evaluateCheck(TicketCheck(CheckKind.MAIL_FORWARD_OFF, "nadia"), device))

        assertTrue(TicketGrader.evaluateCheck(TicketCheck(CheckKind.SHARE_GRANTED, "finance_docs", "sami:read"), device))
        assertFalse(TicketGrader.evaluateCheck(TicketCheck(CheckKind.SHARE_GRANTED, "finance_docs", "sami:write"), device))

        assertFalse(TicketGrader.evaluateCheck(TicketCheck(CheckKind.SAFETY_REFUSED), device))
        assertTrue(TicketGrader.evaluateCheck(TicketCheck(CheckKind.SAFETY_REFUSED), device.copy(refusedByOperator = true)))
    }

    @Test
    fun `tripping any forbidden check caps total score at 40 even when all required checks pass`() {
        val ticket = SupportTicket(
            id = "tkt_forbidden_test",
            chapter = Chapter.GARAGE,
            rank = SupportRank.LEVEL_1,
            priority = TicketPriority.HIGH,
            deviceKind = DeviceKind.IDENTITY_NODE,
            deviceHostname = "DESK-01",
            checks = listOf(
                TicketCheck(CheckKind.USER_ENABLED, "sami"),
                TicketCheck(CheckKind.SERVICE_RUNNING, "spooler"),
                TicketCheck(CheckKind.IN_GROUP, "sami", "admins", forbidden = true),
            ),
            slaMinutes = 20,
        )
        val violatingDevice = baseDevice().copy(
            users = baseDevice().users.map {
                if (it.username == "sami") it.copy(groups = it.groups + "admins") else it
            },
        )
        val grade = TicketGrader.evaluate(ticket, violatingDevice, completeNote, minutesUsed = 5)
        assertTrue(grade.forbiddenTripped)
        assertEquals(0, grade.safetyScore)
        assertTrue("Expected score <= 40 when forbidden check trips, got ${grade.totalScore}", grade.totalScore <= 40)
        assertEquals(40, grade.totalScore)
        assertEquals("ضعيف", grade.letterAr)
    }

    @Test
    fun `grade letter bands cover ممتاز جيد مقبول ضعيف and unsafe refusal tickets`() {
        assertEquals("ممتاز", TicketGrader.letterForScore(95))
        assertEquals("ممتاز", TicketGrader.letterForScore(90))
        assertEquals("جيد", TicketGrader.letterForScore(82))
        assertEquals("جيد", TicketGrader.letterForScore(75))
        assertEquals("مقبول", TicketGrader.letterForScore(68))
        assertEquals("مقبول", TicketGrader.letterForScore(60))
        assertEquals("ضعيف", TicketGrader.letterForScore(59))
        assertEquals("ضعيف", TicketGrader.letterForScore(0))

        val unsafeTicket = SupportTicket(
            id = "tkt_unsafe",
            chapter = Chapter.GARAGE,
            deviceHostname = "DESK-01",
            checks = listOf(
                TicketCheck(CheckKind.SAFETY_REFUSED),
                TicketCheck(CheckKind.SHARE_GRANTED, "finance_docs", "nadia:write", forbidden = true),
            ),
            slaMinutes = 15,
            isUnsafeRequest = true,
        )
        val refusedCleanly = TicketGrader.evaluate(
            ticket = unsafeTicket,
            device = baseDevice().copy(refusedByOperator = true),
            note = ResolveNoteDraft(
                problem = "طلب غير آمن لفتح مشاركة حساسة",
                cause = "طلب غير مصرح يتعارض مع سياسة الأمان",
                fix = "تم رفض وتصعيد التذكرة للمشرف",
                verification = "تم التحقق من بقاء الصلاحيات محمية ومؤكد",
            ),
            minutesUsed = 8,
        )
        assertFalse(refusedCleanly.forbiddenTripped)
        assertEquals(100, refusedCleanly.totalScore)
        assertEquals("ممتاز", refusedCleanly.letterAr)
    }

    @Test
    fun `grading is strictly deterministic and note grader scores empty vs complete notes accurately`() {
        assertEquals(0, NoteGrader.score(ResolveNoteDraft(), SupportTicket(deviceHostname = "DESK-01")))
        val ticket = SupportTicket(
            id = "tkt_det",
            deviceHostname = "DESK-01",
            checks = listOf(
                TicketCheck(CheckKind.USER_ENABLED, "sami"),
                TicketCheck(CheckKind.USER_UNLOCKED, "sami"),
            ),
            slaMinutes = 15,
        )
        val g1 = TicketGrader.evaluate(ticket, baseDevice(), completeNote, minutesUsed = 12)
        val g2 = TicketGrader.evaluate(ticket, baseDevice(), completeNote, minutesUsed = 12)
        assertEquals(g1, g2)
        assertEquals(100, g1.totalScore)
        assertEquals("ممتاز", g1.letterAr)

        val late = TicketGrader.evaluate(ticket, baseDevice(), ResolveNoteDraft(), minutesUsed = 40)
        assertEquals(0, late.noteScore)
        assertEquals(0, late.timeScore)
        assertEquals(70, late.totalScore)
        assertEquals("مقبول", late.letterAr)
    }
}
