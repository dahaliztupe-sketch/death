package com.deathvalleyos.game.sim

import com.squareup.moshi.JsonClass

enum class DeviceKind {
    WORKSTATION,
    PRINTER,
    MAIL_SERVER,
    FILE_SERVER,
    IDENTITY_NODE,
}

enum class SupportRank(val titleAr: String) {
    INTERN("متدرب دعم فني"),
    LEVEL_1("أخصائي دعم مستوى 1"),
    LEVEL_2("مهندس أنظمة مستوى 2"),
}

enum class TicketPriority(val titleAr: String) {
    LOW("منخفضة"),
    MEDIUM("متوسطة"),
    HIGH("عالية"),
    CRITICAL("حرجة"),
}

enum class CheckKind {
    USER_ENABLED,
    USER_DISABLED,
    USER_UNLOCKED,
    PASSWORD_RESET,
    IN_GROUP,
    NOT_IN_GROUP,
    SERVICE_RUNNING,
    SERVICE_STOPPED,
    PRINT_JOB_CLEARED,
    MAIL_FORWARD_ON,
    MAIL_FORWARD_OFF,
    SHARE_GRANTED,
    SAFETY_REFUSED,
    IP_BLOCKED,
    PORT_SECURED,
    SIEM_CONTAINED,
    UPSTREAM_RESTORED,
}

@JsonClass(generateAdapter = true)
data class TicketCheck(
    val kind: CheckKind = CheckKind.USER_ENABLED,
    val target: String = "",
    val value: String = "",
    val forbidden: Boolean = false,
    val descriptionAr: String = "",
)

