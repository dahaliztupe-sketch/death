package com.deathvalleyos.game

import android.content.Context
import com.deathvalleyos.game.cloud.AuthGateRegistry
import com.deathvalleyos.game.cloud.AuthRepository
import com.deathvalleyos.game.cloud.AuthSession
import com.deathvalleyos.game.cloud.CloudSaveSlotSummary
import com.deathvalleyos.game.cloud.CloudSyncGateway
import com.deathvalleyos.game.cloud.FounderEmblem
import com.deathvalleyos.game.cloud.FounderSpecialization
import com.deathvalleyos.game.cloud.GlobalLeaderboardEntry
import com.deathvalleyos.game.cloud.SaveSlotIds
import com.deathvalleyos.game.cloud.UserAccountProfile
import com.deathvalleyos.game.sim.ArchiveEntry
import com.deathvalleyos.game.sim.RunState
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeAuthRepository(
    initialSession: AuthSession? = null,
) : AuthRepository {
    private val sessionState = MutableStateFlow(initialSession)
    var nextSignInSession: AuthSession = AuthSession(
        uid = "google_uid_founder_01",
        googleDisplayName = "طارق القيادي",
        googleEmail = "founder@deathvalleyos.test",
    )

    override fun currentSession(): AuthSession? = sessionState.value
    override fun sessionFlow(): Flow<AuthSession?> = sessionState

    fun simulateSignIn(session: AuthSession = nextSignInSession) {
        sessionState.value = session
    }

    override suspend fun signInWithGoogleToken(idToken: String): Result<AuthSession> {
        sessionState.value = nextSignInSession
        return Result.success(nextSignInSession)
    }

    override suspend fun signOut(context: Context) {
        sessionState.value = null
    }
}

class InMemoryCloudSyncGateway : CloudSyncGateway {
    private val profiles = ConcurrentHashMap<String, MutableStateFlow<UserAccountProfile?>>()
    private val slotFlows = ConcurrentHashMap<String, MutableStateFlow<List<CloudSaveSlotSummary>>>()
    private val slotRuns = ConcurrentHashMap<String, Pair<Long, RunState>>()
    private val archives = ConcurrentHashMap<String, ConcurrentHashMap<String, ArchiveEntry>>()
    private val leaderboardFlow = MutableStateFlow<List<GlobalLeaderboardEntry>>(emptyList())

    private fun profileFlow(uid: String): MutableStateFlow<UserAccountProfile?> =
        profiles.computeIfAbsent(uid) { MutableStateFlow(null) }

    private fun slotsFlow(uid: String): MutableStateFlow<List<CloudSaveSlotSummary>> =
        slotFlows.computeIfAbsent(uid) { MutableStateFlow(emptyList()) }

    fun seedProfile(profile: UserAccountProfile) {
        profileFlow(profile.userId).value = profile
        upsertLeaderboardFromProfile(profile)
    }

    fun seedSlotRun(uid: String, slotNumber: Int, state: RunState, updatedAtMs: Long) {
        val slotId = SaveSlotIds.slotIdForNumber(slotNumber)
        slotRuns["$uid::$slotId"] = updatedAtMs to state
        refreshSlotSummaryList(uid)
    }

    fun seedArchiveEntry(uid: String, entry: ArchiveEntry) {
        archives.computeIfAbsent(uid) { ConcurrentHashMap() }[entry.id] = entry
    }

    fun seedLeaderboardEntry(entry: GlobalLeaderboardEntry) {
        val next = leaderboardFlow.value.filterNot { it.userId == entry.userId } + entry
        leaderboardFlow.value = next
    }

    private fun refreshSlotSummaryList(uid: String) {
        val list = SaveSlotIds.ALL.mapNotNull { slotId ->
            val pair = slotRuns["$uid::$slotId"] ?: return@mapNotNull null
            val ts = pair.first
            val st = pair.second
            CloudSaveSlotSummary(
                id = slotId,
                userId = uid,
                slotNumber = SaveSlotIds.slotNumber(slotId).toLong(),
                companyNameAr = profileFlow(uid).value?.companyNameAr ?: st.founderCustomization.displayNameAr,
                seedCode = st.seedCode,
                campaignMode = st.campaignMode.name,
                difficulty = st.difficulty.name,
                month = st.month.toLong(),
                endlessWave = st.endlessWave.toLong(),
                cash = st.cash.toLong(),
                pmf = st.productMarketFit.toLong(),
                clientUpdatedAtMs = ts,
            )
        }
        slotsFlow(uid).value = list
    }

