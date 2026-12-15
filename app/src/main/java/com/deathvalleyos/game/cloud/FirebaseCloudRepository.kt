package com.deathvalleyos.game.cloud

import android.content.Context
import com.deathvalleyos.game.R
import com.deathvalleyos.game.sim.ArchiveEntry
import com.deathvalleyos.game.sim.RunState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) : CloudSyncGateway {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val currentUid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUid != null && expectedUid != currentUid) {
            throw IllegalStateException("Signed-in user mismatch; refusing cross-user Firestore operation.")
        }
        return currentUid
    }

    override fun observeUserProfile(uid: String): Flow<UserAccountProfile?> = flow {
        val verifiedUid = requireUserId(uid)
        val docRef = db.collection("users").document(verifiedUid)
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserAccountProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == verifiedUid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun fetchUserProfile(uid: String): Result<UserAccountProfile?> {
        val path = "users/$uid"
        return try {
            val verifiedUid = requireUserId(uid)
            val snap = db.collection("users").document(verifiedUid).get().await()
            val profile = if (snap.exists()) {
                snap.toObject(UserAccountProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    override suspend fun createUserProfile(profile: UserAccountProfile): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId(profile.userId.takeIf { it.isNotBlank() })
            val cleanName = profile.displayNameAr.trim().take(40)
            val cleanCompany = profile.companyNameAr.trim().take(50)
            require(cleanName.length >= 2 && cleanCompany.length >= 2) {
                "Display name and company name must be at least 2 characters"
            }
            val safeSlot = if (profile.activeSlotId in SaveSlotIds.ALL) profile.activeSlotId else SaveSlotIds.SLOT_1
            val safeBadges = profile.unlockedAchievementIds.distinct().take(32)

            val userRef = db.collection("users").document(verifiedUid)
            val existingUser = userRef.get().await()
            if (existingUser.exists()) {
                userRef.update(
                    mapOf(
                        "displayNameAr" to cleanName,
                        "companyNameAr" to cleanCompany,
                        "emblemId" to FounderEmblem.fromId(profile.emblemId).id,
                        "specializationId" to FounderSpecialization.fromId(profile.specializationId).id,
                        "activeSlotId" to safeSlot,
                        "tutorialCompleted" to profile.tutorialCompleted,
                        "totalTicketsSolved" to profile.totalTicketsSolved.coerceIn(0L, 1_000_000L),
                        "totalCampaignsCompleted" to profile.totalCampaignsCompleted.coerceIn(0L, 10_000L),
                        "bestCampaignScore" to profile.bestCampaignScore.coerceIn(0L, 10_000_000L),
                        "bestEndlessWave" to profile.bestEndlessWave.coerceIn(0L, 10_000L),
                        "unlockedAchievementIds" to safeBadges,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                userRef.set(
                    mapOf(
                        "userId" to verifiedUid,
                        "displayNameAr" to cleanName,
                        "companyNameAr" to cleanCompany,
                        "emblemId" to FounderEmblem.fromId(profile.emblemId).id,
                        "specializationId" to FounderSpecialization.fromId(profile.specializationId).id,
                        "activeSlotId" to safeSlot,
                        "tutorialCompleted" to profile.tutorialCompleted,
                        "totalTicketsSolved" to profile.totalTicketsSolved.coerceIn(0L, 1_000_000L),
                        "totalCampaignsCompleted" to profile.totalCampaignsCompleted.coerceIn(0L, 10_000L),
                        "bestCampaignScore" to profile.bestCampaignScore.coerceIn(0L, 10_000_000L),
                        "bestEndlessWave" to profile.bestEndlessWave.coerceIn(0L, 10_000L),
                        "unlockedAchievementIds" to safeBadges,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            upsertLeaderboardDoc(
                verifiedUid,
                profile.copy(
                    userId = verifiedUid,
                    displayNameAr = cleanName,
                    companyNameAr = cleanCompany,
                    unlockedAchievementIds = safeBadges,
                ),
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateUserProfileAndLeaderboard(uid: String, profile: UserAccountProfile): Result<Unit> {
        val path = "users/$uid"
        return try {
            val verifiedUid = requireUserId(uid)
            val cleanName = profile.displayNameAr.trim().take(40)
            val cleanCompany = profile.companyNameAr.trim().take(50)
            require(cleanName.length >= 2 && cleanCompany.length >= 2) {
                "Invalid profile string lengths"
            }
            val safeSlot = if (profile.activeSlotId in SaveSlotIds.ALL) profile.activeSlotId else SaveSlotIds.SLOT_1
            val safeBadges = profile.unlockedAchievementIds.distinct().take(32)
            val docRef = db.collection("users").document(verifiedUid)
            docRef.update(
                mapOf(
                    "displayNameAr" to cleanName,
                    "companyNameAr" to cleanCompany,
                    "emblemId" to FounderEmblem.fromId(profile.emblemId).id,
                    "specializationId" to FounderSpecialization.fromId(profile.specializationId).id,
                    "activeSlotId" to safeSlot,
                    "tutorialCompleted" to profile.tutorialCompleted,
                    "totalTicketsSolved" to profile.totalTicketsSolved.coerceIn(0L, 1_000_000L),
                    "totalCampaignsCompleted" to profile.totalCampaignsCompleted.coerceIn(0L, 10_000L),
                    "bestCampaignScore" to profile.bestCampaignScore.coerceIn(0L, 10_000_000L),
                    "bestEndlessWave" to profile.bestEndlessWave.coerceIn(0L, 10_000L),
                    "unlockedAchievementIds" to safeBadges,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            upsertLeaderboardDoc(
                verifiedUid,
                profile.copy(
                    userId = verifiedUid,
                    displayNameAr = cleanName,
                    companyNameAr = cleanCompany,
                    unlockedAchievementIds = safeBadges,
                ),
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun upsertLeaderboardDoc(uid: String, profile: UserAccountProfile) {
        val lbRef = db.collection("leaderboard").document(uid)
        val existing = lbRef.get().await()
        val emblem = FounderEmblem.fromId(profile.emblemId).id
        val spec = FounderSpecialization.fromId(profile.specializationId).id
        val bestScore = profile.bestCampaignScore.coerceIn(0L, 10_000_000L)
        val bestWave = profile.bestEndlessWave.coerceIn(0L, 10_000L)
        val achCount = profile.unlockedAchievementIds.distinct().size.toLong().coerceIn(0L, 32L)
        if (existing.exists()) {
            lbRef.update(
                mapOf(
                    "displayNameAr" to profile.displayNameAr,
                    "companyNameAr" to profile.companyNameAr,
                    "emblemId" to emblem,
                    "specializationId" to spec,
                    "bestCampaignScore" to bestScore,
                    "bestEndlessWave" to bestWave,
                    "achievementCount" to achCount,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            lbRef.set(
                mapOf(
                    "userId" to uid,
                    "visibility" to "PUBLIC",
                    "displayNameAr" to profile.displayNameAr,
                    "companyNameAr" to profile.companyNameAr,
                    "emblemId" to emblem,
                    "specializationId" to spec,
                    "bestCampaignScore" to bestScore,
                    "bestEndlessWave" to bestWave,
                    "achievementCount" to achCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    override fun observeSaveSlots(uid: String): Flow<List<CloudSaveSlotSummary>> = flow {
        val verifiedUid = requireUserId(uid)
        val colRef = db.collection("users").document(verifiedUid).collection("saveSlots")
        val path = colRef.path
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CloudSaveSlotSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.slotNumber }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == verifiedUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun fetchSaveSlotRun(uid: String, slotId: String): Result<Pair<Long, RunState>?> {
        val path = "users/$uid/saveSlots/$slotId"
        return try {
            val verifiedUid = requireUserId(uid)
            require(slotId in SaveSlotIds.ALL) { "Invalid slotId $slotId" }
            val snap = db.collection("users").document(verifiedUid)
                .collection("saveSlots").document(slotId).get().await()
            if (!snap.exists()) return Result.success(null)
            val updatedMs = snap.getLong("clientUpdatedAtMs") ?: 0L
            @Suppress("UNCHECKED_CAST")
            val rawMap = snap.get("runData") as? Map<String, Any?> ?: return Result.success(null)
            val decoded = FirestoreValueCodec.decodeRunFromMap(rawMap) ?: return Result.success(null)
            Result.success(updatedMs to decoded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    override suspend fun upsertSaveSlot(
        uid: String,
        slotNumber: Int,
        state: RunState,
        clientUpdatedAtMs: Long,
    ): Result<Unit> {
        val slotId = SaveSlotIds.slotIdForNumber(slotNumber)
        val path = "users/$uid/saveSlots/$slotId"
        return try {
            val verifiedUid = requireUserId(uid)
            val docRef = db.collection("users").document(verifiedUid)
                .collection("saveSlots").document(slotId)
            val companyName = state.founderCustomization.displayNameAr.trim().ifBlank { "وادي التقنية" }.take(50)
            val seedCode = state.seedCode.trim().ifBlank { "بذرة-01" }.take(40)
            val runMap = FirestoreValueCodec.encodeRunToMap(state)
            val safeMonth = state.month.toLong().coerceIn(1L, 10_000L)
            val safeWave = state.endlessWave.toLong().coerceIn(0L, 10_000L)
            val safeCash = state.cash.toLong().coerceIn(-100_000_000L, 1_000_000_000L)
            val safePmf = state.productMarketFit.toLong().coerceIn(0L, 100L)
            val safeTs = clientUpdatedAtMs.coerceAtLeast(0L)

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "companyNameAr" to companyName,
                        "seedCode" to seedCode,
                        "campaignMode" to state.campaignMode.name,
                        "difficulty" to state.difficulty.name,
                        "month" to safeMonth,
                        "endlessWave" to safeWave,
                        "cash" to safeCash,
                        "pmf" to safePmf,
                        "clientUpdatedAtMs" to safeTs,
                        "runData" to runMap,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to verifiedUid,
                        "slotNumber" to slotNumber.toLong().coerceIn(1L, 3L),
                        "companyNameAr" to companyName,
                        "seedCode" to seedCode,
                        "campaignMode" to state.campaignMode.name,
                        "difficulty" to state.difficulty.name,
                        "month" to safeMonth,
                        "endlessWave" to safeWave,
                        "cash" to safeCash,
                        "pmf" to safePmf,
                        "clientUpdatedAtMs" to safeTs,
                        "runData" to runMap,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteSaveSlot(uid: String, slotId: String): Result<Unit> {
        val path = "users/$uid/saveSlots/$slotId"
        return try {
            val verifiedUid = requireUserId(uid)
            require(slotId in SaveSlotIds.ALL) { "Invalid slotId $slotId" }
            db.collection("users").document(verifiedUid)
                .collection("saveSlots").document(slotId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun fetchArchiveEntries(uid: String): Result<List<ArchiveEntry>> {
        val path = "users/$uid/archiveEntries"
        return try {
            val verifiedUid = requireUserId(uid)
            val snap = db.collection("users").document(verifiedUid)
                .collection("archiveEntries").get().await()
            val items = snap.documents.mapNotNull { doc ->
                @Suppress("UNCHECKED_CAST")
                val entryMap = doc.get("entryData") as? Map<String, Any?> ?: return@mapNotNull null
                FirestoreValueCodec.decodeArchiveEntryFromMap(entryMap)
            }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    override suspend fun upsertArchiveEntry(uid: String, entry: ArchiveEntry): Result<Unit> {
        val safeId = entry.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "arch_entry" }
        val path = "users/$uid/archiveEntries/$safeId"
        return try {
            val verifiedUid = requireUserId(uid)
            val docRef = db.collection("users").document(verifiedUid)
                .collection("archiveEntries").document(safeId)
            val entryMap = FirestoreValueCodec.encodeArchiveEntryToMap(entry)
            val safeScore = entry.legacyScore.toLong().coerceIn(0L, 10_000_000L)
            val safeWave = entry.endlessWaveReached.toLong().coerceIn(0L, 10_000L)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "entryData" to entryMap,
                        "legacyScore" to safeScore,
                        "endlessWaveReached" to safeWave,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to verifiedUid,
                        "entryData" to entryMap,
                        "legacyScore" to safeScore,
                        "endlessWaveReached" to safeWave,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override fun observeLeaderboard(orderByWave: Boolean): Flow<List<GlobalLeaderboardEntry>> = flow {
        requireUserId()
        val sortField = if (orderByWave) "bestEndlessWave" else "bestCampaignScore"
        val query = db.collection("leaderboard")
            .whereEqualTo("visibility", "PUBLIC")
            .orderBy(sortField, Query.Direction.DESCENDING)
            .limit(25L)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GlobalLeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, "leaderboard")
                    }
                    throw error
                }
        )
    }
}
