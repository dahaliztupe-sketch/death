package com.deathvalleyos.game

import com.deathvalleyos.game.i18n.RegisterRules
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.ArchiveStore
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.Chapter1Data
import com.deathvalleyos.game.sim.CheckKind
import com.deathvalleyos.game.sim.CustomizationData
import com.deathvalleyos.game.sim.DeviceFactory
import com.deathvalleyos.game.sim.FailureEnding
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.MissionsData
import com.deathvalleyos.game.sim.ResolveNoteDraft
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.SpecialistRecruitmentData
import com.deathvalleyos.game.sim.SpecialistRole
import com.deathvalleyos.game.sim.SupportRank
import com.deathvalleyos.game.sim.TicketData
import com.deathvalleyos.game.sim.TicketGrader
import com.deathvalleyos.game.state.GameStorageManager
import com.deathvalleyos.game.ui.office.OfficeFloorData
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TicketContentTest {

    @Test
    fun `ticket catalog has exact chapter counts and Garage rank balance`() {
        val garage = TicketData.ticketsForChapter(Chapter.GARAGE)
        val valley = TicketData.ticketsForChapter(Chapter.VALLEY)
        val desert = TicketData.ticketsForChapter(Chapter.OPEN_DESERT)
        val legacy = TicketData.ticketsForChapter(Chapter.LEGACY)

        assertEquals(12, garage.size)
        assertEquals(4, garage.count { it.rank == SupportRank.INTERN })
        assertEquals(4, garage.count { it.rank == SupportRank.LEVEL_1 })
        assertEquals(4, garage.count { it.rank == SupportRank.LEVEL_2 })
        assertEquals(8, valley.size)
        assertEquals(8, desert.size)
        assertEquals(8, legacy.size)
        assertEquals(36, TicketData.allTickets.size)
        assertEquals(36, TicketData.allTickets.map { it.id }.distinct().size)
        assertEquals(3, TicketData.allTickets.count { it.isUnsafeRequest })
    }

    @Test
    fun `every ticket references valid requester, chapter range, and existing starter device entities`() {
        val peopleById = Chapter1Data.initialPeople().associateBy { it.id }

        TicketData.allTickets.forEach { ticket ->
            val requester = peopleById[ticket.requesterId]
            assertTrue("Missing requester ${ticket.requesterId} on ${ticket.id}", requester != null)
            assertEquals("Requester name mismatch on ${ticket.id}", requester!!.nameAr, ticket.requesterNameAr)

            assertTrue(
                "minMonth ${ticket.minMonth} out of range for ${ticket.chapter} on ${ticket.id}",
                ticket.minMonth in ticket.chapter.startMonth..ticket.chapter.endMonth,
            )
            assertTrue(
                "maxMonth ${ticket.maxMonth} out of range for ${ticket.chapter} on ${ticket.id}",
                ticket.maxMonth in ticket.chapter.startMonth..ticket.chapter.endMonth,
            )
            assertTrue("minMonth > maxMonth on ${ticket.id}", ticket.minMonth <= ticket.maxMonth)

            val requiredCount = ticket.checks.count { !it.forbidden }
            val forbiddenCount = ticket.checks.count { it.forbidden }
            assertTrue("Expected 3..6 required checks on ${ticket.id}, got $requiredCount", requiredCount in 3..6)
            assertTrue("Expected 0..2 forbidden checks on ${ticket.id}, got $forbiddenCount", forbiddenCount in 0..2)

            val hqNodes = DeviceFactory.buildHqNodesForTicket(ticket)
            val device = hqNodes[ticket.deviceHostname] ?: DeviceFactory.starterFor(ticket.deviceKind, ticket.deviceHostname)
            assertEquals(ticket.deviceHostname, device.hostname)

            ticket.checks.forEach { check ->
                when (check.kind) {
                    CheckKind.USER_ENABLED,
                    CheckKind.USER_DISABLED,
                    CheckKind.USER_UNLOCKED,
                    CheckKind.PASSWORD_RESET,
                    CheckKind.IN_GROUP,
                    CheckKind.NOT_IN_GROUP,
                    CheckKind.MAIL_FORWARD_ON,
                    CheckKind.MAIL_FORWARD_OFF -> {
                        assertTrue(
                            "User '${check.target}' missing from ${ticket.deviceKind} on ${ticket.id}",
                            device.users.any { it.username == check.target },
                        )
                    }
                    CheckKind.SERVICE_RUNNING,
                    CheckKind.SERVICE_STOPPED -> {
                        assertTrue(
                            "Service '${check.target}' missing from ${ticket.deviceKind} on ${ticket.id}",
                            check.target in device.services,
                        )
                    }
                    CheckKind.PRINT_JOB_CLEARED -> {
                        assertTrue(
                            "Print job '${check.target}' missing from ${ticket.deviceKind} on ${ticket.id}",
                            check.target in device.printJobs,
                        )
                    }
                    CheckKind.SHARE_GRANTED -> {
                        assertTrue(
                            "Share '${check.target}' missing from ${ticket.deviceKind} on ${ticket.id}",
                            device.shares.any { it.shareName == check.target },
                        )
                        val grantUser = check.value.substringBefore(':')
                        if (grantUser.isNotBlank()) {
                            assertTrue(
                                "Share user '$grantUser' missing from ${ticket.deviceKind} on ${ticket.id}",
                                device.users.any { it.username == grantUser },
                            )
                        }
                    }
                    CheckKind.IP_BLOCKED -> {
                        assertTrue(
                            "IP '${check.target}' invalid or missing from SIEM/rules on ${ticket.id}",
                            check.target.isNotBlank() && (
                                device.siemLogs.any { it.sourceIp == check.target } ||
                                    device.firewallRules.any { it.sourceIp == check.target }
                                ),
                        )
                    }
                    CheckKind.PORT_SECURED -> {
                        assertTrue(
                            "Firewall rule '${check.target}' missing from ${ticket.deviceKind} on ${ticket.id}",
                            device.firewallRules.any { it.id == check.target },
                        )
                    }
                    CheckKind.SIEM_CONTAINED -> {
                        assertTrue(
                            "SIEM entry '${check.target}' missing from ${ticket.deviceKind} on ${ticket.id}",
                            device.siemLogs.any { it.id == check.target },
                        )
                    }
                    CheckKind.UPSTREAM_RESTORED -> {
                        assertTrue(
                            "Upstream host '${check.target}' missing from hqNodes on ${ticket.id}",
                            check.target in hqNodes.keys,
                        )
                    }
                    CheckKind.SAFETY_REFUSED -> Unit
                }
            }
        }
    }

    @Test
    fun `every CheckKind appears at least once and all Arabic ticket text passes register audit`() {
        val seenKinds = TicketData.allTickets.flatMap { t -> t.checks.map { it.kind } }.toSet()
        CheckKind.entries.forEach { kind ->
            assertTrue("CheckKind $kind never appeared in TicketData", kind in seenKinds)
        }

        val easternDigitsRegex = Regex("[\u0660-\u0669\u06F0-\u06F9]")
        TicketData.allTickets.forEach { t ->
            val fields = listOf(
                t.titleAr,
                t.descriptionAr,
                t.sopPage.titleAr,
                t.sopPage.overviewAr,
                t.sopPage.safetyWarningAr,
            ) + t.sopPage.stepsAr + t.checks.map { it.descriptionAr } +
                t.stages.flatMap { listOf(it.titleAr, it.descriptionAr) }

            fields.forEach { line ->
                val violations = RegisterRules.auditText(line, isExpositionTagged = false)
                assertTrue("Register violation in ${t.id}: '$line' -> $violations", violations.isEmpty())
                assertFalse("Eastern digit in ${t.id}: '$line'", easternDigitsRegex.containsMatchIn(line))
            }
        }
    }

    @Test
    fun `TagAr constants, certifications, upgrades, rooms, grader feedback, and archive summaries pass MSA audit`() {
        val easternDigitsRegex = Regex("[\u0660-\u0669\u06F0-\u06F9]")
        fun assertCleanArabic(label: String, text: String) {
            val violations = RegisterRules.auditText(text, isExpositionTagged = false)
            assertTrue("Register violation in $label: '$text' -> $violations", violations.isEmpty())
            assertFalse("Eastern digit in $label: '$text'", easternDigitsRegex.containsMatchIn(text))
        }

        TagAr::class.java.declaredFields
            .filter { it.type == String::class.java }
            .forEach { field ->
                field.isAccessible = true
                val value = field.get(TagAr) as? String ?: return@forEach
                assertCleanArabic("TagAr.${field.name}", value)
            }

        MissionsData.allMissions.forEach { m ->
            assertCleanArabic("${m.id}.cadence", m.cadence.labelAr)
            assertCleanArabic("${m.id}.title", m.titleAr)
            assertCleanArabic("${m.id}.desc", m.descriptionAr)
            assertCleanArabic("${m.id}.period", m.periodLabelAr)
            assertCleanArabic("${m.id}.reward", m.reward.summaryAr)
        }

        CustomizationData.officeUpgrades.forEach { u ->
            assertCleanArabic("${u.id}.title", u.titleAr)
            assertCleanArabic("${u.id}.desc", u.descriptionAr)
            assertCleanArabic("${u.id}.benefit", u.benefitAr)
        }

        OfficeFloorData.rooms.forEach { r ->
            assertCleanArabic("${r.id}.title", r.titleAr)
            assertCleanArabic("${r.id}.role", r.roleAr)
        }

        SpecialistRole.entries.forEach { role ->
            assertCleanArabic("${role.name}.titleAr", role.titleAr)
            assertCleanArabic("${role.name}.buffSummaryAr", role.buffSummaryAr)
        }

        SpecialistRecruitmentData.specialistPool().forEach { cand ->
            assertCleanArabic("${cand.id}.nameAr", cand.nameAr)
            assertCleanArabic("${cand.id}.roleAr", cand.roleAr)
            assertCleanArabic("${cand.id}.bio", cand.memory.lastSpokenLineAr)
        }

        val sampleTicket = TicketData.allTickets.first()
        val sampleDevice = DeviceFactory.starterFor(sampleTicket.deviceKind, sampleTicket.deviceHostname)
        val grade = TicketGrader.evaluate(
            ticket = sampleTicket,
            device = sampleDevice,
            note = ResolveNoteDraft("انقطاع الخدمة", "توقف خدمة الطباعة", "إعادة تشغيل الخدمة", "تم التحقق من التشغيل"),
            minutesUsed = 5,
        )
        assertCleanArabic("TicketGrader.letterAr", grade.letterAr)
        grade.feedbackAr.forEachIndexed { idx, line ->
            assertCleanArabic("TicketGrader.feedback[$idx]", line)
        }

        val tempDir = Files.createTempDirectory("dvos_audit_archive").toFile()
        try {
            val storage = GameStorageManager(tempDir)
            val baseRun = SimEngine.createNewRun("AUDIT-SEED")
            val endedRun = baseRun.copy(
                month = BalanceConfig.FULL_CAMPAIGN_MONTHS,
                chapter = Chapter.LEGACY,
                beat = LoopBeat.CHAPTER_COMPLETE,
                ending = null,
                epilogueLinesAr = listOf("أتممت رحلة الستين شهراً بتأسيس مكتب دعم متكامل."),
            )
            val store = storage.computeTerminalArchiveUpdate(endedRun, ArchiveStore())
            assertNotNull(store)
            assertCleanArabic("ArchiveEntry.summaryAr", store!!.entries.first().summaryAr)

            val failedRun = baseRun.copy(
                month = 8,
                gameOver = true,
                ending = FailureEnding.CASH_DEPLETION,
                epilogueLinesAr = listOf("توقفت السيولة بعد تراكم الغرامات والأعطال."),
            )
            val failStore = storage.computeTerminalArchiveUpdate(failedRun, ArchiveStore())
            assertNotNull(failStore)
            assertCleanArabic("ArchiveEntry.failedSummaryAr", failStore!!.entries.first().summaryAr)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
