package com.deathvalleyos.game.sim

import com.deathvalleyos.game.cloud.UserAccountProfile

data class CareerAchievementSpec(
    val id: String,
    val titleAr: String,
    val summaryAr: String,
    val targetValue: Int,
    val progressValue: (UserAccountProfile, RunState, ArchiveStore) -> Int,
) {
    fun currentProgress(profile: UserAccountProfile, run: RunState, archive: ArchiveStore): Int =
        progressValue(profile, run, archive).coerceAtLeast(0)
}

object CareerAchievementsCatalog {

    val all: List<CareerAchievementSpec> = listOf(
        CareerAchievementSpec(
            id = "ach_first_ticket",
            titleAr = "أول بلاغ منجز",
            summaryAr = "أكمل أول تذكرة دعم فني بنجاح في أي حملة.",
            targetValue = 1,
            progressValue = { profile, run, _ ->
                maxOf(profile.totalTicketsSolved.toInt(), run.activeShift?.completedGrades?.size ?: 0)
            },
        ),
        CareerAchievementSpec(
            id = "ach_ten_tickets",
            titleAr = "مهندس ورديات متمرس",
            summaryAr = "أنجز 10 تذاكر دعم فني تراكمياً عبر مسيرتك.",
            targetValue = 10,
            progressValue = { profile, _, _ -> profile.totalTicketsSolved.toInt() },
        ),
        CareerAchievementSpec(
            id = "ach_fifty_tickets",
            titleAr = "سيد غرفة العمليات",
            summaryAr = "أنجز 50 تذكرة دعم فني وأزمة شبكية عبر الحملات.",
            targetValue = 50,
            progressValue = { profile, _, _ -> profile.totalTicketsSolved.toInt() },
        ),
        CareerAchievementSpec(
            id = "ach_perfect_shift",
            titleAr = "الوردية المثالية",
            summaryAr = "أغلق تذكرة بتقييم 95 نقطة أو أكثر دون أخطاء محظورة.",
            targetValue = 95,
            progressValue = { _, run, archive ->
                val liveMax = run.activeShift?.completedGrades?.maxOfOrNull { it.totalScore } ?: 0
                val archMax = archive.entries.maxOfOrNull { it.averageGrade } ?: 0
                maxOf(liveMax, archMax)
            },
        ),
        CareerAchievementSpec(
            id = "ach_subnet_guardian",
            titleAr = "حارس الشبكات الفرعية",
            summaryAr = "استخدم العزل الشبكي لحماية غرفة من انتشار التهديدات.",
            targetValue = 1,
            progressValue = { profile, run, _ ->
                if ("ach_subnet_guardian" in profile.unlockedAchievementIds ||
                    (run.activeShift?.isolatedRoomIds?.isNotEmpty() == true)
                ) 1 else 0
            },
        ),
        CareerAchievementSpec(
            id = "ach_first_contract",
            titleAr = "أول اتفاقية مستوى خدمة",
            summaryAr = "وقّع عقد عميل شهري فعّال وحافظ على إيراده.",
            targetValue = 1,
            progressValue = { profile, run, _ ->
                if ("ach_first_contract" in profile.unlockedAchievementIds || run.activeContracts.isNotEmpty()) 1 else 0
            },
        ),
        CareerAchievementSpec(
            id = "ach_chapter_two",
            titleAr = "تجاوز مرآب البدايات",
            summaryAr = "ارتقِ بالشركة من المرحلة الأولى إلى المكتب الأول أو أعلى.",
            targetValue = 1,
            progressValue = { profile, run, _ ->
                if ("ach_chapter_two" in profile.unlockedAchievementIds || run.chapter.ordinal >= Chapter.VALLEY.ordinal) 1 else 0
            },
        ),
        CareerAchievementSpec(
            id = "ach_full_campaign",
            titleAr = "خاتمة الستين شهراً",
            summaryAr = "أتمّ حملة كاملة حتى الشهر 60 بنجاح.",
            targetValue = 1,
            progressValue = { profile, _, archive ->
                val wins = archive.entries.count { it.wonCampaign }
                maxOf(profile.totalCampaignsCompleted.toInt(), wins)
            },
        ),
        CareerAchievementSpec(
            id = "ach_endless_wave_5",
            titleAr = "صامد الموجة الخامسة",
            summaryAr = "بلوغ الموجة 5 في طور الصمود اللانهائي.",
            targetValue = 5,
            progressValue = { profile, run, _ ->
                maxOf(profile.bestEndlessWave.toInt(), run.bestEndlessWave, run.endlessWave)
            },
        ),
        CareerAchievementSpec(
            id = "ach_endless_wave_15",
            titleAr = "أسطورة العمليات اللانهائية",
            summaryAr = "بلوغ الموجة 15 في طور الصمود اللانهائي.",
            targetValue = 15,
            progressValue = { profile, run, _ ->
                maxOf(profile.bestEndlessWave.toInt(), run.bestEndlessWave, run.endlessWave)
            },
        ),
        CareerAchievementSpec(
            id = "ach_team_mentor",
            titleAr = "راعي الكفاءات",
            summaryAr = "اوصل أي مختص في فريقك إلى مستوى التدريب الثالث على الأقل.",
            targetValue = 3,
            progressValue = { profile, run, _ ->
                val maxLevel = run.people.filter { it.isEmployee }.maxOfOrNull { it.trainingLevel } ?: 1
                if ("ach_team_mentor" in profile.unlockedAchievementIds) maxOf(3, maxLevel) else maxLevel
            },
        ),
        CareerAchievementSpec(
            id = "ach_high_score",
            titleAr = "إمبراطورية وادي الموت",
            summaryAr = "سجّل 4000 نقطة إرث أو أكثر في أي حملة.",
            targetValue = 4000,
            progressValue = { profile, run, archive ->
                val currentLegacy = HallOfFameData.computeRunLegacyScore(run)
                val archiveBest = archive.entries.maxOfOrNull { it.legacyScore } ?: 0
                maxOf(profile.bestCampaignScore.toInt(), currentLegacy, archiveBest)
            },
        ),
    )

