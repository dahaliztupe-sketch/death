package com.deathvalleyos.game.sim

import com.deathvalleyos.game.i18n.TagAr

enum class HonorMedalTier(val labelAr: String, val badgeHex: Long) {
    BRONZE("برونزي", 0xFFA56336),
    SILVER("فضّي", 0xFF7B8FA3),
    GOLD("ذهبي", 0xFFC79B3B),
    ROYAL("ملكي خالد", 0xFF1B5E5A),
}

data class HonorMedalSpec(
    val id: String,
    val titleAr: String,
    val descriptionAr: String,
    val criteriaAr: String,
    val tier: HonorMedalTier,
    val bonusPoints: Int,
)

data class HallOfFameRank(
    val titleAr: String,
    val subtitleAr: String,
    val minPoints: Int,
    val crestHex: Long,
)

data class MedalStatusItem(
    val spec: HonorMedalSpec,
    val unlocked: Boolean,
    val unlockedInCurrentRun: Boolean,
)

data class HallOfFameSummary(
    val cumulativePoints: Int,
    val historicalPoints: Int,
    val currentRunProjectedPoints: Int,
    val totalCampaigns: Int,
    val legacyVictoriesCount: Int,
    val highestRunScore: Int,
    val peakCashRecorded: Int,
    val unlockedMedalIds: Set<String>,
    val medals: List<MedalStatusItem>,
    val rank: HallOfFameRank,
    val nextRank: HallOfFameRank?,
    val isCurrentRunArchived: Boolean,
)

object HallOfFameData {

    val ranks: List<HallOfFameRank> = listOf(
        HallOfFameRank(
            titleAr = "مؤسِّس ناشئ",
            subtitleAr = "بداية الطريق من المرآب نحو بناء أثر موثّق.",
            minPoints = 0,
            crestHex = 0xFF7B8FA3,
        ),
        HallOfFameRank(
            titleAr = "قائد تنفيذي متمرّس",
            subtitleAr = "خبرة ميدانية في إدارة السيولة وتجاوز أزمات النمو.",
            minPoints = 1_500,
            crestHex = 0xFFA56336,
        ),
        HallOfFameRank(
            titleAr = "عميد الابتكار الإقليمي",
            subtitleAr = "بصمة واضحة في الأسواق المفتوحة وتطوير صرح الشركة.",
            minPoints = 4_000,
            crestHex = 0xFFC79B3B,
        ),
        HallOfFameRank(
            titleAr = "أسطورة وادي الموت",
            subtitleAr = "أعلى رتبة قيادية لعبور الستين شهراً وحصد الأوسمة الكبرى.",
            minPoints = 8_000,
            crestHex = 0xFF1B5E5A,
        ),
    )

