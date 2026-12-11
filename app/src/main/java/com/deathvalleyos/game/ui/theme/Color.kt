package com.deathvalleyos.game.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Editorial Founder's Ledger palette.
 * Daylight uses warm desert paper surfaces to avoid outdoor glare and preserve >= 4.5:1 contrast.
 */
data class DvosPalette(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val ink: Color,
    val inkMuted: Color,
    val hairline: Color,
    val primary: Color,
    val onPrimary: Color,
    val teal: Color,
    val amber: Color,
    val terracotta: Color,
    val stampTint: Color,
    val worldFloor: Color,
    val worldWall: Color,
    val steelHeader: Color,
    val steelHeaderLight: Color,
    val onSteel: Color,
    val goldTrim: Color,
    val goldGlow: Color,
    val onGold: Color,
    val solarPanelTop: Color,
    val solarPanelSide: Color,
    val specularHighlight: Color,
)

val DaylightPalette = DvosPalette(
    background = Color(0xFFEDE0C8),
    surface = Color(0xFFF6EFE0),
    surfaceVariant = Color(0xFFE7DAC0),
    ink = Color(0xFF1A1816),
    inkMuted = Color(0xFF4F473E),
    hairline = Color(0xFFBFA982),
    primary = Color(0xFF284367),
    onPrimary = Color(0xFFFCF8EE),
    teal = Color(0xFF1B5E5A),
    amber = Color(0xFF8A5A00),
    terracotta = Color(0xFFA8331E),
    stampTint = Color(0xFF8F2918),
    worldFloor = Color(0xFFE4D8C5),
    worldWall = Color(0xFFD5C6AE),
    steelHeader = Color(0xFF2B4162),
    steelHeaderLight = Color(0xFF3E5982),
    onSteel = Color(0xFFFCF8EE),
    goldTrim = Color(0xFFC79B3B),
    goldGlow = Color(0xFFF5DC8E),
    onGold = Color(0xFF1A1816),
    solarPanelTop = Color(0xFF1F4E79),
    solarPanelSide = Color(0xFF153554),
    specularHighlight = Color(0xFFFFFFFF),
)

val CharcoalPalette = DvosPalette(
    background = Color(0xFF141820),
    surface = Color(0xFF1E242E),
    surfaceVariant = Color(0xFF2A3240),
    ink = Color(0xFFF2EDE4),
    inkMuted = Color(0xFFC2B9AA),
    hairline = Color(0xFF4A5366),
    primary = Color(0xFF56B8B3),
    onPrimary = Color(0xFF102423),
    teal = Color(0xFF56B8B3),
    amber = Color(0xFFE5AE42),
    terracotta = Color(0xFFEA7A66),
    stampTint = Color(0xFFEA7A66),
    worldFloor = Color(0xFF262D38),
    worldWall = Color(0xFF343D4B),
    steelHeader = Color(0xFF1A2434),
    steelHeaderLight = Color(0xFF2A3950),
    onSteel = Color(0xFFF2EDE4),
    goldTrim = Color(0xFFD2A948),
    goldGlow = Color(0xFFE7C772),
    onGold = Color(0xFF1A1816),
    solarPanelTop = Color(0xFF286399),
    solarPanelSide = Color(0xFF1A4369),
    specularHighlight = Color(0xFFF6EFE0),
)

fun relativeLuminance(color: Color): Double {
    fun channel(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(color.red) +
        0.7152 * channel(color.green) +
        0.0722 * channel(color.blue)
}

fun contrastRatio(foreground: Color, background: Color): Double {
    val l1 = relativeLuminance(foreground)
    val l2 = relativeLuminance(background)
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
}
