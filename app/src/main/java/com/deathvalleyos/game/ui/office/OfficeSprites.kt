package com.deathvalleyos.game.ui.office

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Hand-crafted 12x16 pixel-art sprites stored as uniform character grids.
 * Rendered onto offscreen Android Bitmaps and drawn via FilterQuality.None at integer scale.
 */
object OfficeSprites {

    const val SPRITE_WIDTH = 12
    const val SPRITE_HEIGHT = 16

    // Character glyphs:
    // '.' transparent | 'O' outline | 'H' hair | 'S' skin | 'B' primary attire
    // 'A' accent/trim | 'D' desk/shadow | 'M' monitor shell | 'C' screen bg
    // 'G' green LED | 'Y' amber LED | 'R' red LED | 'P' printer/rack | 'W' paper/white
    // 'K' dark slot/keyboard | 'V' office plant foliage | 'T' architectural planter
    val OPERATOR_FRAME_0 = listOf(
        "...OOOOOO...",
        "..OHHHHHHO..",
        "..OHSSSSHO..",
        "..OSSOOSSO..",
        "..OSSSSSSO..",
        "...OOOOOO...",
        "..OBBBBBBO..",
        ".OBBAOOABBO.",
        ".OBBBBBBBBO.",
        ".OSSSSSSSSO.",
        "..ODDDDDDO..",
        "..OKWKWKKO..",
        "..ODDDDDDO..",
        "...OO..OO...",
        "...OO..OO...",
        "...OO..OO...",
    )

    val OPERATOR_FRAME_1 = listOf(
        "...OOOOOO...",
        "..OHHHHHHO..",
        "..OHSSSSHO..",
        "..OSSOOSSO..",
        "..OSSSSSSO..",
        "...OOOOOO...",
        "..OBBBBBBO..",
        ".OBBAOOABBO.",
        ".OSSBBBSSOO.",
        "..OKWKWKKO..",
        "..ODDDDDDO..",
        "..ODDDDDDO..",
        "..ODDDDDDO..",
        "...OO..OO...",
        "...OO..OO...",
        "...OO..OO...",
    )

    val TECH_ALLY_FRAME_0 = listOf(
        "...OOOOOO...",
        "..OHHHHHHO..",
        "..OHSSSSHO..",
        "..OSSOOSSO..",
        "..OSSSSSSO..",
        "...OOOOOO...",
        "..OAAAAAAO..",
        ".OABBBBBBAO.",
        ".OABBBBBBAO.",
        ".OSSBBBBSSO.",
        "..OO....OO..",
        "..OO....OO..",
        "...OO..OO...",
        "...OO..OO...",
        "...OO..OO...",
        "...OO..OO...",
    )

    val TECH_ALLY_FRAME_1 = listOf(
        "............",
        "...OOOOOO...",
        "..OHHHHHHO..",
        "..OHSSSSHO..",
        "..OSSOOSSO..",
        "..OSSSSSSO..",
        "...OOOOOO...",
        "..OAAAAAAO..",
        ".OABBBBBBAO.",
        ".OSSBBBBSSO.",
        "..OO....OO..",
        "..OO....OO..",
        "...OO..OO...",
        "...OO..OO...",
        "...OO..OO...",
        "...OO..OO...",
    )

    val MONITOR_FRAME_0 = listOf(
        "............",
        ".OOOOOOOOOO.",
        ".OMMMMMMMMO.",
        ".OMCCCCCCMO.",
        ".OMCGCCCMMO.",
        ".OMCGGGGCMO.",
        ".OMCCCCCCMO.",
        ".OMMMMMMMMO.",
        "..OOOOOOOO..",
        "....OOOO....",
        ".OOOOOOOOOO.",
        ".ODDDDDDDDO.",
        ".OKWKWKWKKO.",
        ".ODDDDDDDDO.",
        ".OD..OO..DO.",
        ".OO......OO.",
    )

