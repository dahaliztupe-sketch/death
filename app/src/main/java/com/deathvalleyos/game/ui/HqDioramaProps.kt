package com.deathvalleyos.game.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.FounderCustomization
import com.deathvalleyos.game.sim.OfficeDecorStyle
import com.deathvalleyos.game.ui.theme.DvosPalette

internal fun DrawScope.drawHqDecorFloorAccent(
    decorStyle: OfficeDecorStyle,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    w: Float,
    accentBase: Color,
    secondaryGlow: Color,
    palette: DvosPalette,
) {
    when (decorStyle) {
        OfficeDecorStyle.CLASSIC_HERITAGE -> {
            val rug = Path().apply {
                moveTo(cx, cy - ry * 0.48f)
                lineTo(cx + rx * 0.48f, cy)
                lineTo(cx, cy + ry * 0.48f)
                lineTo(cx - rx * 0.48f, cy)
                close()
            }
            drawPath(rug, color = accentBase.copy(alpha = 0.22f))
            drawPath(rug, color = accentBase.copy(alpha = 0.72f), style = Stroke(width = 1.6f))
        }
        OfficeDecorStyle.TECH_MODULAR -> {
            for (i in 1..3) {
                val t = i * 0.25f
                drawLine(
                    color = secondaryGlow.copy(alpha = 0.45f),
                    start = Offset(cx - rx * (1f - t), cy - ry * t),
                    end = Offset(cx + rx * t, cy + ry * (1f - t)),
                    strokeWidth = 1.4f,
                )
                drawLine(
                    color = secondaryGlow.copy(alpha = 0.45f),
                    start = Offset(cx + rx * (1f - t), cy - ry * t),
                    end = Offset(cx - rx * t, cy + ry * (1f - t)),
                    strokeWidth = 1.4f,
                )
            }
        }
        OfficeDecorStyle.BOTANIC_COURT -> {
            listOf(
                Offset(cx - rx * 0.62f, cy + ry * 0.05f),
                Offset(cx + rx * 0.62f, cy + ry * 0.05f),
            ).forEach { pos ->
                drawCircle(color = palette.teal.copy(alpha = 0.85f), radius = w * 0.032f, center = pos)
                drawCircle(color = palette.teal, radius = w * 0.018f, center = Offset(pos.x, pos.y - 3f))
            }
        }
        OfficeDecorStyle.EXECUTIVE_MONOLITH -> {
            val inlay = Path().apply {
                moveTo(cx, cy - ry * 0.78f)
                lineTo(cx + rx * 0.78f, cy)
                lineTo(cx, cy + ry * 0.78f)
                lineTo(cx - rx * 0.78f, cy)
                close()
            }
            drawPath(inlay, color = palette.goldGlow.copy(alpha = 0.68f), style = Stroke(width = 2.2f))
        }
    }
}

internal fun DrawScope.drawHqChapterStructure(
    chapter: Chapter,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    w: Float,
    h: Float,
    wallHeight: Float,
    beamColor: Color,
    secondaryGlow: Color,
    accentBase: Color,
    palette: DvosPalette,
) {
    when (chapter) {
        Chapter.GARAGE -> {
            repeat(4) { i ->
                val yOff = (i + 1) * (wallHeight * 0.16f)
                drawLine(
                    color = palette.inkMuted.copy(alpha = 0.55f),
                    start = Offset(cx - rx * 0.82f, cy - yOff * 0.85f),
                    end = Offset(cx - rx * 0.28f, cy - ry * 0.72f - yOff * 0.85f),
                    strokeWidth = 2f,
                )
            }
            drawCircle(
                color = beamColor,
                radius = w * 0.022f,
                center = Offset(cx - w * 0.05f, cy - wallHeight * 0.85f),
            )
        }
        Chapter.VALLEY -> {
            drawDioramaBox(
                centerX = cx + rx * 0.25f,
                baseY = cy - ry * 0.42f,
                width = w * 0.16f,
                height = h * 0.18f,
                topColor = beamColor.copy(alpha = 0.55f),
                sideColor = secondaryGlow.copy(alpha = 0.38f),
                strokeColor = accentBase,
            )
        }
        Chapter.OPEN_DESERT -> {
            drawDioramaBox(
                centerX = cx - rx * 0.56f,
                baseY = cy - ry * 0.36f,
                width = w * 0.03f,
                height = h * 0.36f,
                topColor = accentBase,
                sideColor = palette.steelHeader,
                strokeColor = palette.ink,
            )
            drawCircle(
                color = beamColor.copy(alpha = 0.75f),
                radius = w * 0.04f,
                center = Offset(cx - rx * 0.56f, cy - ry * 0.36f - h * 0.38f),
                style = Stroke(width = 2f),
            )
        }
        Chapter.LEGACY -> {
            drawDioramaBox(
                centerX = cx - rx * 0.64f,
                baseY = cy - ry * 0.16f,
                width = w * 0.042f,
                height = h * 0.34f,
                topColor = palette.goldGlow,
                sideColor = palette.surface,
                strokeColor = palette.ink,
            )
            drawDioramaBox(
                centerX = cx + rx * 0.64f,
                baseY = cy - ry * 0.16f,
                width = w * 0.042f,
                height = h * 0.34f,
                topColor = palette.goldGlow,
                sideColor = palette.surface,
                strokeColor = palette.ink,
            )
            drawLine(
                color = palette.goldTrim,
                start = Offset(cx - rx, cy - wallHeight),
                end = Offset(cx, cy - ry - wallHeight),
                strokeWidth = 4f,
            )
            drawLine(
                color = palette.goldTrim,
                start = Offset(cx, cy - ry - wallHeight),
                end = Offset(cx + rx, cy - wallHeight),
                strokeWidth = 4f,
            )
        }
    }
}

