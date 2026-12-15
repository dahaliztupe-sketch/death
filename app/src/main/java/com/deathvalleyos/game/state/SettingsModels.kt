package com.deathvalleyos.game.state

import com.deathvalleyos.game.ui.theme.ThemeMode
import com.squareup.moshi.JsonClass

/**
 * Eight required UX states per screen (AC11 & Section 12.1).
 */
enum class ScreenState(val labelAr: String) {
    FIRST_RUN("أول تشغيل"),
    LOADING("جارٍ التحميل"),
    EMPTY("فارغ"),
    PARTIAL("جزئي"),
    ERROR("خطأ"),
    OFFLINE("دون اتصال"),
    SUCCESS("نجاح"),
    DISABLED("معطّل"),
}

enum class AppDestination(val titleAr: String, val isSliceOneFull: Boolean) {
    COMMAND("القيادة", true),
    COMPANY("الشركة", true),
    TEAM("الفريق", true),
    TIMELINE("السجل الزمني", true),
    ARCHIVE("الأرشيف", true),
    ANALYTICS("الإحصائيات", true),
    MISSIONS("المهام والأهداف", true),
    HQ_STUDIO("المقر والمؤسس", true),
    BOARDROOM("المجلس والتقارير", true),
    HALL_OF_FAME("صالة العرض", true),
    PRODUCT_TECH("المنتج والتقنية", true),
    MARKET_RIVALS("السوق والمنافسون", true),
    CONTRACTS_GEAR("العقود والأمن", true),
    CAMPAIGN_SETUP("إعداد الجولة", true),
    GUIDE("دليل المؤسس", true),
    SAVE_SLOTS("خانات الحفظ", true),
    CAREER_PROFILE("ملف المسيرة", true),
    LEADERBOARD("لوحة الصدارة", true),
    SETTINGS("الإعدادات", true),
}

enum class WorldQualityPreference {
    AUTO,
    FORCE_2D,
}

enum class CommandSurfaceMode {
    ACTIVE_BEAT,
    DEPARTMENT_HUB,
    MAP_ONLY,
}

@JsonClass(generateAdapter = true)
data class SettingsState(
    val themeMode: ThemeMode = ThemeMode.CHARCOAL,
    val reducedMotion: Boolean = false,
    val soundMuted: Boolean = false,
    val sfxDecisionsEnabled: Boolean = true,
    val sfxEventsEnabled: Boolean = true,
    val sfxNotificationsEnabled: Boolean = true,
    val worldQualityPref: WorldQualityPreference = WorldQualityPreference.AUTO,
    val autoPauseOnEscalation: Boolean = false,
)

enum class CinematicEventKind {
    FATEFUL_DECISION,
    ECONOMIC_SHOCK_RESOLVED,
    CRISIS_AVERTED,
    BOARD_CAPITAL_RAISED,
    MILESTONE_ACHIEVED,
}

data class CinematicMoment(
    val id: Long,
    val kind: CinematicEventKind,
    val titleAr: String,
    val subtitleAr: String,
    val impactBadgeAr: String? = null,
    val isCritical: Boolean = false,
)
