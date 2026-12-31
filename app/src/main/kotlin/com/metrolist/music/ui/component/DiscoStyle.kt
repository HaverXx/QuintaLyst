/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import java.util.Random
import kotlin.math.PI
import kotlin.math.sin

val LocalDiscoStyle = compositionLocalOf { false }

object DiscoPalette {
    val Night = Color(0xFF0A0520)
    val Glow = Color(0xFF2B1070)
    val Panel = Color(0xFF1B0F42)
    val PanelLight = Color(0xFF34207A)
    val PanelDark = Color(0xFF0F0828)
    val Magenta = Color(0xFFFF2BD6)
    val Cyan = Color(0xFF2BF0FF)
    val Yellow = Color(0xFFFFE53D)
    val Silver = Color(0xFFE8EBFA)
    val Chrome = Color(0xFF9AA0C4)
}

private val DiscoRim =
    Brush.linearGradient(listOf(DiscoPalette.Magenta.copy(alpha = 0.9f), DiscoPalette.Cyan.copy(alpha = 0.9f)))

private val DiscoRaisedEdge =
    Brush.verticalGradient(listOf(DiscoPalette.Silver.copy(alpha = 0.85f), DiscoPalette.Chrome.copy(alpha = 0.35f)))

private val DiscoPressedEdge = Brush.verticalGradient(listOf(DiscoPalette.Cyan, DiscoPalette.Magenta))

private val DiscoRaisedFace = Brush.verticalGradient(listOf(DiscoPalette.PanelLight, DiscoPalette.Panel))

private val DiscoPressedFace = Brush.verticalGradient(listOf(DiscoPalette.PanelDark, DiscoPalette.Panel))

fun Modifier.discoPanel(
    shape: Shape,
    fill: Color = DiscoPalette.Panel,
): Modifier =
    this
        .clip(shape)
        .background(Brush.verticalGradient(listOf(lerp(fill, DiscoPalette.PanelLight, 0.55f), fill)))
        .border(1.5.dp, DiscoRim, shape)

fun Modifier.discoKey(
    shape: Shape,
    pressed: Boolean,
    lit: Boolean = false,
    litColor: Color = DiscoPalette.Magenta,
    led: Boolean = false,
    ledColor: Color = DiscoPalette.Cyan,
): Modifier =
    this
        .clip(shape)
        .background(
            when {
                lit -> Brush.verticalGradient(discoLitFace(litColor))
                pressed -> DiscoPressedFace
                else -> DiscoRaisedFace
            },
        ).border(
            1.5.dp,
            when {
                lit -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.9f), litColor))
                pressed -> DiscoPressedEdge
                else -> DiscoRaisedEdge
            },
            shape,
        ).drawWithCache {
            val shine =
                Brush.linearGradient(
                    0f to Color.White.copy(alpha = 0.16f),
                    0.5f to Color.Transparent,
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
            onDrawBehind {
                drawRect(shine)
                if (led) {
                    drawCircle(
                        ledColor,
                        radius = 2.5.dp.toPx(),
                        center = Offset(size.width - 9.dp.toPx(), 9.dp.toPx()),
                    )
                }
            }
        }

private fun discoLitFace(color: Color): List<Color> {
    val luminance = color.luminance()
    val base = if (luminance > 0.35f) lerp(color, Color.Black, (1f - 0.35f / luminance).coerceIn(0f, 0.7f)) else color
    return listOf(lerp(base, Color.White, 0.22f), base)
}

fun Modifier.discoDeck(): Modifier {
    val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(listOf(DiscoPalette.PanelLight, DiscoPalette.Panel, DiscoPalette.PanelDark)),
        ).border(
            1.5.dp,
            Brush.verticalGradient(listOf(DiscoPalette.Magenta, DiscoPalette.Cyan.copy(alpha = 0f))),
            shape,
        )
}

