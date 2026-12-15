package com.deathvalleyos.game.cloud

import androidx.annotation.Keep
import com.deathvalleyos.game.sim.ArchiveStore
import com.deathvalleyos.game.sim.CampaignDifficulty
import com.deathvalleyos.game.sim.CampaignMode
import com.deathvalleyos.game.sim.RunState
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FounderEmblem(val id: String, val labelAr: String) {
    SHIELD("shield", "درع العمليات"),
    FALCON("falcon", "صقر الاستجابة"),
    OASIS("oasis", "واحة الاستقرار"),
    CIRCUIT("circuit", "عقدة الشبكة"),
    CROWN("crown", "تاج الريادة"),
    COMPASS("compass", "بوصلة القائد");

    companion object {
        fun fromId(raw: String?): FounderEmblem =
            entries.firstOrNull { it.id == raw } ?: SHIELD
    }
}

enum class FounderSpecialization(
    val id: String,
    val titleAr: String,
    val bonusNoteAr: String,
) {
    STABILITY_ARCHITECT(
        id = "STABILITY_ARCHITECT",
        titleAr = "مهندس الاستقرار التشغيلي",
        bonusNoteAr = "يركّز على تقليل الدين التقني وثبات البنية التحتية منذ الشهر الأول.",
    ),
    SECURITY_ANALYST(
        id = "SECURITY_ANALYST",
        titleAr = "محلل الأمن السيبراني",
        bonusNoteAr = "يركّز على سرعة احتواء الهجمات وحماية عقد الهوية الحساسة.",
    ),
    OPS_DIRECTOR(
        id = "OPS_DIRECTOR",
        titleAr = "مدير العمليات والعقود",
        bonusNoteAr = "يركّز على موازنة العقود السحابية وإنتاجية الفريق دون احتراق.",
    );

    companion object {
        fun fromId(raw: String?): FounderSpecialization =
            entries.firstOrNull { it.id == raw } ?: STABILITY_ARCHITECT
    }
}

object SaveSlotIds {
    const val SLOT_1 = "slot_1"
    const val SLOT_2 = "slot_2"
    const val SLOT_3 = "slot_3"
    val ALL = listOf(SLOT_1, SLOT_2, SLOT_3)

    fun slotNumber(slotId: String): Int = when (slotId) {
        SLOT_2 -> 2
        SLOT_3 -> 3
        else -> 1
    }

    fun slotIdForNumber(number: Int): String = when (number) {
        2 -> SLOT_2
        3 -> SLOT_3
        else -> SLOT_1
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccountProfile(
    val userId: String = "",
    val displayNameAr: String = "",
    val companyNameAr: String = "",
    val emblemId: String = FounderEmblem.SHIELD.id,
    val specializationId: String = FounderSpecialization.STABILITY_ARCHITECT.id,
    val activeSlotId: String = SaveSlotIds.SLOT_1,
    val tutorialCompleted: Boolean = false,
    val totalTicketsSolved: Long = 0L,
    val totalCampaignsCompleted: Long = 0L,
    val bestCampaignScore: Long = 0L,
    val bestEndlessWave: Long = 0L,
    val unlockedAchievementIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudSaveSlotSummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val slotNumber: Long = 1L,
    val companyNameAr: String = "",
    val seedCode: String = "",
    val campaignMode: String = CampaignMode.STORY.name,
    val difficulty: String = CampaignDifficulty.STANDARD.name,
    val month: Long = 1L,
    val endlessWave: Long = 0L,
    val cash: Long = 0L,
    val pmf: Long = 0L,
    val clientUpdatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GlobalLeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val visibility: String = "PUBLIC",
    val displayNameAr: String = "",
    val companyNameAr: String = "",
    val emblemId: String = FounderEmblem.SHIELD.id,
    val specializationId: String = FounderSpecialization.STABILITY_ARCHITECT.id,
    val bestCampaignScore: Long = 0L,
    val bestEndlessWave: Long = 0L,
    val achievementCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class LocalSlotMeta(
    val slotId: String,
    val slotNumber: Int,
    val hasRun: Boolean,
    val companyNameAr: String = "",
    val seedCode: String = "",
    val campaignMode: CampaignMode = CampaignMode.STORY,
    val difficulty: CampaignDifficulty = CampaignDifficulty.STANDARD,
    val month: Int = 1,
    val endlessWave: Int = 0,
    val cash: Int = 0,
    val pmf: Int = 0,
    val localUpdatedAtMs: Long = 0L,
    val syncedToCloud: Boolean = false,
    val cloudUpdatedAtMs: Long = 0L,
)

enum class MergeChoice {
    PICK_NEWEST,
    PICK_LOCAL,
    PICK_CLOUD,
}

data class MergePreviewBundle(
    val localRun: RunState,
    val localUpdatedAtMs: Long,
    val localArchive: ArchiveStore,
    val cloudRun: RunState?,
    val cloudUpdatedAtMs: Long,
    val cloudArchiveEntriesCount: Int,
    val cloudProfileExists: Boolean,
) {
    val recommendLocal: Boolean
        get() = cloudRun == null ||
            localUpdatedAtMs >= cloudUpdatedAtMs ||
            localRun.month > cloudRun.month
}

data class AuthSession(
    val uid: String,
    val googleDisplayName: String? = null,
    val googleEmail: String? = null,
)
