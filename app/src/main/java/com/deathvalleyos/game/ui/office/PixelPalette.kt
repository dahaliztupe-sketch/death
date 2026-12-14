package com.deathvalleyos.game.ui.office

import androidx.compose.ui.graphics.Color
import com.deathvalleyos.game.ui.theme.ThemeMode

/**
 * Corporate IT Workstation & NOC Server-Room pixel palette tokens:
 * - DAYLIGHT: clean architectural enterprise slate office
 * - CHARCOAL: HackVantage-inspired midnight SOC / NOC command room
 */
data class OfficePixelColors(
    val wallDark: Color,
    val wallMid: Color,
    val floorA: Color,
    val floorB: Color,
    val trim: Color,
    val deskWood: Color,
    val deskShadow: Color,
    val monitorShell: Color,
    val monitorScreen: Color,
    val phosphorOk: Color,
    val phosphorWarn: Color,
    val phosphorAlert: Color,
    val rackMetal: Color,
    val rackSlot: Color,
    val printerBody: Color,
    val paperWhite: Color,
    val cactusGreen: Color,
    val potTerracotta: Color,
    val windowSky: Color,
    val hairDark: Color,
    val outline: Color,
)

object PixelPalette {

    val daylight = OfficePixelColors(
        wallDark = Color(0xFF94A3B8),
        wallMid = Color(0xFFCBD5E1),
        floorA = Color(0xFFE2E8F0),
        floorB = Color(0xFFD5DFEB),
        trim = Color(0xFF475569),
        deskWood = Color(0xFF64748B),
        deskShadow = Color(0xFF334155),
        monitorShell = Color(0xFF1E293B),
        monitorScreen = Color(0xFF0A1624),
        phosphorOk = Color(0xFF10B981),
        phosphorWarn = Color(0xFFF59E0B),
        phosphorAlert = Color(0xFFEF4444),
        rackMetal = Color(0xFF334155),
        rackSlot = Color(0xFF0F172A),
        printerBody = Color(0xFFF1F5F9),
        paperWhite = Color(0xFFFFFFFF),
        cactusGreen = Color(0xFF0D9488),
        potTerracotta = Color(0xFF475569),
        windowSky = Color(0xFF38BDF8),
        hairDark = Color(0xFF0F172A),
        outline = Color(0xFF0F172A),
    )

    val charcoal = OfficePixelColors(
        wallDark = Color(0xFF090F1A),
        wallMid = Color(0xFF101929),
        floorA = Color(0xFF132036),
        floorB = Color(0xFF0E182B),
        trim = Color(0xFF22D3EE),
        deskWood = Color(0xFF2B3D5B),
        deskShadow = Color(0xFF162238),
        monitorShell = Color(0xFF475569),
        monitorScreen = Color(0xFF06131E),
        phosphorOk = Color(0xFF10B981),
        phosphorWarn = Color(0xFFF59E0B),
        phosphorAlert = Color(0xFFF87171),
        rackMetal = Color(0xFF1E293B),
        rackSlot = Color(0xFF090F1A),
        printerBody = Color(0xFF64748B),
        paperWhite = Color(0xFFE2E8F0),
        cactusGreen = Color(0xFF14B8A6),
        potTerracotta = Color(0xFF334155),
        windowSky = Color(0xFF0C2D48),
        hairDark = Color(0xFF090F1A),
        outline = Color(0xFF04080F),
    )

    fun resolve(themeMode: ThemeMode): OfficePixelColors =
        if (themeMode == ThemeMode.CHARCOAL) charcoal else daylight
}
