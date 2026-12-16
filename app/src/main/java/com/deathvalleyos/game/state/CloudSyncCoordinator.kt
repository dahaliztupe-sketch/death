package com.deathvalleyos.game.state

import android.util.Log
import com.deathvalleyos.game.cloud.CloudSaveSlotSummary
import com.deathvalleyos.game.cloud.CloudSyncGateway
import com.deathvalleyos.game.cloud.FounderEmblem
import com.deathvalleyos.game.cloud.FounderSpecialization
import com.deathvalleyos.game.cloud.LocalSlotMeta
import com.deathvalleyos.game.cloud.MergeChoice
import com.deathvalleyos.game.cloud.MergePreviewBundle
import com.deathvalleyos.game.cloud.SaveSlotIds
import com.deathvalleyos.game.cloud.UserAccountProfile
import com.deathvalleyos.game.sim.CampaignDifficulty
import com.deathvalleyos.game.sim.CampaignMode
import com.deathvalleyos.game.sim.CareerAchievementsCatalog
import com.deathvalleyos.game.sim.ProceduralTicketGenerator
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.SimEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordinates cloud profile onboarding, local-cloud merge, 3-slot sync,
 * cumulative career achievements, and global leaderboard listeners.
 */
class CloudSyncCoordinator(
    private val uid: String,
    private val scope: CoroutineScope,
    private val storage: GameStorageManager,
    private val cloud: CloudSyncGateway,
    private val uiState: MutableStateFlow<GameUiState>,
) {
    private var profileJob: Job? = null
    private var slotsJob: Job? = null
    private var leaderboardJob: Job? = null
    private var cloudSlotSummaries: List<CloudSaveSlotSummary> = emptyList()
    private var lastEvaluatedRun: RunState? = null
    private var mergeCheckedForUid: Boolean = false

    fun startIfAuthenticated() {
        if (uid.isBlank()) return
        lastEvaluatedRun = uiState.value.runState
        observeProfile()
        observeSlots()
    }

    private fun observeProfile() {
        profileJob?.cancel()
        uiState.update { it.copy(isProfileLoading = true, profileErrorAr = null) }
        profileJob = scope.launch {
            cloud.observeUserProfile(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.w("CloudSync", "Profile stream error", root)
                    uiState.update {
                        it.copy(
                            isProfileLoading = false,
                            profileErrorAr = root.localizedMessage ?: "تعذّر مزامنة ملف الحساب.",
                        )
                    }
                }
                .collect { profile ->
                    uiState.update { current ->
                        val updatedRun = if (profile != null && current.runState.founderCustomization.displayNameAr != profile.displayNameAr) {
                            current.runState.copy(
                                founderCustomization = current.runState.founderCustomization.copy(
                                    displayNameAr = profile.displayNameAr,
                                ),
                            )
                        } else {
                            current.runState
                        }
                        current.copy(
                            userProfile = profile,
                            isProfileLoading = false,
                            profileErrorAr = null,
                            runState = updatedRun,
                            activeSlotId = profile?.activeSlotId ?: current.activeSlotId,
                        )
                    }
                    if (profile != null && !mergeCheckedForUid) {
                        mergeCheckedForUid = true
                        checkAndPrepareMergeIfNeeded(profile)
                    }
                }
        }
    }

    private fun observeSlots() {
        slotsJob?.cancel()
        slotsJob = scope.launch {
            cloud.observeSaveSlots(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                }
                .collect { summaries ->
                    cloudSlotSummaries = summaries
                    refreshSlotMetas()
                }
        }
    }

    fun observeLeaderboard(orderByWave: Boolean) {
        if (uid.isBlank()) return
        leaderboardJob?.cancel()
        uiState.update {
            it.copy(
                isLeaderboardLoading = true,
                leaderboardErrorAr = null,
                leaderboardOrderByWave = orderByWave,
            )
        }
        leaderboardJob = scope.launch {
            cloud.observeLeaderboard(orderByWave)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.w("CloudSync", "Leaderboard stream error", root)
                    uiState.update {
                        it.copy(
                            isLeaderboardLoading = false,
                            leaderboardErrorAr = root.localizedMessage ?: "تعذّر تحميل لوحة الصدارة حالياً.",
                        )
                    }
                }
                .collect { entries ->
                    uiState.update {
                        it.copy(
                            leaderboardEntries = entries,
                            isLeaderboardLoading = false,
                            leaderboardErrorAr = null,
                        )
                    }
                }
        }
    }

    fun refreshSlotMetas() {
        val localMetas = storage.listLocalSlotMetasSync()
        val cloudBySlot = cloudSlotSummaries.associateBy { SaveSlotIds.slotIdForNumber(it.slotNumber.toInt()) }
        val mergedMetas = localMetas.map { local ->
            val cloud = cloudBySlot[local.slotId]
            if (cloud != null && !local.hasRun) {
                LocalSlotMeta(
                    slotId = local.slotId,
                    slotNumber = local.slotNumber,
                    hasRun = true,
                    companyNameAr = cloud.companyNameAr,
                    seedCode = cloud.seedCode,
                    campaignMode = CampaignMode.entries.firstOrNull { it.name == cloud.campaignMode } ?: CampaignMode.STORY,
                    difficulty = CampaignDifficulty.entries.firstOrNull { it.name == cloud.difficulty } ?: CampaignDifficulty.STANDARD,
                    month = cloud.month.toInt(),
                    endlessWave = cloud.endlessWave.toInt(),
                    cash = cloud.cash.toInt(),
                    pmf = cloud.pmf.toInt(),
                    localUpdatedAtMs = 0L,
                    syncedToCloud = true,
                    cloudUpdatedAtMs = cloud.clientUpdatedAtMs,
                )
            } else if (cloud != null) {
                local.copy(
                    companyNameAr = uiState.value.userProfile?.companyNameAr ?: local.companyNameAr,
                    syncedToCloud = cloud.clientUpdatedAtMs >= local.localUpdatedAtMs,
                    cloudUpdatedAtMs = cloud.clientUpdatedAtMs,
                )
            } else {
                local.copy(companyNameAr = uiState.value.userProfile?.companyNameAr ?: local.companyNameAr)
            }
        }
        uiState.update { it.copy(saveSlots = mergedMetas) }
    }

    private suspend fun checkAndPrepareMergeIfNeeded(profile: UserAccountProfile) {
        val linkedUid = storage.readLinkedUid()
        if (linkedUid == uid) return

        val localSlot1 = storage.readSlotRun(SaveSlotIds.SLOT_1)
        val localRun = localSlot1?.second ?: uiState.value.runState
        val localTs = localSlot1?.first ?: System.currentTimeMillis()
        val localArchive = uiState.value.archive
        val hasLocalProgress = storage.hasMeaningfulLocalProgress(localRun, localArchive)

        val cloudSlot1 = cloud.fetchSaveSlotRun(uid, SaveSlotIds.SLOT_1).getOrNull()
        val cloudArchive = cloud.fetchArchiveEntries(uid).getOrDefault(emptyList())

        if (hasLocalProgress && cloudSlot1 != null) {
            uiState.update {
                it.copy(
                    mergePromptBundle = MergePreviewBundle(
                        localRun = localRun,
                        localUpdatedAtMs = localTs,
                        localArchive = localArchive,
                        cloudRun = cloudSlot1.second,
                        cloudUpdatedAtMs = cloudSlot1.first,
                        cloudArchiveEntriesCount = cloudArchive.size,
                        cloudProfileExists = true,
                    )
                )
            }
            return
        }

        if (cloudSlot1 != null && !hasLocalProgress) {
            // Pull cloud save into local slot_1 and merge archive seamlessly
            val restored = cloudSlot1.second
            restored.activeShift?.generatedTickets?.let { ProceduralTicketGenerator.registerAll(it) }
            storage.persistRun(restored, SaveSlotIds.SLOT_1)
            val mergedArchive = storage.mergeArchives(localArchive, cloudArchive)
            storage.persistArchive(mergedArchive)
            storage.markLinkedUidSync(uid)
            uiState.update {
                it.copy(
                    runState = restored,
                    archive = mergedArchive,
                    activeSlotId = profile.activeSlotId,
                    tabStates = defaultTabStates(
                        firstRun = false,
                        hasDecisions = restored.decisionLog.isNotEmpty(),
                        hasArchive = mergedArchive.entries.isNotEmpty(),
                    ),
                )
            }
            refreshSlotMetas()
            return
        }

        // Only local progress or brand new run: mark linked and sync slot_1 up
        storage.markLinkedUidSync(uid)
        if (hasLocalProgress) {
            val mergedArchive = storage.mergeArchives(localArchive, cloudArchive)
            storage.persistArchive(mergedArchive)
            mergedArchive.entries.forEach { entry -> cloud.upsertArchiveEntry(uid, entry) }
            cloud.upsertSaveSlot(uid, 1, localRun, localTs)
            val updatedCareer = CareerAchievementsCatalog.evaluateCareerUpdate(profile, null, localRun, mergedArchive)
            cloud.updateUserProfileAndLeaderboard(uid, updatedCareer)
        }
        refreshSlotMetas()
    }

    fun submitOnboardingProfile(
        displayNameAr: String,
        companyNameAr: String,
        emblem: FounderEmblem,
        specialization: FounderSpecialization,
    ) {
        if (uid.isBlank()) return
        val cleanDisplay = displayNameAr.trim()
        val cleanCompany = companyNameAr.trim()
        if (cleanDisplay.length < 2 || cleanCompany.length < 2) {
            uiState.update { it.copy(profileErrorAr = "تأكد من كتابة اسم مؤسس وشركة بطول لا يقل عن حرفين.") }
            return
        }
        uiState.update { it.copy(isProfileLoading = true, profileErrorAr = null) }
        scope.launch {
            val currentRun = uiState.value.runState
            val starterProfile = UserAccountProfile(
                userId = uid,
                displayNameAr = cleanDisplay.take(40),
                companyNameAr = cleanCompany.take(50),
                emblemId = emblem.id,
                specializationId = specialization.id,
                activeSlotId = uiState.value.activeSlotId,
                tutorialCompleted = false,
            )
            val evaluated = CareerAchievementsCatalog.evaluateCareerUpdate(
                currentProfile = starterProfile,
                prevRun = null,
                nextRun = currentRun,
                archive = uiState.value.archive,
            )
            val res = cloud.createUserProfile(evaluated)
            res.fold(
                onSuccess = {
                    val updatedRun = currentRun.copy(
                        founderCustomization = currentRun.founderCustomization.copy(
                            displayNameAr = evaluated.displayNameAr,
                        ),
                    )
                    storage.persistRun(updatedRun, uiState.value.activeSlotId)
                    uiState.update {
                        it.copy(
                            userProfile = evaluated,
                            runState = updatedRun,
                            isProfileLoading = false,
                            profileErrorAr = null,
                        )
                    }
                    mergeCheckedForUid = true
                    checkAndPrepareMergeIfNeeded(evaluated)
                },
                onFailure = { err ->
                    uiState.update {
                        it.copy(
                            isProfileLoading = false,
                            profileErrorAr = err.localizedMessage ?: "تعذّر حفظ ملف المؤسس سحابياً.",
                        )
                    }
                },
            )
        }
    }

    fun resolveMerge(choice: MergeChoice) {
        val bundle = uiState.value.mergePromptBundle ?: return
        val profile = uiState.value.userProfile ?: return
        scope.launch {
            uiState.update { it.copy(isCloudSyncing = true, profileErrorAr = null) }
            val cloudArchive = cloud.fetchArchiveEntries(uid).getOrDefault(emptyList())
            val mergedArchive = storage.mergeArchives(bundle.localArchive, cloudArchive)
            storage.persistArchive(mergedArchive)

            val chosenRun = when (choice) {
                MergeChoice.PICK_LOCAL -> bundle.localRun
                MergeChoice.PICK_CLOUD -> bundle.cloudRun ?: bundle.localRun
                MergeChoice.PICK_NEWEST -> if (bundle.recommendLocal) bundle.localRun else (bundle.cloudRun ?: bundle.localRun)
            }
            val finalRun = chosenRun.copy(
                founderCustomization = chosenRun.founderCustomization.copy(
                    displayNameAr = profile.displayNameAr,
                )
            )
            finalRun.activeShift?.generatedTickets?.let { ProceduralTicketGenerator.registerAll(it) }
            storage.persistRun(finalRun, SaveSlotIds.SLOT_1)
            storage.markLinkedUidSync(uid)

            val nowMs = System.currentTimeMillis()
            cloud.upsertSaveSlot(uid, 1, finalRun, nowMs)
            mergedArchive.entries.forEach { cloud.upsertArchiveEntry(uid, it) }
            val nextProfile = CareerAchievementsCatalog.evaluateCareerUpdate(profile, null, finalRun, mergedArchive)
            cloud.updateUserProfileAndLeaderboard(uid, nextProfile)

            uiState.update {
                it.copy(
                    runState = finalRun,
                    archive = mergedArchive,
                    userProfile = nextProfile,
                    activeSlotId = SaveSlotIds.SLOT_1,
                    mergePromptBundle = null,
                    isCloudSyncing = false,
                    tabStates = defaultTabStates(
                        firstRun = false,
                        hasDecisions = finalRun.decisionLog.isNotEmpty(),
                        hasArchive = mergedArchive.entries.isNotEmpty(),
                    ),
                    cloudSyncNoticeAr = "تم دمج الأرشيف ومزامنة الخانة بنجاح.",
                )
            }
            refreshSlotMetas()
        }
    }

    fun onRunPersisted(state: RunState, updatedArchive: com.deathvalleyos.game.sim.ArchiveStore?) {
        if (uid.isBlank()) return
        val profile = uiState.value.userProfile ?: return
        val slotId = uiState.value.activeSlotId
        val slotNumber = SaveSlotIds.slotNumber(slotId)
        val prev = lastEvaluatedRun
        lastEvaluatedRun = state
        val archive = updatedArchive ?: uiState.value.archive

        val nextProfile = CareerAchievementsCatalog.evaluateCareerUpdate(
            currentProfile = profile.copy(activeSlotId = slotId),
            prevRun = prev,
            nextRun = state,
            archive = archive,
        )
        uiState.update { it.copy(userProfile = nextProfile) }
        refreshSlotMetas()

        scope.launch {
            val nowMs = System.currentTimeMillis()
            cloud.upsertSaveSlot(uid, slotNumber, state, nowMs)
            if (updatedArchive != null) {
                updatedArchive.entries.firstOrNull()?.let { cloud.upsertArchiveEntry(uid, it) }
            }
            if (nextProfile != profile) {
                cloud.updateUserProfileAndLeaderboard(uid, nextProfile)
            }
        }
    }

    fun syncSlotNow(slotId: String) {
        if (uid.isBlank()) return
        scope.launch {
            uiState.update { it.copy(isCloudSyncing = true, cloudSyncNoticeAr = null) }
            val runToUpload = if (slotId == uiState.value.activeSlotId) {
                uiState.value.runState
            } else {
                storage.readSlotRun(slotId)?.second
            }
            if (runToUpload != null) {
                val res = cloud.upsertSaveSlot(uid, SaveSlotIds.slotNumber(slotId), runToUpload, System.currentTimeMillis())
                uiState.update {
                    it.copy(
                        isCloudSyncing = false,
                        cloudSyncNoticeAr = if (res.isSuccess) "تمت المزامنة السحابية للخانة بنجاح." else "تعذّرت المزامنة السحابية حالياً.",
                    )
                }
            } else {
                uiState.update { it.copy(isCloudSyncing = false) }
            }
            refreshSlotMetas()
        }
    }

    fun switchToSlot(slotId: String, onLoaded: (RunState) -> Unit) {
        // Loading a slot runs off the main thread, so the player can navigate while it is in
        // flight. Landing on COMMAND is only correct if they are still on the screen they tapped
        // Load from; otherwise the load would yank them out of wherever they went.
        val destinationAtRequest = uiState.value.activeDestination
        scope.launch {
            uiState.update { it.copy(isCloudSyncing = true, cloudSyncNoticeAr = null) }
            val local = storage.readSlotRun(slotId)
            val cloudRun = if (uid.isNotBlank()) cloud.fetchSaveSlotRun(uid, slotId).getOrNull() else null
            val chosen = when {
                local != null && cloudRun != null -> if (cloudRun.first > local.first) cloudRun.second else local.second
                cloudRun != null -> cloudRun.second
                local != null -> local.second
                else -> {
                    val profile = uiState.value.userProfile
                    SimEngine.createNewRun().let { fresh ->
                        if (profile != null) {
                            fresh.copy(
                                founderCustomization = fresh.founderCustomization.copy(
                                    displayNameAr = profile.displayNameAr,
                                )
                            )
                        } else fresh
                    }
                }
            }
            chosen.activeShift?.generatedTickets?.let { ProceduralTicketGenerator.registerAll(it) }
            storage.persistRun(chosen, slotId)
            uiState.value.userProfile?.let { profile ->
                val updated = profile.copy(activeSlotId = slotId)
                uiState.update { it.copy(userProfile = updated) }
                if (uid.isNotBlank()) cloud.updateUserProfileAndLeaderboard(uid, updated)
            }
            lastEvaluatedRun = chosen
            uiState.update { current ->
                val stillOnRequestingScreen = current.activeDestination == destinationAtRequest
                current.copy(
                    activeSlotId = slotId,
                    isCloudSyncing = false,
                    activeDestination = if (stillOnRequestingScreen) AppDestination.COMMAND else current.activeDestination,
                    commandSurfaceMode = if (stillOnRequestingScreen) CommandSurfaceMode.ACTIVE_BEAT else current.commandSurfaceMode,
                )
            }
            onLoaded(chosen)
            refreshSlotMetas()
        }
    }

    fun deleteSlot(slotId: String) {
        scope.launch {
            storage.deleteSlotRun(slotId)
            if (uid.isNotBlank()) {
                cloud.deleteSaveSlot(uid, slotId)
            }
            if (slotId == uiState.value.activeSlotId) {
                val fresh = SimEngine.createNewRun()
                storage.persistRun(fresh, slotId)
                lastEvaluatedRun = fresh
                uiState.update {
                    it.copy(
                        runState = fresh,
                        tabStates = defaultTabStates(
                            firstRun = false,
                            hasDecisions = false,
                            hasArchive = it.archive.entries.isNotEmpty(),
                        ),
                    )
                }
            }
            refreshSlotMetas()
            uiState.update { it.copy(cloudSyncNoticeAr = "تم تفريغ خانة الحفظ.") }
        }
    }

    fun markTutorialCompleted(completed: Boolean) {
        val profile = uiState.value.userProfile ?: return
        if (profile.tutorialCompleted == completed) return
        val updated = profile.copy(tutorialCompleted = completed)
        uiState.update {
            it.copy(
                userProfile = updated,
                tutorialDismissedInSession = completed,
            )
        }
        if (uid.isNotBlank()) {
            scope.launch {
                cloud.updateUserProfileAndLeaderboard(uid, updated)
            }
        }
    }

    fun updateProfileMetadata(
        displayNameAr: String,
        companyNameAr: String,
        emblem: FounderEmblem,
        specialization: FounderSpecialization,
    ) {
        val profile = uiState.value.userProfile ?: return
        val cleanName = displayNameAr.trim()
        val cleanCompany = companyNameAr.trim()
        if (cleanName.length < 2 || cleanCompany.length < 2) return
        val updated = profile.copy(
            displayNameAr = cleanName.take(40),
            companyNameAr = cleanCompany.take(50),
            emblemId = emblem.id,
            specializationId = specialization.id,
        )
        val nextRun = uiState.value.runState.copy(
            founderCustomization = uiState.value.runState.founderCustomization.copy(
                displayNameAr = updated.displayNameAr,
            )
        )
        uiState.update {
            it.copy(
                userProfile = updated,
                runState = nextRun,
                cloudSyncNoticeAr = "تم تحديث بيانات ملف المؤسس.",
            )
        }
        scope.launch {
            storage.persistRun(nextRun, uiState.value.activeSlotId)
            if (uid.isNotBlank()) {
                cloud.updateUserProfileAndLeaderboard(uid, updated)
            }
        }
    }

    fun dispose() {
        profileJob?.cancel()
        slotsJob?.cancel()
        leaderboardJob?.cancel()
    }
}