    fun evaluateCareerUpdate(
        currentProfile: UserAccountProfile,
        prevRun: RunState?,
        nextRun: RunState,
        archive: ArchiveStore,
    ): UserAccountProfile {
        val prevSolved = prevRun?.activeShift?.completedGrades?.size ?: 0
        val nextSolved = nextRun.activeShift?.completedGrades?.size ?: 0
        val newlySolved = (nextSolved - prevSolved).coerceAtLeast(0)
        val totalTickets = (currentProfile.totalTicketsSolved + newlySolved.toLong()).coerceAtMost(1_000_000L)

        val liveLegacy = HallOfFameData.computeRunLegacyScore(nextRun).toLong()
        val archiveBestScore = (archive.entries.maxOfOrNull { it.legacyScore } ?: 0).toLong()
        val bestScore = maxOf(currentProfile.bestCampaignScore, liveLegacy, archiveBestScore).coerceAtMost(10_000_000L)

        val archiveBestWave = (archive.entries.maxOfOrNull { it.endlessWaveReached } ?: 0).toLong()
        val bestWave = maxOf(
            currentProfile.bestEndlessWave,
            nextRun.bestEndlessWave.toLong(),
            nextRun.endlessWave.toLong(),
            archiveBestWave,
        ).coerceAtMost(10_000L)

        val wonCount = archive.entries.count { it.wonCampaign }.toLong()
        val liveWinBonus = if (
            nextRun.beat == LoopBeat.CHAPTER_COMPLETE &&
            nextRun.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS &&
            prevRun?.beat != LoopBeat.CHAPTER_COMPLETE
        ) 1L else 0L
        val totalWins = maxOf(currentProfile.totalCampaignsCompleted + liveWinBonus, wonCount).coerceAtMost(10_000L)

        val interimProfile = currentProfile.copy(
            totalTicketsSolved = totalTickets,
            totalCampaignsCompleted = totalWins,
            bestCampaignScore = bestScore,
            bestEndlessWave = bestWave,
        )

        val newlyUnlocked = all.filter { spec ->
            spec.id in currentProfile.unlockedAchievementIds ||
                spec.currentProgress(interimProfile, nextRun, archive) >= spec.targetValue
        }.map { it.id }.distinct().take(32)

        return interimProfile.copy(unlockedAchievementIds = newlyUnlocked)
    }
}