internal fun DrawScope.drawHqInstalledUpgrades(
    installed: List<String>,
    founder: FounderCustomization,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    w: Float,
    h: Float,
    wallHeight: Float,
    accentBase: Color,
    beamColor: Color,
    secondaryGlow: Color,
    palette: DvosPalette,
) {
    if ("upgrade_solar_microgrid" in installed) {
        drawDioramaBox(
            centerX = cx - rx * 0.35f,
            baseY = cy - ry * 0.58f - wallHeight * 0.35f,
            width = w * 0.14f,
            height = h * 0.08f,
            topColor = palette.primary,
            sideColor = palette.steelHeader,
            strokeColor = palette.goldGlow,
        )
    }
    if ("upgrade_trophy_gallery" in installed) {
        drawDioramaBox(
            centerX = cx + rx * 0.45f,
            baseY = cy - ry * 0.50f - wallHeight * 0.25f,
            width = w * 0.13f,
            height = h * 0.12f,
            topColor = palette.goldGlow,
            sideColor = palette.steelHeader,
            strokeColor = palette.goldTrim,
        )
    }
    if ("upgrade_rnd_lab" in installed) {
        drawDioramaBox(
            centerX = cx + rx * 0.42f,
            baseY = cy + ry * 0.04f,
            width = w * 0.09f,
            height = h * 0.24f,
            topColor = palette.teal,
            sideColor = palette.steelHeader,
            strokeColor = palette.goldTrim,
        )
    }
    if ("upgrade_executive_lounge" in installed) {
        drawDioramaBox(
            centerX = cx - rx * 0.42f,
            baseY = cy + ry * 0.16f,
            width = w * 0.12f,
            height = h * 0.10f,
            topColor = accentBase,
            sideColor = palette.surface,
            strokeColor = palette.ink,
        )
    }
    if ("upgrade_hologram_warroom" in installed) {
        drawDioramaBox(
            centerX = cx + rx * 0.20f,
            baseY = cy + ry * 0.32f,
            width = w * 0.11f,
            height = h * 0.09f,
            topColor = secondaryGlow,
            sideColor = palette.steelHeader,
            strokeColor = beamColor,
        )
        drawCircle(
            color = beamColor.copy(alpha = 0.52f),
            radius = w * 0.045f,
            center = Offset(cx + rx * 0.20f, cy + ry * 0.18f),
        )
    }
    if ("upgrade_legacy_monument" in installed) {
        drawDioramaBox(
            centerX = cx,
            baseY = cy - ry * 0.48f,
            width = w * 0.07f,
            height = h * 0.28f,
            topColor = palette.goldGlow,
            sideColor = palette.goldTrim,
            strokeColor = palette.ink,
        )
    }

    val deskHasErgonomic = "upgrade_ergonomic_desks" in installed
    drawDioramaBox(
        centerX = cx,
        baseY = cy + ry * 0.10f,
        width = if (deskHasErgonomic) w * 0.24f else w * 0.18f,
        height = if (deskHasErgonomic) h * 0.11f else h * 0.08f,
        topColor = if (deskHasErgonomic) accentBase.copy(alpha = 0.85f) else palette.surfaceVariant,
        sideColor = palette.steelHeaderLight,
        strokeColor = palette.ink,
    )

    // Founder mini avatar standing/seated behind center desk
    val fHeadColor = Color(founder.skinTone.skinHex)
    val fBodyColor = Color(founder.attire.primaryHex)
    val fAuraColor = Color(founder.aura.ringHex)
    drawCircle(
        color = fAuraColor.copy(alpha = 0.28f),
        radius = w * 0.055f,
        center = Offset(cx, cy - h * 0.09f),
    )
    drawRoundRect(
        color = fBodyColor,
        topLeft = Offset(cx - w * 0.032f, cy - h * 0.06f),
        size = Size(w * 0.064f, h * 0.09f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    drawCircle(
        color = fHeadColor,
        radius = w * 0.025f,
        center = Offset(cx, cy - h * 0.10f),
    )
}

internal fun DrawScope.drawHqVolumetricBeams(
    chapter: Chapter,
    beamOpacity: Float,
    dynamicBoost: Float,
    lightPulse: Float,
    w: Float,
    h: Float,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    beamColor: Color,
    secondaryGlow: Color,
) {
    val beamAlpha = (beamOpacity * dynamicBoost).coerceIn(0.14f, 0.45f)
    val beamPath1 = when (chapter) {
        Chapter.GARAGE -> Path().apply {
            moveTo(cx - w * 0.07f, 0f)
            lineTo(cx + w * 0.02f, 0f)
            lineTo(cx + w * 0.16f, cy + ry * 0.35f)
            lineTo(cx - w * 0.16f, cy + ry * 0.35f)
            close()
        }
        Chapter.VALLEY -> Path().apply {
            moveTo(w * 0.62f, 0f)
            lineTo(w * 0.86f, 0f)
            lineTo(cx + rx * 0.25f, cy + ry * 0.45f)
            lineTo(cx - rx * 0.15f, cy + ry * 0.45f)
            close()
        }
        Chapter.OPEN_DESERT -> Path().apply {
            moveTo(0f, h * 0.12f)
            lineTo(0f, h * 0.42f)
            lineTo(w, h * 0.78f)
            lineTo(w, h * 0.35f)
            close()
        }
        Chapter.LEGACY -> Path().apply {
            moveTo(cx - w * 0.18f, 0f)
            lineTo(cx + w * 0.18f, 0f)
            lineTo(cx + rx * 0.48f, cy + ry * 0.55f)
            lineTo(cx - rx * 0.48f, cy + ry * 0.55f)
            close()
        }
    }
    drawPath(
        path = beamPath1,
        brush = Brush.verticalGradient(
            colors = listOf(
                beamColor.copy(alpha = beamAlpha),
                secondaryGlow.copy(alpha = beamAlpha * 0.38f),
                Color.Transparent,
            ),
        ),
    )

    if (chapter == Chapter.LEGACY || chapter == Chapter.VALLEY) {
        val crossBeam = Path().apply {
            moveTo(w * 0.12f, 0f)
            lineTo(w * 0.26f, 0f)
            lineTo(cx + rx * 0.30f, cy + ry * 0.42f)
            lineTo(cx - rx * 0.10f, cy + ry * 0.42f)
            close()
        }
        drawPath(
            path = crossBeam,
            brush = Brush.verticalGradient(
                colors = listOf(
                    secondaryGlow.copy(alpha = beamAlpha * 0.72f),
                    Color.Transparent,
                ),
            ),
        )
    }

    val moteDrift = (lightPulse - 0.5f) * h * 0.06f
    listOf(
        Offset(cx - w * 0.08f, h * 0.30f + moteDrift),
        Offset(cx + w * 0.07f, h * 0.38f - moteDrift),
        Offset(cx, h * 0.24f + moteDrift * 0.6f),
    ).forEach { pos ->
        drawCircle(
            color = beamColor.copy(alpha = 0.65f),
            radius = 2.4f,
            center = pos,
        )
    }
}

internal fun DrawScope.drawDioramaBox(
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
        lineTo(centerX, topY + depth * 0.55f)
        close()
    }
    drawPath(front, color = sideColor)
    drawPath(top, color = topColor)
    drawPath(front, color = strokeColor, style = Stroke(width = 1.4f))
    drawPath(top, color = strokeColor, style = Stroke(width = 1.4f))
}