    val allMedals: List<HonorMedalSpec> = listOf(
        HonorMedalSpec(
            id = "medal_first_year",
            titleAr = "صمود العام الأول",
            descriptionAr = "العبور بالمنشأة الناشئة من ضيق المرآب حتى إتمام الشهر الثاني عشر.",
            criteriaAr = "بلوغ الشهر ${TagAr.bidiIsolate("12")} أو الفوز بفصل المرآب",
            tier = HonorMedalTier.BRONZE,
            bonusPoints = 250,
        ),
        HonorMedalSpec(
            id = "medal_valley_survivor",
            titleAr = "عابر الوادي",
            descriptionAr = "الثبات أمام سباق المنافسين وضغوط التوسّع حتى إغلاق الشهر الرابع والعشرين.",
            criteriaAr = "بلوغ الشهر ${TagAr.bidiIsolate("24")} دون توقّف الشركة",
            tier = HonorMedalTier.SILVER,
            bonusPoints = 500,
        ),
        HonorMedalSpec(
            id = "medal_desert_pioneer",
            titleAr = "رائد الصحراء المفتوحة",
            descriptionAr = "بناء بنية تشغيلية قادرة على الصمود في الأسواق الواسعة حتى الشهر الثاني والأربعين.",
            criteriaAr = "بلوغ الشهر ${TagAr.bidiIsolate("42")} فأكثر",
            tier = HonorMedalTier.GOLD,
            bonusPoints = 900,
        ),
        HonorMedalSpec(
            id = "medal_legacy_crown",
            titleAr = "تاج الستين شهراً — الإرث الخالد",
            descriptionAr = "إتمام المسيرة الكاملة عبر الفصول الأربعة والعبور بالشركة إلى مرحلة الإرث.",
            criteriaAr = "الفوز بإتمام الشهر ${TagAr.bidiIsolate("60")} بنجاح",
            tier = HonorMedalTier.ROYAL,
            bonusPoints = 2_500,
        ),
        HonorMedalSpec(
            id = "medal_treasury_fortress",
            titleAr = "حصن السيولة الذهبي",
            descriptionAr = "تأمين احتياطي مالي قوي يحمي المؤسسة من صدمات السوق المفاجئة.",
            criteriaAr = "الوصول بسيولة نقدية قدرها ${TagAr.formatCurrencyAr(150_000)}",
            tier = HonorMedalTier.GOLD,
            bonusPoints = 650,
        ),
        HonorMedalSpec(
            id = "medal_market_champion",
            titleAr = "قائد السوق والابتكار",
            descriptionAr = "تحقيق ملاءمة عالية للمنتج تجعل العملاء يدافعون عن مكانة الشركة.",
            criteriaAr = "رفع ملاءمة السوق إلى ${TagAr.bidiIsolate("70")} نقطة",
            tier = HonorMedalTier.SILVER,
            bonusPoints = 550,
        ),
        HonorMedalSpec(
            id = "medal_zero_debt_artisan",
            titleAr = "انضباط الهندسة النظيفة",
            descriptionAr = "الحفاظ على بنية تقنية نظيفة رغم تسارع الطلبات والميزات.",
            criteriaAr = "إبقاء الدين التقني عند ${TagAr.bidiIsolate("18")} فأقل بعد الشهر ${TagAr.bidiIsolate("6")}",
            tier = HonorMedalTier.SILVER,
            bonusPoints = 450,
        ),
        HonorMedalSpec(
            id = "medal_continental_grid",
            titleAr = "مهندس التوسّع الإقليمي",
            descriptionAr = "ربط شبكة أعمال الشركة عبر مراكز جغرافية استراتيجية متعددة.",
            criteriaAr = "تفعيل ${TagAr.bidiIsolate("4")} مواقع استراتيجية فأكثر",
            tier = HonorMedalTier.GOLD,
            bonusPoints = 700,
        ),
        HonorMedalSpec(
            id = "medal_hq_architect",
            titleAr = "باني الصرح المؤسسي",
            descriptionAr = "تجهيز مقر الشركة بمنظومات الطاقة والمعمل والقيادة المتكاملة.",
            criteriaAr = "تركيب ${TagAr.bidiIsolate("4")} ترقيات للمقر فأكثر",
            tier = HonorMedalTier.GOLD,
            bonusPoints = 750,
        ),
        HonorMedalSpec(
            id = "medal_sovereign_founder",
            titleAr = "سيادة المؤسِّس",
            descriptionAr = "قيادة المسار بثبات عالٍ ومهام استراتيجية مكتملة دون التفريط في الملكية.",
            criteriaAr = "إتمام ${TagAr.bidiIsolate("4")} مهام استراتيجية مع إجمالي نقاط متقدم",
            tier = HonorMedalTier.ROYAL,
            bonusPoints = 1_100,
        ),
    )

    fun findMedalById(id: String): HonorMedalSpec? = allMedals.firstOrNull { it.id == id }

    fun evaluateRunMedals(state: RunState): List<String> {
        val earned = mutableListOf<String>()
        val isLegacyWin = !state.gameOver && (
            (state.beat == LoopBeat.CHAPTER_COMPLETE && state.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS) ||
                state.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS && state.ending == null
            )
        val completedChapter1 = state.month > BalanceConfig.CHAPTER_1_MONTHS ||
            (state.beat == LoopBeat.CHAPTER_COMPLETE && state.month >= BalanceConfig.CHAPTER_1_MONTHS)
        val completedChapter2 = state.month > BalanceConfig.CHAPTER_2_MONTHS ||
            (state.beat == LoopBeat.CHAPTER_COMPLETE && state.month >= BalanceConfig.CHAPTER_2_MONTHS)
        val completedChapter3 = state.month > BalanceConfig.CHAPTER_3_MONTHS ||
            (state.beat == LoopBeat.CHAPTER_COMPLETE && state.month >= BalanceConfig.CHAPTER_3_MONTHS)

        if (completedChapter1) earned += "medal_first_year"
        if (completedChapter2) earned += "medal_valley_survivor"
        if (completedChapter3) earned += "medal_desert_pioneer"
        if (isLegacyWin) earned += "medal_legacy_crown"
        if (state.cash >= 150_000) earned += "medal_treasury_fortress"
        if (state.productMarketFit >= 70) earned += "medal_market_champion"
        if (state.month >= 6 && state.techDebt <= 18) earned += "medal_zero_debt_artisan"
        if (state.expandedLocationIds.distinct().size >= 4) earned += "medal_continental_grid"
        if (state.officeCustomization.installedUpgrades.distinct().size >= 4) earned += "medal_hq_architect"
        if (state.claimedMissionIds.distinct().size >= 4 && state.investorEquityPercent <= 35) {
            earned += "medal_sovereign_founder"
        }
        return earned.distinct()
    }

