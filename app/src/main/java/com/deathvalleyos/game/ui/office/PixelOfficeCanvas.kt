package com.deathvalleyos.game.ui.office

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.DeviceKind
import com.deathvalleyos.game.sim.FounderCustomization
import com.deathvalleyos.game.sim.HistoryMark
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.ui.theme.ThemeMode
import kotlinx.coroutines.delay

/**
 * Multi-room Corporate IT HQ & NOC Server-Room pixel-art floor canvas.
 * Supports direct room-bay touch hitboxes, moving active employee sprites assigned per room,
 * pulsing cascading-fault fiber conduit, and 4-frame idle animation frozen cleanly when reducedMotion is enabled.
 */
@Composable
fun PixelOfficeCanvas(
    runState: RunState,
    themeMode: ThemeMode,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    previewChapter: Chapter? = null,
    highlightedZoneId: String? = null,
    onZoneClick: ((String) -> Unit)? = null,
) {
    val activeChapter = previewChapter ?: runState.chapter
    val room = remember(activeChapter) { OfficeFloorData.roomForChapter(activeChapter) }
    val world = remember(runState) { runState.toWorldViewState() }
    val colors = remember(themeMode) { PixelPalette.resolve(themeMode) }

    var animFrame by remember(reducedMotion) { mutableIntStateOf(0) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            animFrame = 0
        } else {
            while (true) {
                delay(420L)
                animFrame = (animFrame + 1) % 4
            }
        }
    }

    val founder = runState.founderCustomization
    val office = runState.officeCustomization
    val skinColor = Color(founder.skinTone.skinHex)
    val attireColor = Color(founder.attire.primaryHex)
    val accentColor = Color(office.theme.accentHex)

    val spriteBitmaps = remember(colors, skinColor, attireColor, accentColor) {
        val map = OfficeSprites.buildPaletteMap(
            colors = colors,
            skin = skinColor,
            attire = attireColor,
            accent = accentColor,
        )
        OfficeSprites.allSprites.mapValues { (_, grid) -> OfficeSprites.renderBitmap(grid, map) }
    }

    val activeDeviceKind = runState.activeShift?.activeTicket?.deviceKind
    val cascadingActive = runState.activeShift?.cascadingOutageActive == true
    val printerAlert = activeDeviceKind == DeviceKind.PRINTER ||
        (runState.activeShift?.activeDevice?.printJobs?.isNotEmpty() == true)
    val rackAlert = activeDeviceKind in listOf(DeviceKind.MAIL_SERVER, DeviceKind.FILE_SERVER, DeviceKind.IDENTITY_NODE) ||
        cascadingActive ||
        world.marketTier == MeterTier.DANGER ||
        runState.techDebt >= 58

    val activeZoneId = highlightedZoneId ?: activeDeviceKind?.let(OfficeFloorData::zoneIdForDevice)
    val activeStaff = runState.activeEmployees()
    val a11ySummary = "مقر الشركة متعدد الغرف لـ ${activeChapter.titleAr}: ${room.titleAr}، طاقم ${activeStaff.size}"

    val tapModifier = if (onZoneClick != null) {
        Modifier.pointerInput(onZoneClick) {
            detectTapGestures { offset ->
                val w = size.width.toFloat().coerceAtLeast(1f)
                val h = size.height.toFloat().coerceAtLeast(1f)
                val div1X = w * 0.24f
                val div2X = w * 0.56f
                val div3X = w * 0.78f
                val zoneId = when {
                    offset.x < div1X -> "zone_reception"
                    offset.x < div2X -> "zone_helpdesk"
                    offset.x < div3X -> if (offset.y < h * 0.62f) "zone_engineering" else "zone_finance_hr"
                    else -> "zone_noc_servers"
                }
                onZoneClick(zoneId)
            }
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(tapModifier)
            .testTag("pixel_office_canvas")
            .semantics { contentDescription = a11ySummary },
    ) {
        val w = size.width
        val h = size.height
        val px = (w / 180f).toInt().coerceIn(2, 6)
        val wallBottom = (h * 0.36f).toInt().toFloat()

        // 1. Back architectural header wall + cyber trim strip
        drawRect(color = colors.wallMid, topLeft = Offset.Zero, size = Size(w, wallBottom))
        drawRect(color = colors.wallDark, topLeft = Offset.Zero, size = Size(w, (px * 2).toFloat()))
        drawRect(
            color = colors.trim.copy(alpha = 0.72f),
            topLeft = Offset(0f, wallBottom - px),
            size = Size(w, (px * 2).toFloat()),
        )

        // 2. Clean tiled multi-room floor across 4 corporate bays
        val tileSize = (px * 8).toFloat()
        val floorStartY = wallBottom + px
        var rowIdx = 0
        var fy = floorStartY
        while (fy < h) {
            var colIdx = 0
            var fx = 0f
            while (fx < w) {
                val tileColor = if ((rowIdx + colIdx) % 2 == 0) colors.floorA else colors.floorB
                drawRect(
                    color = tileColor,
                    topLeft = Offset(fx, fy),
                    size = Size(tileSize, tileSize),
                )
                fx += tileSize
                colIdx++
            }
            fy += tileSize
            rowIdx++
        }

        // 3. Multi-room bay dividers (Reception | Helpdesk | Engineering/Finance | Server Vault)
        val div1X = w * 0.24f
        val div2X = w * 0.56f
        val div3X = w * 0.78f
        val dividerXs = listOf(div1X, div2X, div3X)
        dividerXs.forEach { dx ->
            drawRect(
                color = colors.wallDark.copy(alpha = 0.85f),
                topLeft = Offset(dx, wallBottom - px),
                size = Size(px * 1.5f, (h - wallBottom) * 0.68f),
            )
            drawRect(
                color = colors.trim.copy(alpha = 0.55f),
                topLeft = Offset(dx, wallBottom),
                size = Size(px.toFloat(), (h - wallBottom) * 0.65f),
            )
        }

        // Highlight active or selected bay overlay
        val bayRanges = mapOf(
            "zone_reception" to Pair(0f, div1X),
            "zone_helpdesk" to Pair(div1X, div2X),
            "zone_finance_hr" to Pair(div2X, div3X),
            "zone_engineering" to Pair(div2X, div3X),
            "zone_noc_servers" to Pair(div3X, w),
        )
        bayRanges[activeZoneId]?.let { (startX, endX) ->
            val alertGlow = if (rackAlert || printerAlert) colors.phosphorAlert else colors.trim
            drawRect(
                color = alertGlow.copy(alpha = if (animFrame % 2 == 0) 0.16f else 0.08f),
                topLeft = Offset(startX, floorStartY),
                size = Size((endX - startX).coerceAtLeast(1f), h - floorStartY),
            )
        }

        // 4. Live fiber-optic floor bus connecting NOC Server Room to every corporate bay
        val busY = (h - px * 4f).coerceAtLeast(floorStartY + px * 2)
        val nocSwitchX = w * 0.88f
        val leftBayX = w * 0.10f
        val busColor = when {
            cascadingActive -> if (animFrame % 2 == 0) colors.phosphorAlert else colors.phosphorWarn
            rackAlert -> if (animFrame % 2 == 0) colors.phosphorAlert else colors.phosphorWarn
            runState.techDebt >= 42 -> colors.phosphorWarn
            else -> colors.phosphorOk
        }
        drawRect(
            color = busColor.copy(alpha = 0.72f),
            topLeft = Offset(leftBayX, busY),
            size = Size((nocSwitchX - leftBayX).coerceAtLeast(1f), (px * 1.5f)),
        )
        // Cascading pulse packet travelling along fiber bus when upstream outage is active
        if (cascadingActive) {
            val segCount = 5
            val packetFrac = (animFrame % segCount) / segCount.toFloat()
            val packetX = nocSwitchX - packetFrac * (nocSwitchX - leftBayX)
            drawRect(
                color = colors.phosphorAlert,
                topLeft = Offset((packetX - px * 2f).coerceIn(leftBayX, nocSwitchX), busY - px * 0.5f),
                size = Size(px * 4f, px * 2.5f),
            )
        }
        // Fiber junction nodes per bay
        listOf(w * 0.12f, w * 0.40f, w * 0.67f, w * 0.88f).forEachIndexed { idx, nx ->
            val nodeColor = when {
                idx == 0 && printerAlert -> colors.phosphorWarn
                idx == 3 && (rackAlert || cascadingActive) -> colors.phosphorAlert
                else -> colors.trim
            }
            drawRect(
                color = nodeColor,
                topLeft = Offset(nx - px, busY - px * 0.75f),
                size = Size(px * 2.5f, px * 2.5f),
            )
        }

        // 5. HQ Glass Window + SOC Status Board on Back Wall
        val winW = px * 16f
        val winH = (wallBottom - px * 5).coerceAtLeast(px * 7f)
        val winX = w * 0.28f
        val winY = px * 2.5f
        drawRect(color = colors.outline, topLeft = Offset(winX - px, winY - px), size = Size(winW + px * 2, winH + px * 2))
        drawRect(color = colors.windowSky, topLeft = Offset(winX, winY), size = Size(winW, winH))
        drawRect(color = colors.trim.copy(alpha = 0.65f), topLeft = Offset(winX + winW * 0.5f, winY), size = Size(px.toFloat(), winH))
        if ("upgrade_solar_microgrid" in office.installedUpgrades) {
            drawRect(color = colors.phosphorOk, topLeft = Offset(winX + px * 2f, winY + px * 2f), size = Size(px * 3.5f, px * 2.5f))
        }

        // SOC telemetry wall monitor (shows green/amber/red pulse)
        val socX = w * 0.48f
        drawRect(color = colors.outline, topLeft = Offset(socX, px * 2.5f), size = Size(px * 12f, px * 7f))
        drawRect(color = colors.monitorScreen, topLeft = Offset(socX + px, px * 3.5f), size = Size(px * 10f, px * 5f))
        drawRect(
            color = if (rackAlert || cascadingActive) colors.phosphorAlert else colors.phosphorOk,
            topLeft = Offset(socX + px * 2f, px * 4.5f),
            size = Size(px * if (animFrame % 2 == 0) 6f else 8f, px * 1.5f),
        )

        if (HistoryMark.FRAMED_MILESTONE in runState.historyMarks || "upgrade_trophy_gallery" in office.installedUpgrades) {
            drawRect(color = colors.phosphorWarn, topLeft = Offset(w * 0.63f, px * 3f), size = Size(px * 6f, px * 5f))
        }
        if (HistoryMark.RIVAL_BILLBOARD in runState.historyMarks) {
            drawRect(color = colors.phosphorAlert, topLeft = Offset(w * 0.05f, px * 3f), size = Size(px * 6f, px * 4.5f))
        }

        val spriteW = OfficeSprites.SPRITE_WIDTH * px
        val spriteH = OfficeSprites.SPRITE_HEIGHT * px
        val wallLineY = (wallBottom - px * 2).coerceAtLeast(px * 4f)
        val stationY = (h * 0.40f).coerceIn(floorStartY - px, (h - spriteH - px * 2).coerceAtLeast(floorStartY))

        // Bay 1 (Left): Reception, Office Plant & Shared Print Hub
        spriteBitmaps["office_plant"]?.let { bmp ->
            drawCrispSprite(bmp, Offset(w * 0.03f, wallLineY - spriteH * 0.15f), px)
        }
        val printerKey = if (printerAlert) "printer_jam" else "printer_idle"
        spriteBitmaps[printerKey]?.let { bmp ->
            drawCrispSprite(bmp, Offset(w * 0.12f, stationY + px), px)
        }

        // Bay 2 (Center-Left): Helpdesk Operator + Dual-Monitor Desk
        val deskX = (w * 0.31f).coerceIn(div1X + px, (div2X - spriteW * 1.8f).coerceAtLeast(div1X + px))
        val monitorKey = if (animFrame % 2 == 0) "monitor_0" else "monitor_1"
        spriteBitmaps[monitorKey]?.let { bmp ->
            drawCrispSprite(bmp, Offset(deskX + spriteW * 0.72f, stationY), px)
        }
        val operatorKey = if (animFrame % 2 == 0) "operator_0" else "operator_1"
        spriteBitmaps[operatorKey]?.let { bmp ->
            drawCrispSprite(bmp, Offset(deskX, stationY + px * 2), px)
        }

        // Bay 3 (Center-Right): Finance / Engineering Bay (unlocked visually by Chapter/Team)
        val financeUnlocked = activeChapter.ordinal >= Chapter.VALLEY.ordinal || activeStaff.size >= 2
        spriteBitmaps["dual_desk"]?.let { bmp ->
            drawCrispSprite(
                bmp,
                Offset(div2X + px * 2f, stationY),
                px,
                alpha = if (financeUnlocked) 1f else 0.35f,
            )
        }

        // Render active employees assigned to their respective HQ bays with pixel patrol motion
        val stepPx = when (animFrame) {
            1 -> px.toFloat()
            2 -> (px * 2).toFloat()
            3 -> px.toFloat()
            else -> 0f
        }
        activeStaff.groupBy { it.assignedRoomId }.forEach { (roomId, staffInRoom) ->
            val range = bayRanges[roomId] ?: Pair(div1X, div2X)
            val maxSlotX = (range.second - spriteW - px).coerceAtLeast(range.first + px)
            staffInRoom.take(2).forEachIndexed { idx, emp ->
                val allyKey = if ((animFrame + idx) % 2 == 0) "ally_0" else "ally_1"
                val allyBmp = spriteBitmaps[allyKey] ?: return@forEachIndexed
                val patrolOffset = if (idx % 2 == 0) stepPx else ((px * 2f) - stepPx)
                val baseX = (range.first + px * 2f + idx * (spriteW + px * 0.5f) + patrolOffset)
                    .coerceIn(range.first + px, maxSlotX)
                val baseY = (stationY + px * (2 + idx)).coerceAtMost((h - spriteH - px * 2f).coerceAtLeast(floorStartY))
                drawCrispSprite(allyBmp, Offset(baseX, baseY), px)
            }
        }

        // Bay 4 (Right): NOC Server Room & Core Switch
        val switchKey = if (rackAlert) "switch_alert" else "switch_ok"
        spriteBitmaps[switchKey]?.let { bmp ->
            drawCrispSprite(bmp, Offset(div3X + px * 2f, wallLineY - spriteH * 0.1f), px)
        }
        val rackCount = room.serverRacks.coerceIn(1, 2)
        repeat(rackCount) { idx ->
            val rackKey = if (rackAlert && idx == 0) "rack_alert" else "rack_ok"
            val rackBmp = spriteBitmaps[rackKey] ?: return@repeat
            val rx = (w - (idx + 1) * (spriteW + px * 1.5f) - px * 2f).coerceAtLeast(div3X + px)
            drawCrispSprite(rackBmp, Offset(rx, stationY), px)
        }

        // History marks
        if (HistoryMark.COFFEE_CLUTTER in runState.historyMarks) {
            repeat(3) { cup ->
                drawRect(
                    color = colors.paperWhite,
                    topLeft = Offset(deskX + px * 2f + cup * (px * 2.5f), stationY + spriteH - px * 2),
                    size = Size(px * 2f, px * 2f),
                )
            }
        }
        if (HistoryMark.EMPTY_CHAIR in runState.historyMarks) {
            drawRect(
                color = colors.deskShadow,
                topLeft = Offset(div2X + px * 3f, stationY + spriteH * 0.55f),
                size = Size(px * 5f, px * 4f),
            )
        }
    }
}

