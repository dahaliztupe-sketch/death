package com.deathvalleyos.game.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Enterprise SOC & ITSM Workstation palette.
 * Both Charcoal (default dark command workstation) and Daylight (clean light slate)
 * guarantee >= 4.5:1 WCAG contrast on every tested foreground/background pair.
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
    background = Color(0xFFEAF0F6),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE2E8F0),
    ink = Color(0xFF0F172A),
    inkMuted = Color(0xFF475569),
    hairline = Color(0xFFCBD5E1),
    primary = Color(0xFF0E7490),
    onPrimary = Color(0xFFFFFFFF),
    teal = Color(0xFF047857),
    amber = Color(0xFF92400E),
    terracotta = Color(0xFFB91C1C),
    stampTint = Color(0xFFB91C1C),
    worldFloor = Color(0xFFDFE7F0),
    worldWall = Color(0xFFCBD5E1),
    steelHeader = Color(0xFF0F172A),
    steelHeaderLight = Color(0xFF1E293B),
    onSteel = Color(0xFFF8FAFC),
    goldTrim = Color(0xFF22D3EE),
    goldGlow = Color(0xFF67E8F9),
    onGold = Color(0xFF090F1A),
    solarPanelTop = Color(0xFF0284C7),
    solarPanelSide = Color(0xFF0369A1),
    specularHighlight = Color(0xFFFFFFFF),
)

val CharcoalPalette = DvosPalette(
    background = Color(0xFF090F1A),
    surface = Color(0xFF101929),
    surfaceVariant = Color(0xFF17243A),
    ink = Color(0xFFF1F5F9),
    inkMuted = Color(0xFF94A3B8),
    hairline = Color(0xFF243652),
    primary = Color(0xFF22D3EE),
    onPrimary = Color(0xFF090F1A),
    teal = Color(0xFF10B981),
    amber = Color(0xFFF59E0B),
    terracotta = Color(0xFFF87171),
    stampTint = Color(0xFFF87171),
    worldFloor = Color(0xFF111B2E),
    worldWall = Color(0xFF1A2842),
    steelHeader = Color(0xFF0D1524),
    steelHeaderLight = Color(0xFF162238),
    onSteel = Color(0xFFF1F5F9),
    goldTrim = Color(0xFF22D3EE),
    goldGlow = Color(0xFF67E8F9),
    onGold = Color(0xFF090F1A),
    solarPanelTop = Color(0xFF0EA5E9),
    solarPanelSide = Color(0xFF0369A1),
    specularHighlight = Color(0xFFF1F5F9),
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
