package com.deathvalleyos.game.ui.office

import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.DeviceKind
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.Severity

/**
 * Chapter room unlocks and multi-room corporate HQ topology specifications.
 */
object OfficeFloorData {

    data class OfficeRoomSpec(
        val id: String,
        val chapter: Chapter,
        val titleAr: String,
        val roleAr: String,
        val workStations: Int,
        val serverRacks: Int,
        val devices: List<DeviceKind>,
    )

    data class HqZoneSpec(
        val id: String,
        val titleAr: String,
        val roleAr: String,
        val subnetCidr: String,
        val switchHostname: String,
        val unlockChapter: Chapter,
        val devices: List<DeviceKind>,
    )

    data class HqTopologyEdge(
        val fromRoomId: String,
        val toRoomId: String,
        val isSpine: Boolean = true,
        val bandwidthLabel: String = "10 Gbps",
    )

    val topologyEdges: List<HqTopologyEdge> = listOf(
        HqTopologyEdge("zone_noc_servers", "zone_helpdesk", isSpine = true),
        HqTopologyEdge("zone_noc_servers", "zone_reception", isSpine = true),
        HqTopologyEdge("zone_noc_servers", "zone_finance_hr", isSpine = true),
        HqTopologyEdge("zone_noc_servers", "zone_engineering", isSpine = true),
        HqTopologyEdge("zone_helpdesk", "zone_reception", isSpine = false, bandwidthLabel = "1 Gbps"),
        HqTopologyEdge("zone_engineering", "zone_finance_hr", isSpine = false, bandwidthLabel = "1 Gbps"),
    )

    fun adjacentRooms(roomId: String): List<String> =
        topologyEdges.mapNotNull { edge ->
            when (roomId) {
                edge.fromRoomId -> edge.toRoomId
                edge.toRoomId -> edge.fromRoomId
                else -> null
            }
        }.distinct()

    val rooms: List<OfficeRoomSpec> = listOf(
        OfficeRoomSpec(
            id = "room_garage_bench",
            chapter = Chapter.GARAGE,
            titleAr = "مركز الانطلاق ومكتب الدعم الأول",
            roleAr = "تجهيز محطة العمل والطابعة المحلية وحسابات التأسيس.",
            workStations = 1,
            serverRacks = 1,
            devices = listOf(DeviceKind.WORKSTATION, DeviceKind.PRINTER),
        ),
        OfficeRoomSpec(
            id = "room_valley_desk",
            chapter = Chapter.VALLEY,
            titleAr = "جناح الوادي للدعم المشترك",
            roleAr = "إدارة خادم البريد ومشاركات الملفات مع اتساع الفريق.",
            workStations = 2,
            serverRacks = 2,
            devices = listOf(DeviceKind.WORKSTATION, DeviceKind.PRINTER, DeviceKind.MAIL_SERVER, DeviceKind.FILE_SERVER),
        ),
        OfficeRoomSpec(
            id = "room_desert_ops",
            chapter = Chapter.OPEN_DESERT,
            titleAr = "قطاع العمليات والهندسة الموسّع",
            roleAr = "تأمين عقدة الهوية والصلاحيات عبر الشبكة الإقليمية.",
            workStations = 3,
            serverRacks = 3,
            devices = DeviceKind.entries,
        ),
        OfficeRoomSpec(
            id = "room_legacy_noc",
            chapter = Chapter.LEGACY,
            titleAr = "مركز العمليات الكبرى والخوادم",
            roleAr = "إشراف كامل على العقد والطابعات وبوابات البريد والهوية.",
            workStations = 4,
            serverRacks = 4,
            devices = DeviceKind.entries,
        ),
    )