    val MONITOR_FRAME_1 = listOf(
        "............",
        ".OOOOOOOOOO.",
        ".OMMMMMMMMO.",
        ".OMCCCCCCMO.",
        ".OMCGYYCMMO.",
        ".OMCCCCCCMO.",
        ".OMCGGGCCMO.",
        ".OMMMMMMMMO.",
        "..OOOOOOOO..",
        "....OOOO....",
        ".OOOOOOOOOO.",
        ".ODDDDDDDDO.",
        ".OKWKWKWKKO.",
        ".ODDDDDDDDO.",
        ".OD..OO..DO.",
        ".OO......OO.",
    )

    val SERVER_RACK_OK = listOf(
        ".OOOOOOOOOO.",
        ".OPPPPPPPPO.",
        ".OPKKKKKGPO.",
        ".OPKKKKKKPO.",
        ".OPKKKKGYPO.",
        ".OPKKKKKKPO.",
        ".OPKKKKKGPO.",
        ".OPKKKKKKPO.",
        ".OPKKKKGGPO.",
        ".OPKKKKKKPO.",
        ".OPKKKKKGPO.",
        ".OPPPPPPPPO.",
        ".OPKKKKKKPO.",
        ".OPPPPPPPPO.",
        "..OO....OO..",
        "..OO....OO..",
    )

    val SERVER_RACK_ALERT = listOf(
        ".OOOOOOOOOO.",
        ".OPPPPPPPPO.",
        ".OPKKKKKRPO.",
        ".OPKKKKKKPO.",
        ".OPKKKKRYPO.",
        ".OPKKKKKKPO.",
        ".OPKKKKKRPO.",
        ".OPKKKKKKPO.",
        ".OPKKKKGYPO.",
        ".OPKKKKKKPO.",
        ".OPKKKKKRPO.",
        ".OPPPPPPPPO.",
        ".OPKKKKKKPO.",
        ".OPPPPPPPPO.",
        "..OO....OO..",
        "..OO....OO..",
    )

    val PRINTER_IDLE = listOf(
        "............",
        "....OOOO....",
        "...OWWWWO...",
        "...OWWWWO...",
        ".OOOOOOOOOO.",
        ".OPPPPPPPPO.",
        ".OPPPPPGYYO.",
        ".OPKKKKKKPO.",
        ".OPPPPPPPPO.",
        "..OOOOOOOO..",
        "..OWWWWWWO..",
        "...OOOOOO...",
        "............",
        "............",
        "............",
        "............",
    )

    val PRINTER_JAM = listOf(
        "............",
        "....OOOO....",
        "...OWRWWO...",
        "...OWWWRO...",
        ".OOOOOOOOOO.",
        ".OPPPPPPPPO.",
        ".OPPPPPRYYO.",
        ".OPKKKKKKPO.",
        ".OPPPPPPPPO.",
        "..OOOOOOOO..",
        "..OWRWRWWO..",
        "...OOOOOO...",
        "............",
        "............",
        "............",
        "............",
    )

    val CACTUS_POT = listOf(
        ".....OO.....",
        "....OVVO....",
        ".OO.OVVO....",
        "OVVOOVVO.OO.",
        "OVVOOVVOOVVO",
        "OVVVVVVOOVVO",
        ".OOOOOVVVVO.",
        "....OVVOOOO.",
        "....OVVO....",
        "...OOOOOO...",
        "..OTTTTTTO..",
        "..OAAAAAOO..",
        "...OTTTTO...",
        "...OTTTTO...",
        "....OOOO....",
        "............",
    )

    val SWITCH_CORE_OK = listOf(
        "............",
        "............",
        ".OOOOOOOOOO.",
        ".OPPPPPPPPO.",
        ".OPGKGKGKPO.",
        ".OPPPPPPPPO.",
        ".OPGGGGGGPO.",
        ".OPKKKKKKPO.",
        ".OPPPPPPPPO.",
        ".OPGKYKGYPO.",
        ".OPPPPPPPPO.",
        "..OO....OO..",
        "..OO....OO..",
        "............",
        "............",
        "............",
    )

    val SWITCH_CORE_ALERT = listOf(
        "............",
        "............",
        ".OOOOOOOOOO.",
        ".OPPPPPPPPO.",
        ".OPRKRKRKPO.",
        ".OPPPPPPPPO.",
        ".OPRYRRYRPO.",
        ".OPKKKKKKPO.",
        ".OPPPPPPPPO.",
        ".OPRKYKRYPO.",
        ".OPPPPPPPPO.",
        "..OO....OO..",
        "..OO....OO..",
        "............",
        "............",
        "............",
    )

