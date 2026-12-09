package com.deathvalleyos.game.world

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.HistoryMark
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.sim.WorldViewState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

/**
 * Equal 2D Isometric Compose Canvas world renderer (Section 13 & D6b).
 * Renders the exact same 3-state meter embodiments, chapter architecture, and persistent history marks as the 3D GLES scene.
 */
@Composable
fun World2DCanvas(
    world: WorldViewState,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val cashFill by animateFloatAsState(
        targetValue = when (world.cashTier) {
            MeterTier.HEALTHY -> 1.0f
            MeterTier.WARNING -> 0.55f
            MeterTier.DANGER -> 0.22f
        },
        animationSpec = tween(if (reducedMotion) 0 else 280),
        label = "cashFill",
    )
    val towerTilt by animateFloatAsState(
        targetValue = when (world.marketTier) {
            MeterTier.HEALTHY -> 0f
            MeterTier.WARNING -> 5f
            MeterTier.DANGER -> 12f
        },
        animationSpec = tween(if (reducedMotion) 0 else 280),
        label = "towerTilt",
    )

    val cashColor = tierColor(world.cashTier, palette.teal, palette.amber, palette.terracotta)
    val marketColor = tierColor(world.marketTier, palette.teal, palette.amber, palette.terracotta)
    val founderColor = tierColor(world.founderTier, palette.teal, palette.amber, palette.terracotta)

    val a11ySummary = "مشهد ${world.chapter.titleAr} ثنائي الأبعاد: السيولة ${tierWord(world.cashTier)}، السوق ${tierWord(world.marketTier)}، ثبات المؤسس ${tierWord(world.founderTier)}"

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = a11ySummary },
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.58f
        val rx = when (world.chapter) {
            Chapter.GARAGE -> w * 0.38f
            Chapter.VALLEY -> w * 0.42f
            Chapter.OPEN_DESERT -> w * 0.45f
            Chapter.LEGACY -> w * 0.44f
        }
        val ry = h * 0.26f

        val office = world.officeCustomization
        val founderCustom = world.founderCustomization
        val installedUpgrades = office.installedUpgrades
        val themeFloor = Color(office.theme.floorHex)
        val themeWall = Color(office.theme.wallHex)
        val themeAccent = Color(office.theme.accentHex)

        val floorTint = when (world.chapter) {
            Chapter.GARAGE -> themeFloor
            Chapter.VALLEY -> themeFloor.copy(alpha = 0.92f)
            Chapter.OPEN_DESERT -> Color(
                red = (themeFloor.red * 0.8f + palette.amber.red * 0.2f),
                green = (themeFloor.green * 0.8f + palette.amber.green * 0.2f),
                blue = (themeFloor.blue * 0.8f + palette.amber.blue * 0.2f),
                alpha = 0.95f,
            )
            Chapter.LEGACY -> Color(
                red = (themeFloor.red * 0.82f + palette.teal.red * 0.18f),
                green = (themeFloor.green * 0.82f + palette.teal.green * 0.18f),
                blue = (themeFloor.blue * 0.82f + palette.teal.blue * 0.18f),
                alpha = 0.98f,
            )
        }
        val wallTint = when (world.chapter) {
            Chapter.GARAGE -> themeWall
            Chapter.VALLEY -> themeWall.copy(alpha = 0.92f)
            Chapter.OPEN_DESERT -> themeWall.copy(alpha = 0.85f)
            Chapter.LEGACY -> themeWall
        }

        // Isometric floor diamond
        val floorPath = Path().apply {
            moveTo(cx, cy - ry)
            lineTo(cx + rx, cy)
            lineTo(cx, cy + ry)
            lineTo(cx - rx, cy)
            close()
        }
        drawPath(floorPath, color = floorTint)
        drawPath(floorPath, color = palette.hairline, style = Stroke(width = 2f))

        // Left & Right back walls (lower open horizon in OPEN_DESERT)
        val wallHeight = if (world.chapter == Chapter.OPEN_DESERT) h * 0.20f else h * 0.34f
        val leftWall = Path().apply {
            moveTo(cx - rx, cy)
            lineTo(cx, cy - ry)
            lineTo(cx, cy - ry - wallHeight)
            lineTo(cx - rx, cy - wallHeight)
            close()
        }
        val rightWall = Path().apply {
            moveTo(cx, cy - ry)
            lineTo(cx + rx, cy)
            lineTo(cx + rx, cy - wallHeight)
            lineTo(cx, cy - ry - wallHeight)
            close()
        }
        drawPath(leftWall, color = wallTint)
        drawPath(rightWall, color = wallTint.copy(alpha = 0.85f))
        drawPath(leftWall, color = palette.hairline, style = Stroke(width = 1.5f))
        drawPath(rightWall, color = palette.hairline, style = Stroke(width = 1.5f))

        // Chapter-specific architectural features
        when (world.chapter) {
            Chapter.GARAGE -> Unit
            Chapter.VALLEY -> {
                // Slate glass partition & rival tower silhouette
                drawIsoBox(
                    centerX = cx - rx * 0.62f,
                    baseY = cy - ry * 0.55f - wallHeight * 0.25f,
                    width = w * 0.08f,
                    height = h * 0.28f,
                    topColor = palette.terracotta.copy(alpha = 0.7f),
                    sideColor = palette.terracotta.copy(alpha = 0.45f),
                    strokeColor = palette.inkMuted,
                )
                drawIsoBox(
                    centerX = cx + rx * 0.18f,
                    baseY = cy - ry * 0.62f,
                    width = w * 0.16f,
                    height = h * 0.20f,
                    topColor = palette.primary.copy(alpha = 0.45f),
                    sideColor = palette.primary.copy(alpha = 0.25f),
                    strokeColor = palette.hairline,
                )
            }
            Chapter.OPEN_DESERT -> {
                // Solar array & comms mast
                drawIsoBox(
                    centerX = cx - rx * 0.52f,
                    baseY = cy - ry * 0.35f,
                    width = w * 0.03f,
                    height = h * 0.32f,
                    topColor = palette.amber,
                    sideColor = palette.amber.copy(alpha = 0.75f),
                    strokeColor = palette.ink,
                )
                drawIsoBox(
                    centerX = cx - rx * 0.38f,
                    baseY = cy - ry * 0.55f,
                    width = w * 0.10f,
                    height = h * 0.09f,
                    topColor = palette.teal,
                    sideColor = palette.teal.copy(alpha = 0.75f),
                    strokeColor = palette.ink,
                )
            }
            Chapter.LEGACY -> {
                // Colonnade pillars & emerald-teal archive monument
                drawIsoBox(
                    centerX = cx - rx * 0.68f,
                    baseY = cy - ry * 0.20f,
                    width = w * 0.045f,
                    height = h * 0.32f,
                    topColor = palette.surface,
                    sideColor = palette.surfaceVariant,
                    strokeColor = palette.ink,
                )
                drawIsoBox(
                    centerX = cx + rx * 0.68f,
                    baseY = cy - ry * 0.20f,
                    width = w * 0.045f,
                    height = h * 0.32f,
                    topColor = palette.surface,
                    sideColor = palette.surfaceVariant,
                    strokeColor = palette.ink,
                )
                drawIsoBox(
                    centerX = cx,
                    baseY = cy - ry * 0.58f,
                    width = w * 0.11f,
                    height = h * 0.24f,
                    topColor = palette.teal,
                    sideColor = palette.teal.copy(alpha = 0.8f),
                    strokeColor = palette.ink,
                )
            }
        }

        // History Mark 1: Rival Billboard visible in back-left window
        if (HistoryMark.RIVAL_BILLBOARD in world.historyMarks) {
            drawIsoBox(
                centerX = cx - rx * 0.45f,
                baseY = cy - ry * 0.72f - wallHeight * 0.35f,
                width = w * 0.14f,
                height = h * 0.14f,
                topColor = palette.terracotta,
                sideColor = palette.terracotta.copy(alpha = 0.75f),
                strokeColor = palette.ink,
            )
        }

        // History Mark 2: Framed Milestone on right wall
        if (HistoryMark.FRAMED_MILESTONE in world.historyMarks) {
            drawIsoBox(
                centerX = cx + rx * 0.42f,
                baseY = cy - ry * 0.55f - wallHeight * 0.35f,
                width = w * 0.11f,
                height = h * 0.12f,
                topColor = palette.amber,
                sideColor = palette.surface,
                strokeColor = palette.ink,
            )
        }

        // Embodiment 1: Cash Vault Plinth (left foreground)
        val maxCashH = h * 0.25f
        drawIsoBox(
            centerX = cx - rx * 0.46f,
            baseY = cy + ry * 0.15f,
            width = w * 0.11f,
            height = (maxCashH * cashFill).coerceAtLeast(14f),
            topColor = cashColor,
            sideColor = cashColor.copy(alpha = 0.75f),
            strokeColor = palette.ink,
        )

        // Embodiment 2: Market / Server Tower (right foreground, tilts with tech debt)
        drawIsoBox(
            centerX = (cx + rx * 0.46f) + towerTilt,
            baseY = cy + ry * 0.14f,
            width = w * 0.11f,
            height = h * 0.24f,
            topColor = marketColor,
            sideColor = marketColor.copy(alpha = 0.78f),
            strokeColor = palette.ink,
        )

        // History Mark 3: Server Patch unit beside Market Tower
        if (HistoryMark.SERVER_PATCH in world.historyMarks) {
            drawIsoBox(
                centerX = cx + rx * 0.25f,
                baseY = cy + ry * 0.28f,
                width = w * 0.06f,
                height = h * 0.11f,
                topColor = palette.teal,
                sideColor = palette.teal.copy(alpha = 0.7f),
                strokeColor = palette.ink,
            )
        }

        // Installed HQ upgrades (Solar Microgrid, Trophy Gallery, R&D Lab, Executive Lounge, Hologram Warroom, Legacy Monument)
        if ("upgrade_solar_microgrid" in installedUpgrades) {
            drawIsoBox(
                centerX = cx - rx * 0.34f,
                baseY = cy - ry * 0.56f - wallHeight * 0.32f,
                width = w * 0.12f,
                height = h * 0.08f,
                topColor = Color(0xFF1F4E79),
                sideColor = Color(0xFF153554),
                strokeColor = palette.goldGlow,
            )
        }
        if ("upgrade_trophy_gallery" in installedUpgrades) {
            drawIsoBox(
                centerX = cx + rx * 0.44f,
                baseY = cy - ry * 0.48f - wallHeight * 0.28f,
                width = w * 0.11f,
                height = h * 0.10f,
                topColor = palette.goldGlow,
                sideColor = palette.steelHeader,
                strokeColor = palette.goldTrim,
            )
        }
        if ("upgrade_rnd_lab" in installedUpgrades) {
            drawIsoBox(
                centerX = cx + rx * 0.28f,
                baseY = cy + ry * 0.16f,
                width = w * 0.08f,
                height = h * 0.18f,
                topColor = palette.teal,
                sideColor = palette.steelHeader,
                strokeColor = palette.goldTrim,
            )
        }
        if ("upgrade_executive_lounge" in installedUpgrades) {
            drawIsoBox(
                centerX = cx - rx * 0.30f,
                baseY = cy + ry * 0.22f,
                width = w * 0.10f,
                height = h * 0.09f,
                topColor = themeAccent,
                sideColor = palette.surface,
                strokeColor = palette.ink,
            )
        }
        if ("upgrade_hologram_warroom" in installedUpgrades) {
            drawIsoBox(
                centerX = cx + rx * 0.16f,
                baseY = cy + ry * 0.30f,
                width = w * 0.09f,
                height = h * 0.08f,
                topColor = palette.teal,
                sideColor = palette.steelHeader,
                strokeColor = palette.goldGlow,
            )
        }
        if ("upgrade_legacy_monument" in installedUpgrades) {
            drawIsoBox(
                centerX = cx,
                baseY = cy - ry * 0.50f,
                width = w * 0.06f,
                height = h * 0.22f,
                topColor = palette.goldGlow,
                sideColor = palette.goldTrim,
                strokeColor = palette.ink,
            )
        }

        // Center Founder Desk (upgraded frame if ergonomic desks installed)
        val ergonomic = "upgrade_ergonomic_desks" in installedUpgrades
        drawIsoBox(
            centerX = cx,
            baseY = cy + ry * 0.08f,
            width = if (ergonomic) w * 0.24f else w * 0.22f,
            height = if (ergonomic) h * 0.11f else h * 0.10f,
            topColor = if (ergonomic) themeAccent.copy(alpha = 0.85f) else palette.surfaceVariant,
            sideColor = palette.hairline,
            strokeColor = palette.ink,
        )

        // Embodiment 3: Customized Founder Silhouette & Posture (center behind desk)
        val slumpOffset = when (world.founderTier) {
            MeterTier.HEALTHY -> 0f
            MeterTier.WARNING -> h * 0.025f
            MeterTier.DANGER -> h * 0.055f
        }
        val fHeadColor = if (world.founderTier == MeterTier.DANGER) founderColor else Color(founderCustom.skinTone.skinHex)
        val fBodyColor = if (world.founderTier == MeterTier.DANGER) founderColor.copy(alpha = 0.88f) else Color(founderCustom.attire.primaryHex)
        drawCircle(
            color = Color(founderCustom.aura.ringHex).copy(alpha = 0.32f),
            radius = w * 0.056f,
            center = Offset(cx, cy - h * 0.09f + slumpOffset),
        )
        drawCircle(
            color = fHeadColor,
            radius = w * 0.042f,
            center = Offset(cx, cy - h * 0.13f + slumpOffset),
        )
        drawRoundRect(
            color = fBodyColor,
            topLeft = Offset(cx - w * 0.045f, cy - h * 0.08f + slumpOffset),
            size = Size(w * 0.09f, h * 0.11f),
            cornerRadius = CornerRadius(8f, 8f),
        )

        // Active Employees beside desk
        repeat(world.employeeCount.coerceAtMost(3)) { idx ->
            val ex = cx - w * 0.14f - (idx * w * 0.07f)
            val ey = cy - h * 0.03f + (idx * h * 0.04f)
            drawCircle(color = palette.primary, radius = w * 0.026f, center = Offset(ex, ey))
        }

        // History Mark 4: Empty Chair
        if (HistoryMark.EMPTY_CHAIR in world.historyMarks) {
            drawIsoBox(
                centerX = cx + rx * 0.18f,
                baseY = cy + ry * 0.42f,
                width = w * 0.07f,
                height = h * 0.06f,
                topColor = palette.inkMuted.copy(alpha = 0.5f),
                sideColor = palette.inkMuted.copy(alpha = 0.35f),
                strokeColor = palette.inkMuted,
            )
        }

        // History Mark 5: Coffee Clutter on desk
        if (HistoryMark.COFFEE_CLUTTER in world.historyMarks) {
            repeat(3) { i ->
                drawCircle(
                    color = palette.terracotta,
                    radius = 5f,
                    center = Offset(cx - w * 0.05f + i * 11f, cy - h * 0.01f),
                )
            }
        }

        // Chapter-specific dynamic lighting cone across 2D viewport
        val lightProfile = com.deathvalleyos.game.sim.CustomizationData.lightingProfileFor(world.chapter, office.lightingPreset)
        val beamPath = Path().apply {
            moveTo(cx - w * 0.12f, 0f)
            lineTo(cx + w * 0.12f, 0f)
            lineTo(cx + rx * 0.45f, cy + ry * 0.45f)
            lineTo(cx - rx * 0.45f, cy + ry * 0.45f)
            close()
        }
        drawPath(
            path = beamPath,
            color = Color(lightProfile.primaryBeamHex).copy(alpha = lightProfile.beamOpacity * 0.48f),
        )
    }
}