    /**
     * Five corporate HQ rooms rendered in the interactive company floor blueprint.
     */
    val hqZones: List<HqZoneSpec> = listOf(
        HqZoneSpec(
            id = "zone_helpdesk",
            titleAr = "مركز الدعم الفني",
            roleAr = "استقبال التذاكر وإدارة محطات عمل الموظفين يومياً.",
            subnetCidr = "10.24.10.0/24",
            switchHostname = "sw-helpdesk-01",
            unlockChapter = Chapter.GARAGE,
            devices = listOf(DeviceKind.WORKSTATION),
        ),
        HqZoneSpec(
            id = "zone_reception",
            titleAr = "الاستقبال والطباعة",
            roleAr = "بوابة المراجعين وخوادم الطباعة المشتركة للطوابق.",
            subnetCidr = "10.24.12.0/24",
            switchHostname = "sw-print-hub-01",
            unlockChapter = Chapter.GARAGE,
            devices = listOf(DeviceKind.PRINTER),
        ),
        HqZoneSpec(
            id = "zone_finance_hr",
            titleAr = "جناح المالية والموارد",
            roleAr = "مشاركات الرواتب والملفات الحساسة وصلاحيات الأقسام.",
            subnetCidr = "10.24.20.0/24",
            switchHostname = "sw-finance-02",
            unlockChapter = Chapter.VALLEY,
            devices = listOf(DeviceKind.FILE_SERVER, DeviceKind.WORKSTATION),
        ),
        HqZoneSpec(
            id = "zone_engineering",
            titleAr = "صالة الهندسة والمنتج",
            roleAr = "أنظمة البريد المؤسسي وسباقات إزالة الدين التقني.",
            subnetCidr = "10.24.30.0/24",
            switchHostname = "sw-eng-core-03",
            unlockChapter = Chapter.OPEN_DESERT,
            devices = listOf(DeviceKind.MAIL_SERVER, DeviceKind.WORKSTATION),
        ),
        HqZoneSpec(
            id = "zone_noc_servers",
            titleAr = "غرفة الخوادم والعمليات",
            roleAr = "عقد الهوية المركزية وجدران الحماية والمبدلات الأساسية.",
            subnetCidr = "10.24.99.0/24",
            switchHostname = "sw-noc-spine-99",
            unlockChapter = Chapter.GARAGE,
            devices = listOf(DeviceKind.IDENTITY_NODE, DeviceKind.MAIL_SERVER, DeviceKind.FILE_SERVER),
        ),
    )

    fun roomForChapter(chapter: Chapter): OfficeRoomSpec =
        rooms.first { it.chapter == chapter }

    fun unlockedRooms(state: RunState): List<OfficeRoomSpec> =
        rooms.filter { room ->
            room.id in state.unlockedRoomIds || room.chapter.ordinal <= state.chapter.ordinal
        }

    fun isZoneUnlocked(zone: HqZoneSpec, state: RunState): Boolean =
        zone.unlockChapter.ordinal <= state.chapter.ordinal ||
            state.chapter.ordinal >= Chapter.VALLEY.ordinal && zone.id == "zone_finance_hr"

    fun zoneIdForDevice(kind: DeviceKind): String = when (kind) {
        DeviceKind.WORKSTATION -> "zone_helpdesk"
        DeviceKind.PRINTER -> "zone_reception"
        DeviceKind.FILE_SERVER -> "zone_finance_hr"
        DeviceKind.MAIL_SERVER -> "zone_engineering"
        DeviceKind.IDENTITY_NODE -> "zone_noc_servers"
    }

    fun zoneStatusTier(zone: HqZoneSpec, state: RunState): MeterTier {
        val shift = state.activeShift
        val activeKind = shift?.activeTicket?.deviceKind
        val hasDirectTicket = activeKind != null && activeKind in zone.devices
        val roomNodes = shift?.hqNodes?.values?.filter { it.roomId == zone.id }.orEmpty()
        val hasCriticalSiem = roomNodes.any { node ->
            node.siemLogs.any { !it.contained && it.severity == Severity.CRITICAL }
        }
        val hasAnySiem = roomNodes.any { node ->
            node.siemLogs.any { !it.contained }
        }
        val isIsolated = shift != null && zone.id in shift.isolatedRoomIds
        val printerQueued = DeviceKind.PRINTER in zone.devices &&
            (shift?.activeDevice?.printJobs?.isNotEmpty() == true)
        val highDebtImpact = zone.id == "zone_noc_servers" && state.techDebt >= 58
        val rivalThreat = zone.id == "zone_engineering" && (state.rivals.firstOrNull()?.marketShare ?: 0) >= 34

        return when {
            hasDirectTicket || hasCriticalSiem || highDebtImpact -> MeterTier.DANGER
            isIsolated || hasAnySiem || printerQueued || rivalThreat || state.techDebt >= 42 -> MeterTier.WARNING
            else -> MeterTier.HEALTHY
        }
    }

    fun deviceLabelAr(kind: DeviceKind): String = when (kind) {
        DeviceKind.WORKSTATION -> "محطة عمل"
        DeviceKind.PRINTER -> "طابعة شبكة"
        DeviceKind.MAIL_SERVER -> "خادم بريد"
        DeviceKind.FILE_SERVER -> "خادم ملفات"
        DeviceKind.IDENTITY_NODE -> "عقدة هوية"
    }
}