@Composable
fun DiscoBackground(modifier: Modifier = Modifier) {
    val phase =
        rememberInfiniteTransition(label = "discoBeams").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing)),
            label = "discoBeamsPhase",
        )
    Box(
        modifier =
            modifier
                .background(DiscoPalette.Night)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val glow =
                        Brush.radialGradient(
                            colors = listOf(DiscoPalette.Glow, DiscoPalette.Night),
                            center = Offset(w * 0.5f, h * 0.3f),
                            radius = size.maxDimension * 0.75f,
                        )
                    val floor =
                        Brush.radialGradient(
                            colors = listOf(DiscoPalette.Magenta.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(w * 0.5f, h * 1.02f),
                            radius = w * 0.9f,
                        )
                    val beams =
                        listOf(DiscoPalette.Magenta, DiscoPalette.Cyan, DiscoPalette.Yellow).map {
                            Brush.verticalGradient(
                                listOf(it.copy(alpha = 0.2f), Color.Transparent),
                                startY = 0f,
                                endY = h * 0.85f,
                            )
                        }
                    val path = Path()
                    onDrawBehind {
                        drawRect(glow)
                        drawRect(floor)
                        val t = phase.value
                        for (i in 0 until 3) {
                            val sway = sin((t + i / 3f) * 2f * PI.toFloat())
                            val originX = w * (0.2f + 0.3f * i)
                            val baseX = originX + sway * w * 0.28f
                            val spread = w * 0.11f
                            path.reset()
                            path.moveTo(originX - w * 0.015f, 0f)
                            path.lineTo(originX + w * 0.015f, 0f)
                            path.lineTo(baseX + spread, h * 0.85f)
                            path.lineTo(baseX - spread, h * 0.85f)
                            path.close()
                            drawPath(path, beams[i])
                        }
                    }
                },
    )
}

@Composable
fun DiscoPlayerBackground(
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val wallpaper = LocalRetroWallpaper.current
    Box(modifier = modifier.fillMaxSize().background(DiscoPalette.Night)) {
        if (active) {
            when {
                wallpaper?.path != null ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        AppWallpaper(path = wallpaper.path, opacity = wallpaper.opacity, blur = wallpaper.blur, backdrop = null)
                        Box(
                            modifier =
                                Modifier.fillMaxSize().background(
                                    Brush.verticalGradient(
                                        listOf(
                                            DiscoPalette.Night.copy(alpha = 0.45f),
                                            DiscoPalette.Glow.copy(alpha = 0.3f),
                                            DiscoPalette.Night.copy(alpha = 0.7f),
                                        ),
                                    ),
                                ),
                        )
                    }
                wallpaper?.solid != null -> Box(modifier = Modifier.fillMaxSize().background(wallpaper.solid))
                else -> DiscoBackground(modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Immutable
private class DiscoStar(
    val x: Float,
    val y: Float,
    val phase: Float,
    val speed: Int,
    val size: Float,
    val color: Color,
)

@Composable
fun DiscoSparkleOverlay(modifier: Modifier = Modifier) {
    val phase =
        rememberInfiniteTransition(label = "discoSparkle").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
            label = "discoSparklePhase",
        )
    val stars =
        remember {
            val random = Random(90)
            val colors = listOf(Color.White, DiscoPalette.Cyan, DiscoPalette.Magenta)
            List(26) {
                DiscoStar(
                    x = random.nextFloat(),
                    y = random.nextFloat(),
                    phase = random.nextFloat(),
                    speed = 1 + random.nextInt(3),
                    size = 0.6f + random.nextFloat(),
                    color = colors[it % colors.size],
                )
            }
        }
    Canvas(modifier = modifier.fillMaxSize()) {
        val t = phase.value
        val unit = 4.dp.toPx()
        val stroke = 1.2.dp.toPx()
        stars.forEach { star ->
            val twinkle = sin((t * star.speed + star.phase) * 2f * PI.toFloat()) * 0.5f + 0.5f
            val alpha = twinkle * twinkle * 0.85f
            if (alpha > 0.03f) {
                val radius = unit * star.size * twinkle
                val cx = star.x * size.width
                val cy = star.y * size.height
                val color = star.color.copy(alpha = alpha)
                drawLine(color, Offset(cx - radius, cy), Offset(cx + radius, cy), stroke)
                drawLine(color, Offset(cx, cy - radius), Offset(cx, cy + radius), stroke)
                drawCircle(color, radius = stroke * 1.2f, center = Offset(cx, cy))
            }
        }
    }
}