private fun DrawScope.drawIsoBox(
    centerX: Float,
    baseY: Float,
    width: Float,
    height: Float,
    topColor: Color,
    sideColor: Color,
    strokeColor: Color,
) {
    val halfW = width * 0.5f
    val depth = width * 0.34f
    val topY = baseY - height

    val front = Path().apply {
        moveTo(centerX - halfW, topY)
        lineTo(centerX + halfW, topY)
        lineTo(centerX + halfW, baseY)
        lineTo(centerX - halfW, baseY)
        close()
    }
    val top = Path().apply {
        moveTo(centerX - halfW, topY)
        lineTo(centerX, topY - depth)
        lineTo(centerX + halfW, topY)
        lineTo(centerX, topY + depth * 0.6f)
        close()
    }
    drawPath(front, color = sideColor)
    drawPath(top, color = topColor)
    drawPath(front, color = strokeColor, style = Stroke(width = 1.4f))
    drawPath(top, color = strokeColor, style = Stroke(width = 1.4f))
}

private fun tierColor(tier: MeterTier, healthy: Color, warning: Color, danger: Color): Color =
    when (tier) {
        MeterTier.HEALTHY -> healthy
        MeterTier.WARNING -> warning
        MeterTier.DANGER -> danger
    }

private fun tierWord(tier: MeterTier): String = when (tier) {
    MeterTier.HEALTHY -> "مستقر"
    MeterTier.WARNING -> "حرج"
    MeterTier.DANGER -> "خطر"
}