    val OFFICE_PLANT = listOf(
        "....OOOO....",
        "...OVVVVO...",
        "..OVVOVVVO..",
        ".OVVVVVVVVO.",
        ".OVVOVVOVVO.",
        "..OVVVVVVO..",
        "...OOOOOO...",
        "....OOOO....",
        "..OTTTTTTO..",
        "..OTAAAATO..",
        "..OTTTTTTO..",
        "...OTTTTO...",
        "...OTTTTO...",
        "....OOOO....",
        "............",
        "............",
    )

    val DUAL_WORKSTATION = listOf(
        "............",
        "OOOOOOOOOOOO",
        "OMCCCMOMCCCM",
        "OMCGCMOMCYCM",
        "OMCCCMOMCCCM",
        "OOOOOOOOOOOO",
        "..OO....OO..",
        "OOOOOOOOOOOO",
        "ODDDDDDDDDDO",
        "OKWKWKKWKWKO",
        "ODDDDDDDDDDO",
        "OD...OO...DO",
        "OO........OO",
        "............",
        "............",
        "............",
    )

    val allSprites: Map<String, List<String>> = mapOf(
        "operator_0" to OPERATOR_FRAME_0,
        "operator_1" to OPERATOR_FRAME_1,
        "ally_0" to TECH_ALLY_FRAME_0,
        "ally_1" to TECH_ALLY_FRAME_1,
        "monitor_0" to MONITOR_FRAME_0,
        "monitor_1" to MONITOR_FRAME_1,
        "rack_ok" to SERVER_RACK_OK,
        "rack_alert" to SERVER_RACK_ALERT,
        "printer_idle" to PRINTER_IDLE,
        "printer_jam" to PRINTER_JAM,
        "cactus_pot" to CACTUS_POT,
        "switch_ok" to SWITCH_CORE_OK,
        "switch_alert" to SWITCH_CORE_ALERT,
        "office_plant" to OFFICE_PLANT,
        "dual_desk" to DUAL_WORKSTATION,
    )

    fun buildPaletteMap(
        colors: OfficePixelColors,
        skin: Color,
        attire: Color,
        accent: Color,
    ): Map<Char, Color> = mapOf(
        'O' to colors.outline,
        'H' to colors.hairDark,
        'S' to skin,
        'B' to attire,
        'A' to accent,
        'D' to colors.deskWood,
        'M' to colors.monitorShell,
        'C' to colors.monitorScreen,
        'G' to colors.phosphorOk,
        'Y' to colors.phosphorWarn,
        'R' to colors.phosphorAlert,
        'P' to colors.rackMetal,
        'K' to colors.rackSlot,
        'W' to colors.paperWhite,
        'V' to colors.cactusGreen,
        'T' to colors.potTerracotta,
    )

    fun renderBitmap(
        grid: List<String>,
        colorMap: Map<Char, Color>,
    ): ImageBitmap {
        val h = grid.size
        val w = grid.firstOrNull()?.length ?: SPRITE_WIDTH
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val row = grid[y]
            for (x in 0 until w) {
                val ch = row.getOrElse(x) { '.' }
                pixels[y * w + x] = colorMap[ch]?.toArgb() ?: 0
            }
        }
        val androidBitmap = android.graphics.Bitmap.createBitmap(
            pixels,
            w,
            h,
            android.graphics.Bitmap.Config.ARGB_8888,
        )
        return androidBitmap.asImageBitmap()
    }
}

internal fun DrawScope.drawCrispSprite(
    bitmap: ImageBitmap,
    topLeftPx: Offset,
    pixelScale: Int,
    alpha: Float = 1f,
) {
    val dstW = bitmap.width * pixelScale
    val dstH = bitmap.height * pixelScale
    drawImage(
        image = bitmap,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(bitmap.width, bitmap.height),
        dstOffset = IntOffset(topLeftPx.x.toInt(), topLeftPx.y.toInt()),
        dstSize = IntSize(dstW, dstH),
        alpha = alpha,
        filterQuality = FilterQuality.None,
    )
}
