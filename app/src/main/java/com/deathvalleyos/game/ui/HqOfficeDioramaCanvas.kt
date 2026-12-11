package com.deathvalleyos.game.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.CustomizationData
import com.deathvalleyos.game.sim.FounderCustomization
import com.deathvalleyos.game.sim.HqOfficeCustomization
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun HqOfficeDioramaCanvas(
    chapter: Chapter,
    office: HqOfficeCustomization,
    founder: FounderCustomization,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val floorBase = Color(office.theme.floorHex)
    val wallBase = Color(office.theme.wallHex)
    val accentBase = Color(office.theme.accentHex)
    val installed = office.installedUpgrades
    val lighting = CustomizationData.lightingProfileFor(chapter, office.lightingPreset)

    val lightPulse = if (reducedMotion) {
        0.5f
    } else {
        val infinite = rememberInfiniteTransition(label = "hqDynamicLighting")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "lightPulse",
        ).value
    }

    val stageLabel = CustomizationData.chapterOfficeStageTitleAr(chapter)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "$stageLabel — ${office.theme.labelAr} — ${lighting.titleAr}" },
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.62f

        val skyTop = Color(lighting.skyTopHex)
        val skyBottom = Color(lighting.skyBottomHex)
        val beamColor = Color(lighting.primaryBeamHex)
        val secondaryGlow = Color(lighting.secondaryGlowHex)
        val floorReflection = Color(lighting.floorReflectionHex)
        val ambientTint = Color(lighting.ambientTintHex)
        val dynamicBoost = 0.85f + 0.30f * lightPulse

        drawRect(
            brush = Brush.verticalGradient(colors = listOf(skyTop, skyBottom)),
            size = size,
        )

        val orbCenter = when (chapter) {
            Chapter.GARAGE -> Offset(w * 0.22f, h * 0.22f)
            Chapter.VALLEY -> Offset(w * 0.78f, h * 0.20f)
            Chapter.OPEN_DESERT -> Offset(w * 0.16f, h * 0.38f)
            Chapter.LEGACY -> Offset(cx, h * 0.18f)
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    beamColor.copy(alpha = (0.48f * dynamicBoost).coerceIn(0f, 0.75f)),
                    secondaryGlow.copy(alpha = 0.16f),
                    Color.Transparent,
                ),
                center = orbCenter,
                radius = w * 0.36f,
            ),
            radius = w * 0.36f,
            center = orbCenter,
        )

        val rx = when (chapter) {
            Chapter.GARAGE -> w * 0.34f
            Chapter.VALLEY -> w * 0.38f
            Chapter.OPEN_DESERT -> w * 0.42f
            Chapter.LEGACY -> w * 0.43f
        }
        val ry = h * 0.27f
        val wallHeight = when (chapter) {
            Chapter.GARAGE -> h * 0.32f
            Chapter.VALLEY -> h * 0.36f
            Chapter.OPEN_DESERT -> h * 0.22f
            Chapter.LEGACY -> h * 0.38f
        }

        // Isometric floor slab
        val floorPath = Path().apply {
            moveTo(cx, cy - ry)
            lineTo(cx + rx, cy)
            lineTo(cx, cy + ry)
            lineTo(cx - rx, cy)
            close()
        }
        drawPath(floorPath, color = floorBase)
        drawPath(
            floorPath,
            brush = Brush.radialGradient(
                colors = listOf(
                    floorReflection.copy(alpha = (0.28f * dynamicBoost).coerceIn(0f, 0.48f)),
                    ambientTint.copy(alpha = 0.12f),
                ),
                center = Offset(cx, cy),
                radius = rx * 0.95f,
            ),
        )
        drawPath(floorPath, color = accentBase.copy(alpha = 0.85f), style = Stroke(width = 2.2f))

        drawHqDecorFloorAccent(
            decorStyle = office.decorStyle,
            cx = cx,
            cy = cy,
            rx = rx,
            ry = ry,
            w = w,
            accentBase = accentBase,
            secondaryGlow = secondaryGlow,
            palette = palette,
        )

        // Back walls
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
        drawPath(leftWall, color = wallBase)
        drawPath(rightWall, color = wallBase.copy(alpha = 0.88f))
        drawPath(leftWall, color = palette.hairline, style = Stroke(width = 1.6f))
        drawPath(rightWall, color = palette.hairline, style = Stroke(width = 1.6f))

        drawHqChapterStructure(
            chapter = chapter,
            cx = cx,
            cy = cy,
            rx = rx,
            ry = ry,
            w = w,
            h = h,
            wallHeight = wallHeight,
            beamColor = beamColor,
            secondaryGlow = secondaryGlow,
            accentBase = accentBase,
            palette = palette,
        )

        drawHqInstalledUpgrades(
            installed = installed,
            founder = founder,
            cx = cx,
            cy = cy,
            rx = rx,
            ry = ry,
            w = w,
            h = h,
            wallHeight = wallHeight,
            accentBase = accentBase,
            beamColor = beamColor,
            secondaryGlow = secondaryGlow,
            palette = palette,
        )

        drawHqVolumetricBeams(
            chapter = chapter,
            beamOpacity = lighting.beamOpacity,
            dynamicBoost = dynamicBoost,
            lightPulse = lightPulse,
            w = w,
            h = h,
            cx = cx,
            cy = cy,
            rx = rx,
            ry = ry,
            beamColor = beamColor,
            secondaryGlow = secondaryGlow,
        )
    }
}
