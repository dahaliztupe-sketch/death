package com.deathvalleyos.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.deathvalleyos.game.sim.FounderAccessory
import com.deathvalleyos.game.sim.FounderAttire
import com.deathvalleyos.game.sim.FounderCustomization
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun FounderAvatarCanvas(
    customization: FounderCustomization,
    tier: MeterTier,
    modifier: Modifier = Modifier,
    colorFilter: ColorFilter? = null,
) {
    val palette = LocalDvosPalette.current
    val auraBg = Color(customization.aura.bgHex)
    val auraRing = when (tier) {
        MeterTier.DANGER -> palette.terracotta
        else -> Color(customization.aura.ringHex)
    }
    val skin = Color(customization.skinTone.skinHex)
    val skinShadow = Color(customization.skinTone.shadowHex)
    val attirePrimary = Color(customization.attire.primaryHex)
    val attireTrim = Color(customization.attire.trimHex)
    val hairDark = palette.ink
    val featureDark = palette.ink
    val frameNeutral = palette.steelHeader
    val ghutraFabric = palette.surface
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
        val desatFactor = if (colorFilter != null && tier == MeterTier.DANGER) 0.55f else 1f

        // Background aura disk & rim
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(auraBg.copy(alpha = 0.95f * desatFactor), auraBg.copy(alpha = 0.78f * desatFactor)),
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
        drawPath(bodyPath, color = attirePrimary.copy(alpha = desatFactor))
        drawPath(bodyPath, color = attireTrim.copy(alpha = 0.85f), style = Stroke(width = 1.6f))

        // Lapel / Collar trim
        val collarPath = Path().apply {
            moveTo(cx - radius * 0.22f, shoulderTopY + radius * 0.03f)
            lineTo(cx, shoulderTopY + radius * 0.38f)
            lineTo(cx + radius * 0.22f, shoulderTopY + radius * 0.03f)
        }
        drawPath(
            collarPath,
            color = attireTrim,
            style = Stroke(width = (radius * 0.07f).coerceAtLeast(1.6f), cap = StrokeCap.Round),
        )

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
            drawPath(ghutraPath, color = ghutraFabric)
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
            drawLine(
                color = hairDark,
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
            drawPath(hairPath, color = hairDark)
        }

        // Eyes & mood mouth
        val eyeY = headCy - headRy * 0.06f
        val eyeOffset = headRx * 0.36f
        drawCircle(color = featureDark, radius = (radius * 0.042f).coerceAtLeast(1.4f), center = Offset(cx - eyeOffset, eyeY))
        drawCircle(color = featureDark, radius = (radius * 0.042f).coerceAtLeast(1.4f), center = Offset(cx + eyeOffset, eyeY))

        val mouthY = headCy + headRy * 0.44f
        drawAvatarMouth(tier, cx, mouthY, headRx, headRy, featureDark)
        drawAvatarAccessory(
            accessory = customization.accessory,
            cx = cx,
            headCy = headCy,
            headRx = headRx,
            headRy = headRy,
            eyeY = eyeY,
            eyeOffset = eyeOffset,
            mouthY = mouthY,
            radius = radius,
            frameNeutral = frameNeutral,
            shadeDark = hairDark,
            attireTrim = attireTrim,
        )

        if (tier == MeterTier.DANGER) {
            drawCircle(
                color = palette.terracotta.copy(alpha = 0.22f),
                radius = radius * 0.96f,
                center = Offset(cx, cy),
            )
        }
    }
}

private fun DrawScope.drawAvatarMouth(
    tier: MeterTier,
    cx: Float,
    mouthY: Float,
    headRx: Float,
    headRy: Float,
    featureColor: Color,
) {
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
}

private fun DrawScope.drawAvatarAccessory(
    accessory: FounderAccessory,
    cx: Float,
    headCy: Float,
    headRx: Float,
    headRy: Float,
    eyeY: Float,
    eyeOffset: Float,
    mouthY: Float,
    radius: Float,
    frameNeutral: Color,
    shadeDark: Color,
    attireTrim: Color,
) {
    when (accessory) {
        FounderAccessory.NONE -> Unit
        FounderAccessory.ARCHITECT_GLASSES -> {
            val lensW = headRx * 0.56f
            val lensH = headRy * 0.34f
            val lensTop = eyeY - lensH * 0.5f
            drawRoundRect(
                color = frameNeutral,
                topLeft = Offset(cx - eyeOffset - lensW * 0.5f, lensTop),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 1.8f),
            )
            drawRoundRect(
                color = frameNeutral,
                topLeft = Offset(cx + eyeOffset - lensW * 0.5f, lensTop),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 1.8f),
            )
            drawLine(
                color = frameNeutral,
                start = Offset(cx - eyeOffset + lensW * 0.5f, eyeY),
                end = Offset(cx + eyeOffset - lensW * 0.5f, eyeY),
                strokeWidth = 1.6f,
            )
        }
        FounderAccessory.DESERT_SHADES -> {
            val lensW = headRx * 0.60f
            val lensH = headRy * 0.36f
            val lensTop = eyeY - lensH * 0.45f
            drawRoundRect(
                color = shadeDark,
                topLeft = Offset(cx - eyeOffset - lensW * 0.5f, lensTop),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(4f, 4f),
            )
            drawRoundRect(
                color = shadeDark,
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
                color = frameNeutral,
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(cx - headRx * 1.12f, headCy - headRy * 1.12f),
                size = Size(headRx * 2.24f, headRy * 2.1f),
                style = Stroke(width = 2.6f),
            )
            drawRoundRect(
                color = shadeDark,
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
}