    private fun upsertLeaderboardFromProfile(profile: UserAccountProfile) {
        val entry = GlobalLeaderboardEntry(
            id = profile.userId,
            userId = profile.userId,
            visibility = "PUBLIC",
            displayNameAr = profile.displayNameAr,
            companyNameAr = profile.companyNameAr,
            emblemId = profile.emblemId,
            specializationId = profile.specializationId,
            bestCampaignScore = profile.bestCampaignScore,
            bestEndlessWave = profile.bestEndlessWave,
            achievementCount = profile.unlockedAchievementIds.size.toLong(),
        )
        leaderboardFlow.value = leaderboardFlow.value.filterNot { it.userId == profile.userId } + entry
    }

    override fun observeUserProfile(uid: String): Flow<UserAccountProfile?> = profileFlow(uid)

    override suspend fun fetchUserProfile(uid: String): Result<UserAccountProfile?> =
        Result.success(profileFlow(uid).value)

    override suspend fun createUserProfile(profile: UserAccountProfile): Result<Unit> {
        profileFlow(profile.userId).value = profile
        upsertLeaderboardFromProfile(profile)
        return Result.success(Unit)
    }

    override suspend fun updateUserProfileAndLeaderboard(uid: String, profile: UserAccountProfile): Result<Unit> {
        profileFlow(uid).value = profile
        upsertLeaderboardFromProfile(profile)
        return Result.success(Unit)
    }

    override fun observeSaveSlots(uid: String): Flow<List<CloudSaveSlotSummary>> = slotsFlow(uid)

    override suspend fun fetchSaveSlotRun(uid: String, slotId: String): Result<Pair<Long, RunState>?> =
        Result.success(slotRuns["$uid::$slotId"])

    override suspend fun upsertSaveSlot(
        uid: String,
        slotNumber: Int,
        state: RunState,
        clientUpdatedAtMs: Long,
    ): Result<Unit> {
        val slotId = SaveSlotIds.slotIdForNumber(slotNumber)
        slotRuns["$uid::$slotId"] = clientUpdatedAtMs to state
        refreshSlotSummaryList(uid)
        return Result.success(Unit)
    }

    override suspend fun deleteSaveSlot(uid: String, slotId: String): Result<Unit> {
        slotRuns.remove("$uid::$slotId")
        refreshSlotSummaryList(uid)
        return Result.success(Unit)
    }

    override suspend fun fetchArchiveEntries(uid: String): Result<List<ArchiveEntry>> =
        Result.success(archives[uid]?.values?.toList().orEmpty())

    override suspend fun upsertArchiveEntry(uid: String, entry: ArchiveEntry): Result<Unit> {
        archives.computeIfAbsent(uid) { ConcurrentHashMap() }[entry.id] = entry
        return Result.success(Unit)
    }

    override fun observeLeaderboard(orderByWave: Boolean): Flow<List<GlobalLeaderboardEntry>> =
        leaderboardFlow.map { all ->
            all.filter { it.visibility == "PUBLIC" }
                .let { list ->
                    if (orderByWave) {
                        list.sortedByDescending { it.bestEndlessWave }
                    } else {
                        list.sortedByDescending { it.bestCampaignScore }
                    }
                }
                .take(25)
        }
}

object TestCloudHarness {
    const val DEFAULT_TEST_UID = "test_founder_uid"

    fun installSignedInTestSession(
        uid: String = DEFAULT_TEST_UID,
        tutorialCompleted: Boolean = true,
    ): Pair<FakeAuthRepository, InMemoryCloudSyncGateway> {
        val session = AuthSession(
            uid = uid,
            googleDisplayName = "القائد التنفيذي",
            googleEmail = "founder@deathvalleyos.test",
        )
        val authRepo = FakeAuthRepository(initialSession = session)
        val gateway = InMemoryCloudSyncGateway().apply {
            seedProfile(
                UserAccountProfile(
                    userId = uid,
                    displayNameAr = "القائد التنفيذي",
                    companyNameAr = "وادي التقنية",
                    emblemId = FounderEmblem.SHIELD.id,
                    specializationId = FounderSpecialization.STABILITY_ARCHITECT.id,
                    activeSlotId = SaveSlotIds.SLOT_1,
                    tutorialCompleted = tutorialCompleted,
                )
            )
        }
        AuthGateRegistry.setTestProviders(
            authProvider = { authRepo },
            cloudProvider = { gateway },
        )
        return authRepo to gateway
    }

    fun installSignedOutTestSession(): Pair<FakeAuthRepository, InMemoryCloudSyncGateway> {
        val authRepo = FakeAuthRepository(initialSession = null)
        val gateway = InMemoryCloudSyncGateway()
        AuthGateRegistry.setTestProviders(
            authProvider = { authRepo },
            cloudProvider = { gateway },
        )
        return authRepo to gateway
    }

    fun reset() {
        AuthGateRegistry.resetToProduction()
    }
}
