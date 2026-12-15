package com.deathvalleyos.game.state

import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BoardAndReportsData
import com.deathvalleyos.game.sim.ContractsAndGearData
import com.deathvalleyos.game.sim.CustomizationData
import com.deathvalleyos.game.sim.EconomicShockOption
import com.deathvalleyos.game.sim.FounderCustomization
import com.deathvalleyos.game.sim.SecurityGearSpec
import com.deathvalleyos.game.sim.LoopBeat
import com.deathvalleyos.game.sim.MissionsData
import com.deathvalleyos.game.sim.NegotiationStance
import com.deathvalleyos.game.sim.OfficeDecorStyle
import com.deathvalleyos.game.sim.OfficeLightingPreset
import com.deathvalleyos.game.sim.OfficeTheme
import com.deathvalleyos.game.sim.OfficeUpgradeSpec
import com.deathvalleyos.game.sim.RivalCounterMoveType
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.Severity
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.sim.StrategicLocationSpec
import com.deathvalleyos.game.sim.StrategicMapData
import com.deathvalleyos.game.sim.StrategicMissionSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class GameStrategicActions(
    private val audio: GameAudioAndHaptics,
    private val uiState: MutableStateFlow<GameUiState>,
    private val enqueuePersistRun: (RunState) -> Unit,
    private val decisionCueFor: (Severity) -> GameAudioAndHaptics.Cue,
    private val emitCinematicMoment: (
        kind: CinematicEventKind,
        titleAr: String,
        subtitleAr: String,
        impactBadgeAr: String?,
        isCritical: Boolean,
    ) -> Unit,
) {

    fun resolveEconomicShock(option: EconomicShockOption) {
        audio.unlockOnFirstGesture()
        val settingsUsed = uiState.value.settings
        var nextRun: RunState? = null
        uiState.update { current ->
            val next = SimEngine.resolveEconomicShock(current.runState, option)
            nextRun = next
            current.copy(
                runState = next,
            )
        }
        audio.playCue(decisionCueFor(option.severity), settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        nextRun?.let(enqueuePersistRun)
        emitCinematicMoment(
            CinematicEventKind.ECONOMIC_SHOCK_RESOLVED,
            TagAr.CINEMATIC_SHOCK_CLEARED_TITLE,
            option.outcomeLineAr,
            option.effectSummaryAr,
            option.severity == Severity.CRITICAL,
        )
    }

    fun negotiateBoardProposal(stance: NegotiationStance, quarterNumber: Int?) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        var cashBefore = 0
        var settingsUsed = uiState.value.settings
        uiState.update { current ->
            val targetQuarter = quarterNumber
                ?: current.runState.activeBoardMeeting?.quarterNumber
                ?: BoardAndReportsData.quarterForMonth(current.runState.month)
            if (!SimEngine.canNegotiateQuarter(current.runState, targetQuarter)) return@update current
            cashBefore = current.runState.cash
            settingsUsed = current.settings
            val next = SimEngine.negotiateBoardProposal(current.runState, stance, targetQuarter)
            nextRun = next
            current.copy(
                runState = next,
                tabStates = current.tabStates +
                    (AppDestination.BOARDROOM to ScreenState.SUCCESS) +
                    (AppDestination.COMPANY to ScreenState.SUCCESS),
            )
        }
        val resolved = nextRun ?: return
        val cue = when {
            resolved.beat == LoopBeat.ECONOMIC_SHOCK -> GameAudioAndHaptics.Cue.NOTIFICATION_URGENT
            resolved.cash > cashBefore -> GameAudioAndHaptics.Cue.EVENT_EXPANSION
            else -> GameAudioAndHaptics.Cue.DECISION_CALM
        }
        audio.playCue(cue, settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        enqueuePersistRun(resolved)

        val raised = resolved.cash - cashBefore
        if (raised > 0) {
            emitCinematicMoment(
                CinematicEventKind.BOARD_CAPITAL_RAISED,
                TagAr.CINEMATIC_BOARD_RAISE_TITLE,
                "تم تأمين ${TagAr.formatCurrencyAr(raised)} لتعزيز رأس مال الشركة.",
                "+${TagAr.formatCurrencyAr(raised)}",
                false,
            )
        } else {
            emitCinematicMoment(
                CinematicEventKind.MILESTONE_ACHIEVED,
                TagAr.CINEMATIC_MILESTONE_TITLE,
                stance.labelAr,
                TagAr.BOARD_PRESERVE_EQUITY_BADGE,
                false,
            )
        }
    }

    fun updateFounderCustomization(custom: FounderCustomization) {
        mutateRunWithUiTap { SimEngine.updateFounderCustomization(it, custom) }
    }

    fun selectOfficeTheme(theme: OfficeTheme) {
        mutateRunWithUiTap { SimEngine.selectOfficeTheme(it, theme) }
    }

    fun selectOfficeDecorStyle(style: OfficeDecorStyle) {
        mutateRunWithUiTap { SimEngine.selectOfficeDecorStyle(it, style) }
    }

    fun selectOfficeLighting(preset: OfficeLightingPreset) {
        mutateRunWithUiTap { SimEngine.selectOfficeLighting(it, preset) }
    }

    private fun mutateRunWithUiTap(transform: (RunState) -> RunState) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = transform(current.runState)
            nextRun = next
            current.copy(runState = next)
        }
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, settingsUsed)
        nextRun?.let(enqueuePersistRun)
    }

    fun installOfficeUpgrade(upgradeId: String) {
        audio.unlockOnFirstGesture()
        var installedUpgrade: OfficeUpgradeSpec? = null
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            if (!SimEngine.canInstallOfficeUpgrade(current.runState, upgradeId)) return@update current
            installedUpgrade = CustomizationData.findUpgradeById(upgradeId)
            val next = SimEngine.installOfficeUpgrade(current.runState, upgradeId)
            nextRun = next
            current.copy(
                runState = next,
                tabStates = current.tabStates +
                    (AppDestination.HQ_STUDIO to ScreenState.SUCCESS) +
                    (AppDestination.COMPANY to ScreenState.SUCCESS),
            )
        }
        val up = installedUpgrade ?: return
        audio.playCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION, settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        nextRun?.let(enqueuePersistRun)
        emitCinematicMoment(
            CinematicEventKind.MILESTONE_ACHIEVED,
            TagAr.CINEMATIC_MILESTONE_TITLE,
            "تم تجهيز المقر: ${up.titleAr}",
            up.benefitAr,
            false,
        )
    }

    fun executeRivalCounterMove(moveType: RivalCounterMoveType) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            if (!SimEngine.canExecuteRivalCounterMove(current.runState, moveType)) return@update current
            val next = SimEngine.executeRivalCounterMove(current.runState, moveType)
            nextRun = next
            current.copy(runState = next)
        }
        val resolved = nextRun ?: return
        audio.playCue(GameAudioAndHaptics.Cue.EVENT_RIVAL_COUNTER, settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        enqueuePersistRun(resolved)
    }

    fun selectStrategicLocation(locationId: String) {
        audio.unlockOnFirstGesture()
        audio.playCue(GameAudioAndHaptics.Cue.MAP_PIN_SELECT, uiState.value.settings)
        uiState.update { it.copy(selectedStrategicLocationId = locationId) }
    }

    fun expandToStrategicLocation(locationId: String) {
        audio.unlockOnFirstGesture()
        var expandedLoc: StrategicLocationSpec? = null
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            if (!SimEngine.canExpandToLocation(current.runState, locationId)) return@update current
            expandedLoc = StrategicMapData.findById(locationId)
            val next = SimEngine.expandToStrategicLocation(current.runState, locationId)
            nextRun = next
            current.copy(
                runState = next,
                selectedStrategicLocationId = locationId,
                tabStates = current.tabStates + (AppDestination.COMPANY to ScreenState.SUCCESS),
            )
        }
        val loc = expandedLoc ?: return
        audio.playCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION, settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        nextRun?.let(enqueuePersistRun)
        emitCinematicMoment(
            CinematicEventKind.MILESTONE_ACHIEVED,
            TagAr.CINEMATIC_MILESTONE_TITLE,
            "تم التوسع إلى ${loc.nameAr}",
            "+${TagAr.formatCurrencyAr(loc.monthlyRevenueBonus)} شهرياً",
            false,
        )
    }

    fun claimMission(missionId: String) {
        audio.unlockOnFirstGesture()
        var claimedMission: StrategicMissionSpec? = null
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            if (!SimEngine.canClaimMission(current.runState, missionId)) return@update current
            claimedMission = MissionsData.allMissions.firstOrNull { it.id == missionId }
            val next = SimEngine.claimMissionReward(current.runState, missionId)
            nextRun = next
            current.copy(
                runState = next,
                tabStates = current.tabStates +
                    (AppDestination.MISSIONS to ScreenState.SUCCESS) +
                    (AppDestination.COMPANY to ScreenState.SUCCESS) +
                    (AppDestination.ANALYTICS to ScreenState.SUCCESS),
            )
        }
        val mission = claimedMission ?: return
        audio.playCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION, settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        nextRun?.let(enqueuePersistRun)
        emitCinematicMoment(
            CinematicEventKind.MILESTONE_ACHIEVED,
            TagAr.CINEMATIC_MILESTONE_TITLE,
            "إنجاز المهمة: ${mission.titleAr}",
            mission.reward.summaryAr,
            false,
        )
    }

    fun signContract(contractId: String) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            if (!SimEngine.canSignContract(current.runState, contractId)) return@update current
            val next = SimEngine.signContract(current.runState, contractId)
            nextRun = next
            current.copy(
                runState = next,
                tabStates = current.tabStates +
                    (AppDestination.CONTRACTS_GEAR to ScreenState.SUCCESS) +
                    (AppDestination.COMPANY to ScreenState.SUCCESS),
            )
        }
        val resolved = nextRun ?: return
        audio.playCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION, settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        enqueuePersistRun(resolved)
    }

    fun cancelContract(contractId: String) {
        audio.unlockOnFirstGesture()
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            val next = SimEngine.cancelContract(current.runState, contractId)
            if (next == current.runState) return@update current
            nextRun = next
            current.copy(runState = next)
        }
        val resolved = nextRun ?: return
        audio.playCue(GameAudioAndHaptics.Cue.UI_TAP, settingsUsed)
        enqueuePersistRun(resolved)
    }

    fun buySecurityGear(gearId: String) {
        audio.unlockOnFirstGesture()
        var boughtGear: SecurityGearSpec? = null
        var nextRun: RunState? = null
        val settingsUsed = uiState.value.settings
        uiState.update { current ->
            if (!SimEngine.canBuySecurityGear(current.runState, gearId)) return@update current
            boughtGear = ContractsAndGearData.findGearById(gearId)
            val next = SimEngine.buySecurityGear(current.runState, gearId)
            nextRun = next
            current.copy(
                runState = next,
                tabStates = current.tabStates +
                    (AppDestination.CONTRACTS_GEAR to ScreenState.SUCCESS) +
                    (AppDestination.COMPANY to ScreenState.SUCCESS),
            )
        }
        val gear = boughtGear ?: return
        audio.playCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION, settingsUsed)
        audio.vibrateCommit(settingsUsed.reducedMotion)
        nextRun?.let(enqueuePersistRun)
        emitCinematicMoment(
            CinematicEventKind.MILESTONE_ACHIEVED,
            TagAr.SECURITY_GEAR_SECTION_TITLE,
            "تم تثبيت ${gear.titleAr}",
            TagAr.GEAR_INSTALLED_BADGE,
            false,
        )
    }
}