    fun computeRunLegacyScore(state: RunState): Int {
        val medals = evaluateRunMedals(state)
        val medalBonus = medals.sumOf { id -> findMedalById(id)?.bonusPoints ?: 0 }
        val isLegacyWin = !state.gameOver && state.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS && state.ending == null
        val cashComponent = (state.cash / 350).coerceIn(0, 1_400)
        val raw = (state.month * 55) +
            cashComponent +
            (state.productMarketFit * 22) +
            (state.founder.stability * 14) +
            (state.expandedLocationIds.distinct().size * 180) +
            (state.claimedMissionIds.distinct().size * 150) +
            (state.officeCustomization.installedUpgrades.distinct().size * 220) +
            (state.resolvedShockCount * 110) +
            (state.bestEndlessWave * 160) -
            (state.techDebt * 8) +
            (if (isLegacyWin) 2_500 else 0) +
            medalBonus
        return raw.coerceAtLeast(50)
    }

    fun resolveArchiveEntryScore(entry: ArchiveEntry): Int {
        if (entry.legacyScore > 0) return entry.legacyScore
        val base = (entry.finalMonth * 55) +
            (entry.finalCash / 350).coerceIn(0, 1_400) +
            (entry.finalPmf * 22) +
            (entry.finalFounderStability * 14) +
            (entry.endlessWaveReached * 160) +
            (if (entry.wonCampaign) 2_500 else 0)
        return base.coerceAtLeast(50)
    }

    fun resolveArchiveEntryMedals(entry: ArchiveEntry): List<String> {
        if (entry.medalsEarned.isNotEmpty()) return entry.medalsEarned.distinct()
        val inferred = mutableListOf<String>()
        if (entry.finalMonth >= BalanceConfig.CHAPTER_1_MONTHS) inferred += "medal_first_year"
        if (entry.finalMonth >= BalanceConfig.CHAPTER_2_MONTHS) inferred += "medal_valley_survivor"
        if (entry.finalMonth >= BalanceConfig.CHAPTER_3_MONTHS) inferred += "medal_desert_pioneer"
        if (entry.wonCampaign) inferred += "medal_legacy_crown"
        if (entry.finalCash >= 150_000) inferred += "medal_treasury_fortress"
        if (entry.finalPmf >= 70) inferred += "medal_market_champion"
        return inferred.distinct()
    }

    fun rankForPoints(points: Int): HallOfFameRank =
        ranks.lastOrNull { points >= it.minPoints } ?: ranks.first()

    fun nextRankAfter(points: Int): HallOfFameRank? =
        ranks.firstOrNull { it.minPoints > points }

    fun terminalArchiveIdFor(state: RunState): String =
        "${state.seedCode}_m${state.month}_${state.ending?.name ?: "WIN"}"

    fun buildHallOfFameSummary(
        currentRun: RunState,
        archive: ArchiveStore,
    ): HallOfFameSummary {
        val currentScore = computeRunLegacyScore(currentRun)
        val currentMedals = evaluateRunMedals(currentRun).toSet()
        val terminalId = terminalArchiveIdFor(currentRun)
        val isTerminal = currentRun.gameOver ||
            (currentRun.beat == LoopBeat.CHAPTER_COMPLETE && currentRun.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS)
        val alreadyArchived = isTerminal && archive.entries.any { it.id == terminalId }

        val historicalPoints = archive.entries.sumOf { resolveArchiveEntryScore(it) }
        val cumulativePoints = if (alreadyArchived) historicalPoints else historicalPoints + currentScore

        val historicalMedals = archive.entries.flatMap { resolveArchiveEntryMedals(it) }.toSet()
        val storeMedals = archive.unlockedMedals.toSet()
        val combinedMedals = historicalMedals + storeMedals + currentMedals

        val medalsWithStatus = allMedals.map { spec ->
            MedalStatusItem(
                spec = spec,
                unlocked = spec.id in combinedMedals,
                unlockedInCurrentRun = spec.id in currentMedals,
            )
        }

        val entryScores = archive.entries.map { resolveArchiveEntryScore(it) }
        val highestScore = maxOf(currentScore, entryScores.maxOrNull() ?: 0)
        val peakCash = maxOf(currentRun.cash, archive.entries.maxOfOrNull { it.finalCash } ?: 0)
        val victories = archive.entries.count { it.wonCampaign } +
            if (!alreadyArchived && !currentRun.gameOver && currentRun.month >= BalanceConfig.FULL_CAMPAIGN_MONTHS && currentRun.ending == null) 1 else 0

        return HallOfFameSummary(
            cumulativePoints = cumulativePoints,
            historicalPoints = historicalPoints,
            currentRunProjectedPoints = currentScore,
            totalCampaigns = archive.entries.size,
            legacyVictoriesCount = victories,
            highestRunScore = highestScore,
            peakCashRecorded = peakCash,
            unlockedMedalIds = combinedMedals,
            medals = medalsWithStatus,
            rank = rankForPoints(cumulativePoints),
            nextRank = nextRankAfter(cumulativePoints),
            isCurrentRunArchived = alreadyArchived,
        )
    }
}
