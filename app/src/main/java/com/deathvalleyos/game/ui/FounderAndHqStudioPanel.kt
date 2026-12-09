package com.deathvalleyos.game.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.CustomizationData
import com.deathvalleyos.game.sim.FounderAccessory
import com.deathvalleyos.game.sim.FounderAttire
import com.deathvalleyos.game.sim.FounderAura
import com.deathvalleyos.game.sim.FounderCustomization
import com.deathvalleyos.game.sim.FounderSkinTone
import com.deathvalleyos.game.sim.FounderTrait
import com.deathvalleyos.game.sim.HqOfficeCustomization
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.sim.OfficeDecorStyle
import com.deathvalleyos.game.sim.OfficeLightingPreset
import com.deathvalleyos.game.sim.OfficeTheme
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun FounderAvatarCanvas(
    customization: FounderCustomization,
    tier: MeterTier,
    modifier: Modifier = Modifier,
) {
    val auraBg = Color(customization.aura.bgHex)
    val auraRing = when (tier) {
        MeterTier.DANGER -> Color(0xFFA8331E)
        else -> Color(customization.aura.ringHex)
    }
    val skin = Color(customization.skinTone.skinHex)
    val skinShadow = Color(customization.skinTone.shadowHex)
    val attirePrimary = Color(customization.attire.primaryHex)
    val attireTrim = Color(customization.attire.trimHex)
    val a11yLabel = "${customization.displayNameAr} — ${customization.titleAr}"

    Canvas(
        modifier = modifier
            .semantics { contentDescription = a11yLabel },
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val radius = minOf(w, h) * 0.48f

        // Background aura disk & rim
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(auraBg.copy(alpha = 0.95f), auraBg.copy(alpha = 0.78f)),
                center = Offset(cx, cy * 0.85f),
                radius = radius * 1.1f,
            ),
            radius = radius,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = auraRing,
            radius = radius - 1.5f,
            center = Offset(cx, cy),
            style = Stroke(width = (radius * 0.08f).coerceAtLeast(2f)),
        )

        // Shoulders & attire
        val shoulderTopY = cy + radius * 0.28f
        val bodyPath = Path().apply {
            moveTo(cx - radius * 0.68f, cy + radius * 0.96f)
            quadraticTo(cx - radius * 0.58f, shoulderTopY, cx, shoulderTopY - radius * 0.06f)
            quadraticTo(cx + radius * 0.58f, shoulderTopY, cx + radius * 0.68f, cy + radius * 0.96f)
            close()
        }
        drawPath(bodyPath, color = attirePrimary)
        drawPath(bodyPath, color = attireTrim.copy(alpha = 0.85f), style = Stroke(width = 1.6f))

        // Lapel / Collar trim
        val collarPath = Path().apply {
            moveTo(cx - radius * 0.22f, shoulderTopY + radius * 0.03f)
            lineTo(cx, shoulderTopY + radius * 0.38f)
            lineTo(cx + radius * 0.22f, shoulderTopY + radius * 0.03f)
        }
        drawPath(collarPath, color = attireTrim, style = Stroke(width = (radius * 0.07f).coerceAtLeast(1.6f), cap = StrokeCap.Round))

        // Neck
        drawRoundRect(
            color = skinShadow,
            topLeft = Offset(cx - radius * 0.14f, cy + radius * 0.08f),
            size = Size(radius * 0.28f, radius * 0.28f),
            cornerRadius = CornerRadius(4f, 4f),
        )

        // Headcover drape behind face when wearing Traditional Thobe
        val headCy = cy - radius * 0.12f
        val headRx = radius * 0.31f
        val headRy = radius * 0.36f
        if (customization.attire == FounderAttire.TRADITIONAL_THOBE) {
            val ghutraPath = Path().apply {
                moveTo(cx - headRx * 1.35f, headCy + headRy * 1.45f)
                quadraticTo(cx - headRx * 1.45f, headCy - headRy * 0.4f, cx, headCy - headRy * 1.18f)
                quadraticTo(cx + headRx * 1.45f, headCy - headRy * 0.4f, cx + headRx * 1.35f, headCy + headRy * 1.45f)
                close()
            }
            drawPath(ghutraPath, color = Color(0xFFF6F1E6))
            drawPath(ghutraPath, color = attireTrim.copy(alpha = 0.7f), style = Stroke(width = 1.4f))
        }

        // Face oval
        drawOval(
            color = skin,
            topLeft = Offset(cx - headRx, headCy - headRy),
            size = Size(headRx * 2f, headRy * 2f),
        )
        drawOval(
            color = skinShadow.copy(alpha = 0.45f),
            topLeft = Offset(cx - headRx, headCy - headRy),
            size = Size(headRx * 2f, headRy * 2f),
            style = Stroke(width = 1.2f),
        )

        // Hair or Eqal crown
        if (customization.attire == FounderAttire.TRADITIONAL_THOBE) {
            // Black & gold Eqal band
            drawLine(
                color = Color(0xFF1D1B1A),
                start = Offset(cx - headRx * 0.98f, headCy - headRy * 0.68f),
                end = Offset(cx + headRx * 0.98f, headCy - headRy * 0.68f),
                strokeWidth = (radius * 0.11f).coerceAtLeast(2.4f),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = attireTrim,
                start = Offset(cx - headRx * 0.85f, headCy - headRy * 0.78f),
                end = Offset(cx + headRx * 0.85f, headCy - headRy * 0.78f),
                strokeWidth = 1.3f,
                cap = StrokeCap.Round,
            )
        } else {
            val hairPath = Path().apply {
                moveTo(cx - headRx * 0.98f, headCy - headRy * 0.25f)
                quadraticTo(cx - headRx * 0.9f, headCy - headRy * 1.18f, cx, headCy - headRy * 1.12f)
                quadraticTo(cx + headRx * 0.95f, headCy - headRy * 1.15f, cx + headRx * 0.98f, headCy - headRy * 0.25f)
                quadraticTo(cx, headCy - headRy * 0.68f, cx - headRx * 0.98f, headCy - headRy * 0.25f)
                close()
            }
            drawPath(hairPath, color = Color(0xFF231F1D))
        }

        // Eyes & mood brow
        val eyeY = headCy - headRy * 0.06f
        val eyeOffset = headRx * 0.36f
        val featureColor = Color(0xFF1F1B18)
        drawCircle(color = featureColor, radius = (radius * 0.042f).coerceAtLeast(1.4f), center = Offset(cx - eyeOffset, eyeY))
        drawCircle(color = featureColor, radius = (radius * 0.042f).coerceAtLeast(1.4f), center = Offset(cx + eyeOffset, eyeY))

        val mouthY = headCy + headRy * 0.44f
        when (tier) {
            MeterTier.HEALTHY -> {
                val smile = Path().apply {
                    moveTo(cx - headRx * 0.28f, mouthY)
                    quadraticTo(cx, mouthY + headRy * 0.16f, cx + headRx * 0.28f, mouthY)
                }
                drawPath(smile, color = featureColor, style = Stroke(width = 1.8f, cap = StrokeCap.Round))
            }
            MeterTier.WARNING -> {
                drawLine(
                    color = featureColor,
                    start = Offset(cx - headRx * 0.24f, mouthY + 1f),
                    end = Offset(cx + headRx * 0.24f, mouthY + 1f),
                    strokeWidth = 1.8f,
                    cap = StrokeCap.Round,
                )
            }
            MeterTier.DANGER -> {
                val frown = Path().apply {
                    moveTo(cx - headRx * 0.26f, mouthY + headRy * 0.08f)
                    quadraticTo(cx, mouthY - headRy * 0.12f, cx + headRx * 0.26f, mouthY + headRy * 0.08f)
                }
                drawPath(frown, color = featureColor, style = Stroke(width = 1.9f, cap = StrokeCap.Round))
            }
        }

        // Accessories
        when (customization.accessory) {
            FounderAccessory.NONE -> Unit
            FounderAccessory.ARCHITECT_GLASSES -> {
                val lensW = headRx * 0.56f
                val lensH = headRy * 0.34f
                val lensTop = eyeY - lensH * 0.5f
                val frameColor = Color(0xFF1D2C3F)
                drawRoundRect(
                    color = frameColor,
                    topLeft = Offset(cx - eyeOffset - lensW * 0.5f, lensTop),
                    size = Size(lensW, lensH),
                    cornerRadius = CornerRadius(3f, 3f),
                    style = Stroke(width = 1.8f),
                )
                drawRoundRect(
                    color = frameColor,
                    topLeft = Offset(cx + eyeOffset - lensW * 0.5f, lensTop),
                    size = Size(lensW, lensH),
                    cornerRadius = CornerRadius(3f, 3f),
                    style = Stroke(width = 1.8f),
                )
                drawLine(
                    color = frameColor,
                    start = Offset(cx - eyeOffset + lensW * 0.5f, eyeY),
                    end = Offset(cx + eyeOffset - lensW * 0.5f, eyeY),
                    strokeWidth = 1.6f,
                )
            }
            FounderAccessory.DESERT_SHADES -> {
                val lensW = headRx * 0.60f
                val lensH = headRy * 0.36f
                val lensTop = eyeY - lensH * 0.45f
                val shadeTint = Color(0xFF1D1A18)
                drawRoundRect(
                    color = shadeTint,
                    topLeft = Offset(cx - eyeOffset - lensW * 0.5f, lensTop),
                    size = Size(lensW, lensH),
                    cornerRadius = CornerRadius(4f, 4f),
                )
                drawRoundRect(
                    color = shadeTint,
                    topLeft = Offset(cx + eyeOffset - lensW * 0.5f, lensTop),
                    size = Size(lensW, lensH),
                    cornerRadius = CornerRadius(4f, 4f),
                )
                drawLine(
                    color = attireTrim,
                    start = Offset(cx - eyeOffset + lensW * 0.5f, eyeY - 1f),
                    end = Offset(cx + eyeOffset - lensW * 0.5f, eyeY - 1f),
                    strokeWidth = 1.8f,
                )
            }
            FounderAccessory.COMMAND_HEADSET -> {
                drawArc(
                    color = Color(0xFF284367),
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(cx - headRx * 1.12f, headCy - headRy * 1.12f),
                    size = Size(headRx * 2.24f, headRy * 2.1f),
                    style = Stroke(width = 2.6f),
                )
                drawRoundRect(
                    color = Color(0xFF1A2434),
                    topLeft = Offset(cx + headRx * 0.92f, eyeY - headRy * 0.14f),
                    size = Size(radius * 0.12f, radius * 0.24f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                drawLine(
                    color = attireTrim,
                    start = Offset(cx + headRx * 0.95f, eyeY + headRy * 0.08f),
                    end = Offset(cx + headRx * 0.26f, mouthY),
                    strokeWidth = 1.8f,
                    cap = StrokeCap.Round,
                )
            }
        }

        // Danger overlay frame if critical
        if (tier == MeterTier.DANGER) {
            drawCircle(
                color = Color(0xFFA8331E).copy(alpha = 0.22f),
                radius = radius * 0.96f,
                center = Offset(cx, cy),
            )
        }
    }
}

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

        // Sky / Horizon Atmospheric Gradient per Chapter
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(skyTop, skyBottom),
            ),
            size = size,
        )

        // Distant chapter sun / skylight halo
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

        // Office Decor Style Floor/Interior Accents
        when (office.decorStyle) {
            OfficeDecorStyle.CLASSIC_HERITAGE -> {
                // Warm woven carpet diamond in center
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
                // Glowing isometric circuit grid lines across floor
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
                // Corner botanical planters in the diorama
                listOf(
                    Offset(cx - rx * 0.62f, cy + ry * 0.05f),
                    Offset(cx + rx * 0.62f, cy + ry * 0.05f),
                ).forEach { pos ->
                    drawCircle(color = Color(0xFF1F6E58), radius = w * 0.032f, center = pos)
                    drawCircle(color = Color(0xFF4CA88B), radius = w * 0.018f, center = Offset(pos.x, pos.y - 3f))
                }
            }
            OfficeDecorStyle.EXECUTIVE_MONOLITH -> {
                // Polished brass inlay border frame inside floor slab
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

        // Chapter structural signature
        when (chapter) {
            Chapter.GARAGE -> {
                // Garage ribbed shutter window on left wall + warm tungsten lamp fixture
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
                // Glass partition window + urban skyline blocks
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
                // Desert comms tower + canopy mast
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
                // Dual colonnade pillars & gold pediment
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
                // Gold cornice band along top of walls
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

        // Upgrade 2: Solar Microgrid on roof / left wing
        if ("upgrade_solar_microgrid" in installed) {
            drawDioramaBox(
                centerX = cx - rx * 0.35f,
                baseY = cy - ry * 0.58f - wallHeight * 0.35f,
                width = w * 0.14f,
                height = h * 0.08f,
                topColor = Color(0xFF1F4E79),
                sideColor = Color(0xFF153554),
                strokeColor = palette.goldGlow,
            )
        }

        // Upgrade: Trophy Gallery Wall Plaque Showcase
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

        // Upgrade 3: R&D Server Lab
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

        // Upgrade 4: Executive Lounge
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

        // Upgrade: Hologram Warroom Table Beacon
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

        // Upgrade 5: Legacy Monument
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

        // Center Command Desk (enhanced by ergonomic desks upgrade)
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

        // Chapter-Specific Dynamic Volumetric Light Beams & Spotlight Cones
        val beamAlpha = (lighting.beamOpacity * dynamicBoost).coerceIn(0.14f, 0.45f)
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

        // Subtle floating illuminated dust / celebration motes inside the beam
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
}

private fun DrawScope.drawDioramaBox(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HqStudioScreen(
    uiState: GameUiState,
    isWide: Boolean,
    onUpdateFounder: (FounderCustomization) -> Unit,
    onSelectOfficeTheme: (OfficeTheme) -> Unit,
    onSelectOfficeDecorStyle: (OfficeDecorStyle) -> Unit,
    onSelectOfficeLighting: (OfficeLightingPreset) -> Unit,
    onInstallUpgrade: (String) -> Unit,
    onBackToCompany: () -> Unit,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.HQ_STUDIO] ?: ScreenState.SUCCESS
    val founder = run.founderCustomization
    val office = run.officeCustomization
    val world = run.toWorldViewState()

    var previewChapter by remember(run.chapter) { mutableStateOf(run.chapter) }
    var draftName by remember(run.founderCustomization.displayNameAr) {
        mutableStateOf(run.founderCustomization.displayNameAr)
    }

    LaunchedEffect(run.chapter) {
        previewChapter = run.chapter
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("hq_studio_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Apartment,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TagAr.HQ_STUDIO_TITLE,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink,
                )
                Text(
                    text = TagAr.HQ_STUDIO_SUBTITLE,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
            }
        }

        if (screenState == ScreenState.ERROR || screenState == ScreenState.DISABLED) {
            ScreenStateCard(
                state = screenState,
                customErrorMessage = uiState.storageErrorMessageAr,
                onPrimaryAction = if (screenState == ScreenState.ERROR) onRetryError else null,
            )
            return
        }

        // Live Founder + 4-Chapter HQ Evolution Showcase Card
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hq_evolution_preview_card"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FounderAvatarCanvas(
                        customization = founder,
                        tier = world.founderTier,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("founder_studio_avatar"),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = founder.displayNameAr,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = founder.titleAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${TagAr.FOUNDER_TRAIT_LABEL}: ${founder.trait.labelAr}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.amber,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "الرصيد: ${TagAr.formatCurrencyAr(run.cash)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.teal,
                        )
                    }
                }

                Text(
                    text = TagAr.HQ_OFFICE_EVOLUTION_TITLE,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )

                // 4-Chapter Preview Stepper
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Chapter.entries.forEach { ch ->
                        val isCurrentRun = ch == run.chapter
                        val label = if (isCurrentRun) "${ch.titleAr} (الحالي)" else ch.titleAr
                        FilterChip(
                            selected = previewChapter == ch,
                            onClick = { previewChapter = ch },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("hq_preview_chapter_${ch.name.lowercase()}"),
                        )
                    }
                }

                val previewLighting = CustomizationData.lightingProfileFor(previewChapter, office.lightingPreset)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isWide) 186.dp else 166.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, palette.goldTrim, RoundedCornerShape(10.dp))
                        .testTag("hq_diorama_canvas"),
                ) {
                    HqOfficeDioramaCanvas(
                        chapter = previewChapter,
                        office = office,
                        founder = founder,
                        reducedMotion = uiState.settings.reducedMotion,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        color = palette.steelHeader.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, palette.goldTrim),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                    ) {
                        Text(
                            text = CustomizationData.chapterOfficeStageTitleAr(previewChapter),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.goldGlow,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        color = palette.steelHeader.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, Color(previewLighting.primaryBeamHex)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .testTag("hq_lighting_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LightMode,
                                contentDescription = null,
                                tint = Color(previewLighting.primaryBeamHex),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = previewLighting.titleAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSteel,
                            )
                        }
                    }
                }

                Text(
                    text = "${CustomizationData.chapterOfficeDescriptionAr(previewChapter)} • ${previewLighting.atmosphereDescAr}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
            }
        }

        // Founder Customization Card
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("founder_customization_panel"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = TagAr.FOUNDER_CUSTOM_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                }

                OutlinedTextField(
                    value = draftName,
                    onValueChange = { updated ->
                        draftName = updated
                        if (updated.trim().isNotEmpty()) {
                            onUpdateFounder(founder.copy(displayNameAr = updated))
                        }
                    },
                    label = { Text(TagAr.FOUNDER_NAME_LABEL) },
                    placeholder = { Text(TagAr.FOUNDER_NAME_PLACEHOLDER) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("founder_name_input"),
                )

                Text("المسمى القيادي", style = MaterialTheme.typography.labelLarge, color = palette.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CustomizationData.titlePresetsAr.forEachIndexed { idx, preset ->
                        FilterChip(
                            selected = founder.titleAr == preset,
                            onClick = { onUpdateFounder(founder.copy(titleAr = preset)) },
                            label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("founder_title_$idx"),
                        )
                    }
                }

                Text("لون البشرة", style = MaterialTheme.typography.labelLarge, color = palette.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FounderSkinTone.entries.forEach { tone ->
                        FilterChip(
                            selected = founder.skinTone == tone,
                            onClick = { onUpdateFounder(founder.copy(skinTone = tone)) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(tone.skinHex))
                                        .border(1.dp, palette.ink, CircleShape),
                                )
                            },
                            label = { Text(tone.labelAr, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("founder_skin_${tone.name.lowercase()}"),
                        )
                    }
                }

                Text("الزي التنفيذي", style = MaterialTheme.typography.labelLarge, color = palette.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FounderAttire.entries.forEach { attire ->
                        FilterChip(
                            selected = founder.attire == attire,
                            onClick = { onUpdateFounder(founder.copy(attire = attire)) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(attire.primaryHex))
                                        .border(1.dp, Color(attire.trimHex), CircleShape),
                                )
                            },
                            label = { Text(attire.labelAr, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("founder_attire_${attire.name.lowercase()}"),
                        )
                    }
                }

                Text("الإكسسوارات", style = MaterialTheme.typography.labelLarge, color = palette.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FounderAccessory.entries.forEach { acc ->
                        FilterChip(
                            selected = founder.accessory == acc,
                            onClick = { onUpdateFounder(founder.copy(accessory = acc)) },
                            label = { Text(acc.labelAr, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("founder_acc_${acc.name.lowercase()}"),
                        )
                    }
                }

                Text("إطار الهالة", style = MaterialTheme.typography.labelLarge, color = palette.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FounderAura.entries.forEach { aura ->
                        FilterChip(
                            selected = founder.aura == aura,
                            onClick = { onUpdateFounder(founder.copy(aura = aura)) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(aura.bgHex))
                                        .border(1.5.dp, Color(aura.ringHex), CircleShape),
                                )
                            },
                            label = { Text(aura.labelAr, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("founder_aura_${aura.name.lowercase()}"),
                        )
                    }
                }

                Text(TagAr.FOUNDER_TRAIT_LABEL, style = MaterialTheme.typography.labelLarge, color = palette.ink)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FounderTrait.entries.forEach { trait ->
                        val selected = founder.trait == trait
                        Surface(
                            onClick = { onUpdateFounder(founder.copy(trait = trait)) },
                            color = if (selected) palette.steelHeader else palette.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, if (selected) palette.goldGlow else palette.goldTrim.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("founder_trait_${trait.name.lowercase()}"),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = trait.labelAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) palette.goldGlow else palette.ink,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = trait.benefitAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selected) palette.onSteel else palette.inkMuted,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Office Theme & Upgrades Card
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("office_upgrades_panel"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = TagAr.HQ_OFFICE_THEME_LABEL,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OfficeTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = office.theme == theme,
                            onClick = { onSelectOfficeTheme(theme) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(theme.floorHex))
                                        .border(1.5.dp, Color(theme.accentHex), CircleShape),
                                )
                            },
                            label = { Text(theme.labelAr, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("office_theme_${theme.name.lowercase()}"),
                        )
                    }
                }

                Text(
                    text = TagAr.HQ_DECOR_STYLE_LABEL,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OfficeDecorStyle.entries.forEach { style ->
                        FilterChip(
                            selected = office.decorStyle == style,
                            onClick = { onSelectOfficeDecorStyle(style) },
                            label = { Text(style.labelAr, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("office_decor_${style.name.lowercase()}"),
                        )
                    }
                }
                Text(
                    text = office.decorStyle.detailAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )

                Text(
                    text = TagAr.HQ_LIGHTING_PRESET_LABEL,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OfficeLightingPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = office.lightingPreset == preset,
                            onClick = { onSelectOfficeLighting(preset) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.beamHex))
                                        .border(1.dp, Color(preset.glowHex), CircleShape),
                                )
                            },
                            label = { Text(preset.labelAr, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("office_lighting_${preset.name.lowercase()}"),
                        )
                    }
                }

                Text(
                    text = TagAr.HQ_UPGRADES_TITLE,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )

                CustomizationData.officeUpgrades.forEach { spec ->
                    val isInstalled = spec.id in office.installedUpgrades
                    val chapterUnlocked = CustomizationData.chapterRank(run.chapter) >= CustomizationData.chapterRank(spec.requiredChapter)
                    val canInstall = SimEngine.canInstallOfficeUpgrade(run, spec.id)

                    Surface(
                        color = if (isInstalled) palette.surfaceVariant else palette.background,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.5.dp,
                            when {
                                isInstalled -> palette.teal
                                canInstall -> palette.goldTrim
                                else -> palette.hairline
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("office_upgrade_${spec.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = spec.titleAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.ink,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    color = palette.steelHeader,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, palette.goldTrim),
                                ) {
                                    Text(
                                        text = spec.requiredChapter.titleAr,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.goldGlow,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = spec.descriptionAr,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted,
                            )
                            Text(
                                text = spec.benefitAr,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.teal,
                                fontWeight = FontWeight.SemiBold,
                            )
                            when {
                                isInstalled -> {
                                    Surface(
                                        color = palette.teal,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, palette.goldTrim),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("upgrade_installed_${spec.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = palette.onPrimary, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(6.dp))
                                            Text(
                                                text = TagAr.HQ_UPGRADE_INSTALLED_BADGE,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.onPrimary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                                !chapterUnlocked -> {
                                    Surface(
                                        color = palette.surfaceVariant,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, palette.hairline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("upgrade_locked_${spec.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Filled.Lock, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(6.dp))
                                            Text(
                                                text = "${TagAr.HQ_UPGRADE_LOCKED_PREFIX} ${spec.requiredChapter.titleAr}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.inkMuted,
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = { onInstallUpgrade(spec.id) },
                                        enabled = canInstall,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.steelHeader,
                                            contentColor = palette.onSteel,
                                        ),
                                        border = BorderStroke(1.2.dp, palette.goldTrim),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("install_upgrade_${spec.id}"),
                                    ) {
                                        Text(
                                            text = "${TagAr.HQ_UPGRADE_INSTALL_CTA} • ${TagAr.formatCurrencyAr(spec.costCash)}",
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onBackToCompany,
            border = BorderStroke(1.2.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("hq_back_company_button"),
        ) {
            Text(TagAr.NAV_COMPANY, style = MaterialTheme.typography.labelLarge)
        }
    }
}