/**
 * Crisp 12x16 pixel-art founder portrait.
 */
@Composable
fun PixelFounderPortraitCanvas(
    customization: FounderCustomization,
    tier: MeterTier,
    modifier: Modifier = Modifier,
    colorFilter: ColorFilter? = null,
) {
    val skin = Color(customization.skinTone.skinHex)
    val attire = Color(customization.attire.primaryHex)
    val accent = Color(customization.aura.ringHex)

    val bitmap = remember(skin, attire, accent, tier) {
        val baseColors = PixelPalette.charcoal
        val tierAccent = when (tier) {
            MeterTier.HEALTHY -> baseColors.phosphorOk
            MeterTier.WARNING -> baseColors.phosphorWarn
            MeterTier.DANGER -> baseColors.phosphorAlert
        }
        val map = OfficeSprites.buildPaletteMap(
            colors = baseColors,
            skin = skin,
            attire = attire,
            accent = tierAccent,
        )
        OfficeSprites.renderBitmap(OfficeSprites.OPERATOR_FRAME_0, map)
    }

    Canvas(
        modifier = modifier.semantics {
            contentDescription = "${customization.displayNameAr} (${customization.trait.labelAr})"
        },
    ) {
        drawRect(color = accent.copy(alpha = 0.25f))
        val scale = (minOf(size.width / bitmap.width, size.height / bitmap.height)).toInt().coerceAtLeast(1)
        val drawW = bitmap.width * scale
        val drawH = bitmap.height * scale
        val offX = ((size.width - drawW) * 0.5f).toInt()
        val offY = ((size.height - drawH) * 0.5f).toInt()
        drawImage(
            image = bitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(bitmap.width, bitmap.height),
            dstOffset = IntOffset(offX, offY),
            dstSize = IntSize(drawW, drawH),
            colorFilter = colorFilter,
            filterQuality = FilterQuality.None,
        )
    }
}