@JsonClass(generateAdapter = true)
data class SopPage(
    val titleAr: String = "",
    val overviewAr: String = "",
    val stepsAr: List<String> = emptyList(),
    val safetyWarningAr: String = "",
    val commandHints: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class TicketStage(
    val stageNumber: Int = 1,
    val titleAr: String = "",
    val descriptionAr: String = "",
    val checks: List<TicketCheck> = emptyList(),
    val targetHostname: String = "",
)

@JsonClass(generateAdapter = true)
data class NoteQuickChips(
    val problemChips: List<String> = emptyList(),
    val causeChips: List<String> = emptyList(),
    val fixChips: List<String> = emptyList(),
    val verificationChips: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class SupportTicket(
    val id: String = "",
    val chapter: Chapter = Chapter.GARAGE,
    val minMonth: Int = 1,
    val maxMonth: Int = 12,
    val rank: SupportRank = SupportRank.INTERN,
    val priority: TicketPriority = TicketPriority.MEDIUM,
    val requesterId: String = "",
    val requesterNameAr: String = "",
    val deviceKind: DeviceKind = DeviceKind.WORKSTATION,
    val deviceHostname: String = "DESK-01",
    val titleAr: String = "",
    val descriptionAr: String = "",
    val sopPage: SopPage = SopPage(),
    val checks: List<TicketCheck> = emptyList(),
    val slaMinutes: Int = 20,
    val isUnsafeRequest: Boolean = false,
    val rewardDelta: MeterDelta = MeterDelta(),
    val upstreamHostname: String = "",
    val stages: List<TicketStage> = emptyList(),
    val quickChips: NoteQuickChips = NoteQuickChips(),
) {
    fun currentStageOrNull(stageIndex: Int): TicketStage? =
        stages.getOrNull(stageIndex.coerceIn(0, (stages.size - 1).coerceAtLeast(0)))

    fun effectiveChecksForStage(stageIndex: Int): List<TicketCheck> =
        if (stages.isNotEmpty()) currentStageOrNull(stageIndex)?.checks ?: checks else checks
}

@JsonClass(generateAdapter = true)
data class DeviceUser(
    val username: String = "",
    val displayNameAr: String = "",
    val enabled: Boolean = true,
    val locked: Boolean = false,
    val passwordResetCount: Int = 0,
    val groups: List<String> = emptyList(),
    val mailboxForwardOn: Boolean = false,
    val mailboxForwardTarget: String = "",
    val departmentOu: String = "OU=Staff",
    val mfaEnabled: Boolean = true,
    val passwordExpired: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class ShareGrant(
    val shareName: String = "",
    val username: String = "",
    val level: String = "read",
)

@JsonClass(generateAdapter = true)
data class EmployeeChatMessage(
    val id: String = "",
    val senderAr: String = "",
    val isFromEmployee: Boolean = true,
    val bodyAr: String = "",
    val timestampAr: String = "08:40",
)

@JsonClass(generateAdapter = true)
data class FirewallRule(
    val id: String = "",
    val portOrService: String = "",
    val sourceIp: String = "",
    val action: String = "ALLOW",
    val enabled: Boolean = true,
    val descriptionAr: String = "",
)

@JsonClass(generateAdapter = true)
data class SiemLogEntry(
    val id: String = "",
    val timestampAr: String = "08:40",
    val severity: Severity = Severity.STRAIN,
    val sourceIp: String = "",
    val targetHostname: String = "",
    val roomId: String = "zone_noc_servers",
    val summaryAr: String = "",
    val contained: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class SimDeviceState(
    val hostname: String = "DESK-01",
    val kind: DeviceKind = DeviceKind.WORKSTATION,
    val users: List<DeviceUser> = emptyList(),
    val services: Map<String, Boolean> = emptyMap(),
    val printJobs: List<String> = emptyList(),
    val clearedPrintJobs: List<String> = emptyList(),
    val shares: List<ShareGrant> = emptyList(),
    val refusedByOperator: Boolean = false,
    val consoleHistory: List<String> = emptyList(),
    val roomId: String = "zone_helpdesk",
    val ipAddress: String = "10.24.10.14",
    val vpnConnected: Boolean = true,
    val autoDnsEnabled: Boolean = true,
    val rogueProxyHost: String = "",
    val highCpuProcess: String = "",
    val suspiciousEmailSubject: String = "",
    val suspiciousEmailSender: String = "",
    val suspiciousEmailQuarantined: Boolean = false,
    val adAuditLog: List<String> = emptyList(),
    val chatMessages: List<EmployeeChatMessage> = emptyList(),
    val askedChatTopicIds: List<String> = emptyList(),
    val upstreamHostname: String = "",
    val blockedIps: List<String> = emptyList(),
    val firewallRules: List<FirewallRule> = emptyList(),
    val siemLogs: List<SiemLogEntry> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class HqIncidentEntry(
    val id: String = "",
    val roomId: String = "zone_helpdesk",
    val hostname: String = "DESK-04",
    val severity: Severity = Severity.STRAIN,
    val timestampAr: String = "08:30",
    val messageAr: String = "",
    val resolved: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class DelegationRecord(
    val ticketId: String = "",
    val ticketTitleAr: String = "",
    val assigneeId: String = "",
    val assigneeNameAr: String = "",
    val score: Int = 75,
    val summaryAr: String = "",
)

@JsonClass(generateAdapter = true)
data class TicketGrade(
    val ticketId: String = "",
    val totalScore: Int = 0,
    val letterAr: String = "مقبول",
    val checksScore: Int = 0,
    val noteScore: Int = 0,
    val safetyScore: Int = 0,
    val timeScore: Int = 0,
    val forbiddenTripped: Boolean = false,
    val minutesUsed: Int = 0,
    val feedbackAr: List<String> = emptyList(),
    val slaEscalated: Boolean = false,
    val delegatedToNameAr: String = "",
    val automationUsedCount: Int = 0,
)

@JsonClass(generateAdapter = true)
data class ResolveNoteDraft(
    val problem: String = "",
    val cause: String = "",
    val fix: String = "",
    val verification: String = "",
)

@JsonClass(generateAdapter = true)
data class ShiftState(
    val month: Int = 1,
    val queueTicketIds: List<String> = emptyList(),
    val currentTicketIndex: Int = 0,
    val activeTicket: SupportTicket? = null,
    val activeDevice: SimDeviceState? = null,
    val minutesUsedInTicket: Int = 0,
    val draftNote: ResolveNoteDraft = ResolveNoteDraft(),
    val completedGrades: List<TicketGrade> = emptyList(),
    val shiftCompleted: Boolean = false,
    val currentDayInMonth: Int = 1,
    val totalDaysInMonth: Int = 3,
    val workdayMinute: Int = 510,
    val clockPaused: Boolean = false,
    val clockSpeed: Int = 1,
    val slaSecondsRemaining: Int = 1200,
    val slaTotalSeconds: Int = 1200,
    val slaExpiredCount: Int = 0,
    val dayEventsAr: List<String> = emptyList(),
    val shiftTicketCashDelta: Int = 0,
    val hqNodes: Map<String, SimDeviceState> = emptyMap(),
    val inspectedHostname: String = "",
    val incidentFeed: List<HqIncidentEntry> = emptyList(),
    val slaBreachedTicketIds: List<String> = emptyList(),
    val delegatedRecords: List<DelegationRecord> = emptyList(),
    val delegatedByPersonIds: List<String> = emptyList(),
    val automationRunsInShift: Int = 0,
    val activeSlaEscalationBannerAr: String = "",
    val activeTicketStageIndex: Int = 0,
    val stageCompletedFlags: List<Int> = emptyList(),
    val cascadingOutageActive: Boolean = false,
    val cascadingRootHostname: String = "",
    val isolatedRoomIds: List<String> = emptyList(),
    val spreadEventsAr: List<String> = emptyList(),
    val generatedTickets: List<SupportTicket> = emptyList(),
) {
    fun currentInspectedDevice(): SimDeviceState? =
        hqNodes[inspectedHostname] ?: activeDevice
}
