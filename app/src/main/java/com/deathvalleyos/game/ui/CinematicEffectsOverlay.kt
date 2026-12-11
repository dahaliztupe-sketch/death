package com.deathvalleyos.game.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.state.CinematicEventKind
import com.deathvalleyos.game.state.CinematicMoment
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class CinematicSparkle(
    val angleRad: Float,
    val maxRadiusRatio: Float,
    val sizeDp: Float,
    val colorBucket: Int,
    val isStarFlare: Boolean,
    val spinOffset: Float,
)

@Composable
fun CinematicEffectsOverlay(
    moment: CinematicMoment?,
    reducedMotion: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current

    Box(modifier = modifier.fillMaxSize()) {
        if (moment != null && !reducedMotion) {
            val fxProgress = remember(moment.id) { Animatable(0f) }
            val shimmerProgress = remember(moment.id) { Animatable(0f) }

            LaunchedEffect(moment.id) {
                fxProgress.snapTo(0f)
                shimmerProgress.snapTo(0f)
                fxProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1_650, easing = FastOutSlowInEasing),
                )
            }
            LaunchedEffect(moment.id) {
                shimmerProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1_150, easing = LinearEasing),
                )
            }

            val particles = remember(moment.id) {
                List(44) { idx ->
                    val frac = idx / 44f
                    val jitter = ((idx * 37 + 13) % 100) / 100f
                    CinematicSparkle(
                        angleRad = (frac * 2f * PI.toFloat()) + (jitter * 0.28f),
                        maxRadiusRatio = 0.24f + (jitter * 0.56f),
                        sizeDp = 3.2f + (idx % 4) * 1.6f,
                        colorBucket = idx % 3,
                        isStarFlare = idx % 3 == 0,
                        spinOffset = jitter * PI.toFloat(),
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("cinematic_fx_canvas"),
            ) {
                val t = fxProgress.value
                val envelope = if (t < 0.18f) (t / 0.18f) else (1f - (t - 0.18f) / 0.82f).coerceIn(0f, 1f)
                val fadeOut = (1f - t).coerceIn(0f, 1f)
                if (fadeOut > 0.015f) {
                    val origin = Offset(size.width * 0.5f, size.height * 0.15f)
                    val maxDim = size.minDimension.coerceAtLeast(1f)
                    val primaryAccent = if (moment.isCritical) palette.terracotta else palette.goldGlow
                    val secondaryAccent = when (moment.kind) {
                        CinematicEventKind.BOARD_CAPITAL_RAISED -> palette.teal
                        CinematicEventKind.CRISIS_AVERTED -> palette.teal
                        CinematicEventKind.MILESTONE_ACHIEVED -> palette.goldGlow
                        CinematicEventKind.ECONOMIC_SHOCK_RESOLVED -> palette.amber
                        CinematicEventKind.FATEFUL_DECISION -> if (moment.isCritical) palette.terracotta else palette.primary
                    }

                    // 1. Atmospheric screen-edge radial vignette & spotlight bloom
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryAccent.copy(alpha = 0.22f * envelope),
                                secondaryAccent.copy(alpha = 0.09f * envelope),
                                Color.Transparent,
                                primaryAccent.copy(alpha = (if (moment.isCritical) 0.24f else 0.14f) * envelope),
                            ),
                            center = origin,
                            radius = size.maxDimension * 0.85f,
                        ),
                    )

                    // 2. Top-to-bottom luxurious dramatic light curtain
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryAccent.copy(alpha = 0.18f * envelope),
                                Color.Transparent,
                                Color.Transparent,
                                primaryAccent.copy(alpha = 0.12f * envelope),
                            ),
                        ),
                    )

                    // 3. Radial executive light rays rotating slowly from focal origin
                    val rayCount = 12
                    val baseAngle = t * 0.35f
                    for (rIdx in 0 until rayCount) {
                        val theta = baseAngle + (rIdx * 2f * PI.toFloat() / rayCount)
                        val rayLen = maxDim * (0.25f + 0.38f * t)
                        val endPt = Offset(
                            origin.x + cos(theta) * rayLen,
                            origin.y + sin(theta) * rayLen * 0.72f,
                        )
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    primaryAccent.copy(alpha = 0.28f * fadeOut),
                                    Color.Transparent,
                                ),
                                start = origin,
                                end = endPt,
                            ),
                            start = origin,
                            end = endPt,
                            strokeWidth = if (rIdx % 2 == 0) 3.dp.toPx() else 1.5.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }

                    // 4. Three staggered expanding shockwave rings
                    for (ringIdx in 0..2) {
                        val ringT = ((t - ringIdx * 0.11f) / 0.89f).coerceIn(0f, 1f)
                        if (ringT > 0f && ringT < 1f) {
                            val ringAlpha = ((1f - ringT) * 0.62f).coerceIn(0f, 1f)
                            val radius = maxDim * (0.07f + ringT * (0.62f + ringIdx * 0.16f))
                            drawCircle(
                                color = (if (ringIdx == 1) secondaryAccent else primaryAccent).copy(alpha = ringAlpha),
                                radius = radius,
                                center = origin,
                                style = Stroke(width = (4.dp.toPx() - ringIdx * 0.9f.dp.toPx()).coerceAtLeast(1.dp.toPx())),
                            )
                        }
                    }

                    // 5. Star-flare & golden bokeh confetti particles
                    particles.forEach { p ->
                        val travel = maxDim * p.maxRadiusRatio * t
                        val gravityDrop = 28.dp.toPx() * t * t
                        val cx = origin.x + cos(p.angleRad) * travel
                        val cy = origin.y + sin(p.angleRad) * travel * 0.74f + gravityDrop
                        val particleColor = when (p.colorBucket) {
                            0 -> palette.goldGlow
                            1 -> secondaryAccent
                            else -> palette.amber
                        }.copy(alpha = fadeOut * 0.94f)
                        val radiusPx = (p.sizeDp * (1f - 0.30f * t)).dp.toPx()

                        if (p.isStarFlare) {
                            val rot = p.spinOffset + t * 2.2f
                            val arm = radiusPx * 1.9f
                            val inner = radiusPx * 0.48f
                            val starPath = Path()
                            for (ptIdx in 0 until 8) {
                                val a = rot + ptIdx * (PI.toFloat() / 4f)
                                val dist = if (ptIdx % 2 == 0) arm else inner
                                val px = cx + cos(a) * dist
                                val py = cy + sin(a) * dist
                                if (ptIdx == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
                            }
                            starPath.close()
                            drawPath(path = starPath, color = particleColor)
                        } else {
                            drawCircle(
                                color = particleColor,
                                radius = radiusPx,
                                center = Offset(cx, cy),
                            )
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = moment,
            transitionSpec = {
                if (reducedMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (
                        fadeIn(tween(260)) +
                            slideInVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) { -it / 2 } +
                            scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                        ) togetherWith (
                        fadeOut(tween(210)) + slideOutVertically(tween(210)) { -it / 2 }
                        )
                }
            },
            label = "cinematicBannerTransition",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 540.dp),
        ) { active ->
            if (active != null) {
                val sheenX = remember(active.id) { Animatable(-0.4f) }
                LaunchedEffect(active.id, reducedMotion) {
                    if (!reducedMotion) {
                        sheenX.snapTo(-0.4f)
                        sheenX.animateTo(1.4f, animationSpec = tween(durationMillis = 1_100, easing = FastOutSlowInEasing))
                    }
                }

                val containerBg = if (active.isCritical) palette.terracotta else palette.steelHeader
                val titleColor = if (active.isCritical) palette.onPrimary else palette.goldGlow
                val bodyColor = if (active.isCritical) palette.onPrimary else palette.onSteel
                val icon = when (active.kind) {
                    CinematicEventKind.FATEFUL_DECISION -> if (active.isCritical) Icons.Filled.Warning else Icons.Filled.Star
                    CinematicEventKind.ECONOMIC_SHOCK_RESOLVED -> Icons.Filled.Warning
                    CinematicEventKind.CRISIS_AVERTED -> Icons.Filled.CheckCircle
                    CinematicEventKind.BOARD_CAPITAL_RAISED -> Icons.Filled.AccountBalance
                    CinematicEventKind.MILESTONE_ACHIEVED -> Icons.Filled.EmojiEvents
                }

                Surface(
                    color = containerBg,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(2.dp, palette.goldGlow),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cinematic_milestone_banner"),
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        // Diagonal specular metallic gold light sweep across banner
                        if (!reducedMotion) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val sweepCenter = size.width * sheenX.value
                                val bandHalf = size.width * 0.22f
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            palette.goldGlow.copy(alpha = 0.24f),
                                            palette.specularHighlight.copy(alpha = 0.18f),
                                            Color.Transparent,
                                        ),
                                        start = Offset(sweepCenter - bandHalf, 0f),
                                        end = Offset(sweepCenter + bandHalf, size.height),
                                    ),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.surface.copy(alpha = 0.16f))
                                    .border(1.5.dp, palette.goldGlow, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = palette.goldGlow,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = active.titleAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = titleColor,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = active.subtitleAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = bodyColor,
                                )
                                if (!active.impactBadgeAr.isNullOrBlank()) {
                                    Surface(
                                        color = palette.surface.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, palette.goldGlow.copy(alpha = 0.8f)),
                                        modifier = Modifier.testTag("cinematic_impact_badge"),
                                    ) {
                                        Text(
                                            text = active.impactBadgeAr,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active.isCritical) palette.onPrimary else palette.goldGlow,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("cinematic_dismiss_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "إغلاق التنبيه",
                                    tint = bodyColor,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
