/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.music.LocalListenTogetherManager
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.DiscoMiniPlayerHeight
import com.metrolist.music.constants.SwipeSensitivityKey
import com.metrolist.music.constants.SwipeThumbnailKey
import com.metrolist.music.utils.rememberPreference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val DiscoSpinSpeed = 216f

private const val DiscoParkAngle = 70f

private const val DiscoGrooveStartAngle = 108f

private const val DiscoGrooveSweep = 35f

private val discoVinylColors = mutableMapOf<String, Color>()

private fun discoDominantColor(bitmap: Bitmap): Color {
    val swatch =
        Palette
            .from(bitmap)
            .maximumColorCount(16)
            .generate()
            .swatches
            .maxByOrNull { it.population } ?: return DiscoPalette.PanelLight
    val color = Color(swatch.rgb)
    val luminance = color.luminance()
    return when {
        luminance > 0.72f -> lerp(color, Color.Black, 0.3f)
        luminance < 0.04f -> lerp(color, Color.White, 0.14f)
        else -> color
    }
}

@Composable
fun rememberDiscoVinylColor(coverUrl: String?): State<Color> {
    val context = LocalContext.current
    var target by remember { mutableStateOf(coverUrl?.let { discoVinylColors[it] } ?: DiscoPalette.PanelLight) }
    LaunchedEffect(coverUrl) {
        if (coverUrl == null) {
            target = DiscoPalette.PanelLight
            return@LaunchedEffect
        }
        val cached = discoVinylColors[coverUrl]
        if (cached != null) {
            target = cached
            return@LaunchedEffect
        }
        val color =
            withContext(Dispatchers.IO) {
                runCatching {
                    val result =
                        context.imageLoader.execute(
                            ImageRequest
                                .Builder(context)
                                .data(coverUrl)
                                .allowHardware(false)
                                .build(),
                        )
                    result.image?.toBitmap()?.let(::discoDominantColor)
                }.getOrNull()
            }
        if (color != null) {
            if (discoVinylColors.size >= 48) discoVinylColors.clear()
            discoVinylColors[coverUrl] = color
            target = color
        }
    }
    return animateColorAsState(target, tween(600), label = "discoVinylColor")
}

@Composable
fun rememberVinylAngle(playing: Boolean): FloatState {
    val angle = remember { mutableFloatStateOf(0f) }
    val speed = remember { FloatArray(1) }
    LaunchedEffect(playing) {
        var last = 0L
        while (true) {
            val settled =
                withFrameNanos { now ->
                    val dt = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    last = now
                    speed[0] =
                        if (playing) {
                            (speed[0] + DiscoSpinSpeed * dt / 0.4f).coerceAtMost(DiscoSpinSpeed)
                        } else {
                            (speed[0] - DiscoSpinSpeed * dt / 0.8f).coerceAtLeast(0f)
                        }
                    angle.floatValue = (angle.floatValue + speed[0] * dt) % 360f
                    !playing && speed[0] == 0f
                }
            if (settled) break
        }
    }
    return angle
}

@Composable
fun DiscoTurntable(
    size: Dp,
    coverUrl: String?,
    playing: Boolean,
    level: () -> Float,
    modifier: Modifier = Modifier,
) {
    val vinylColor = rememberDiscoVinylColor(coverUrl)
    val angle = rememberVinylAngle(playing)
    val needle =
        animateFloatAsState(
            targetValue = if (playing) 1f else 0f,
            animationSpec = tween(550, easing = FastOutSlowInEasing),
            label = "discoNeedle",
        )
    val tape = rememberTapeProgress()
    Box(modifier = modifier.size(size * 1.22f, size)) {
        Canvas(modifier = Modifier.fillMaxSize()) { drawDiscoPlatter(level(), vinylColor.value) }
        Box(
            modifier =
                Modifier
                    .offset(x = size * 0.04f, y = size * 0.04f)
                    .size(size * 0.92f)
                    .graphicsLayer { rotationZ = angle.floatValue },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) { drawDiscoVinyl(vinylColor.value) }
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .align(Alignment.Center)
                        .fillMaxSize(0.38f)
                        .clip(CircleShape)
                        .background(DiscoPalette.Magenta)
                        .drawWithContent {
                            drawContent()
                            drawCircle(
                                Color.Black.copy(alpha = 0.55f),
                                radius = this.size.minDimension / 2f - 1.dp.toPx(),
                                style = Stroke(2.dp.toPx()),
                            )
                            drawCircle(DiscoPalette.Night, radius = this.size.minDimension * 0.07f)
                            drawCircle(
                                DiscoPalette.Silver.copy(alpha = 0.85f),
                                radius = this.size.minDimension * 0.07f,
                                style = Stroke(1.dp.toPx()),
                            )
                        },
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawDiscoGloss()
            val lift = needle.value
            val playAngle = DiscoGrooveStartAngle + DiscoGrooveSweep * tape.floatValue
            drawDiscoTonearm(DiscoParkAngle + (playAngle - DiscoParkAngle) * lift, lift)
        }
    }
}

private fun DrawScope.drawDiscoPlatter(
    level: Float,
    halo: Color,
) {
    val s = size.height
    val c = Offset(s * 0.5f, s * 0.5f)
    drawCircle(
        brush =
            Brush.radialGradient(
                colors = listOf(lerp(halo, Color.White, 0.2f).copy(alpha = 0.2f + 0.5f * level), Color.Transparent),
                center = c,
                radius = s * 0.66f,
            ),
        radius = s * 0.66f,
        center = c,
    )
    drawCircle(
        brush =
            Brush.linearGradient(
                listOf(DiscoPalette.Silver, DiscoPalette.Chrome, DiscoPalette.PanelDark),
                start = Offset(c.x - s * 0.48f, c.y - s * 0.48f),
                end = Offset(c.x + s * 0.48f, c.y + s * 0.48f),
            ),
        radius = s * 0.485f,
        center = c,
    )
    drawCircle(Color(0xFF07031A), radius = s * 0.472f, center = c)
}

private fun DrawScope.drawDiscoVinyl(color: Color) {
    val r = size.minDimension / 2f
    drawCircle(
        brush =
            Brush.radialGradient(
                0f to lerp(color, Color.Black, 0.12f),
                0.6f to color,
                1f to lerp(color, Color.Black, 0.5f),
                center = center,
                radius = r,
            ),
        radius = r,
    )
    val groove = Color.Black.copy(alpha = 0.22f)
    for (i in 0 until 14) {
        drawCircle(groove, radius = r * (0.44f + 0.52f * i / 13f), style = Stroke(r * 0.006f))
    }
    drawCircle(Color.White.copy(alpha = 0.1f), radius = r * 0.62f, style = Stroke(r * 0.012f))
    drawCircle(Color.White.copy(alpha = 0.1f), radius = r * 0.8f, style = Stroke(r * 0.012f))
    drawCircle(Color.Black.copy(alpha = 0.25f), radius = r * 0.41f)
    drawCircle(Color.Black.copy(alpha = 0.35f), radius = r * 0.985f, style = Stroke(r * 0.03f))
    drawArc(Color.White.copy(alpha = 0.08f), startAngle = -18f, sweepAngle = 36f, useCenter = true)
    drawArc(Color.White.copy(alpha = 0.08f), startAngle = 162f, sweepAngle = 36f, useCenter = true)
}

private fun DrawScope.drawDiscoGloss() {
    val s = size.height
    val c = Offset(s * 0.5f, s * 0.5f)
    drawCircle(
        brush =
            Brush.sweepGradient(
                0f to Color.Transparent,
                0.06f to Color.White.copy(alpha = 0.22f),
                0.12f to Color.Transparent,
                0.5f to Color.Transparent,
                0.56f to Color.White.copy(alpha = 0.22f),
                0.62f to Color.Transparent,
                1f to Color.Transparent,
                center = c,
            ),
        radius = s * 0.446f,
        center = c,
    )
}

private fun DrawScope.drawDiscoTonearm(
    angle: Float,
    lift: Float,
) {
    val s = size.height
    val r = s * 0.46f
    val pivot = Offset(s * 0.5f + r * 1.12f, s * 0.5f - r * 0.78f)
    val rad = angle * (PI.toFloat() / 180f)
    val dir = Offset(cos(rad), sin(rad))
    val tip = pivot + dir * (r * 0.8f)
    val headRad = rad + 0.26f
    val contact = tip + Offset(cos(headRad), sin(headRad)) * (r * 0.17f)
    val shadow = Offset(r * 0.05f, r * 0.07f) * (0.5f + 2f * (1f - lift))
    val shadowColor = Color.Black.copy(alpha = 0.35f)
    drawLine(shadowColor, pivot + shadow, tip + shadow, r * 0.07f, StrokeCap.Round)
    drawLine(shadowColor, tip + shadow, contact + shadow, r * 0.08f, StrokeCap.Round)
    drawLine(DiscoPalette.Chrome, pivot - dir * (r * 0.05f), pivot - dir * (r * 0.28f), r * 0.16f, StrokeCap.Butt)
    drawLine(DiscoPalette.Chrome, pivot, tip, r * 0.045f, StrokeCap.Round)
    drawLine(DiscoPalette.Silver, pivot, tip, r * 0.022f, StrokeCap.Round)
    drawLine(DiscoPalette.Magenta, tip, contact, r * 0.085f * (1f + 0.3f * (1f - lift)), StrokeCap.Round)
    drawCircle(Color.White.copy(alpha = 0.9f), radius = r * 0.02f, center = contact)
    drawCircle(DiscoPalette.Cyan.copy(alpha = lift * lift * 0.9f), radius = r * 0.045f, center = contact)
    drawCircle(
        brush = Brush.radialGradient(listOf(DiscoPalette.Silver, DiscoPalette.Chrome), center = pivot, radius = r * 0.15f),
        radius = r * 0.15f,
        center = pivot,
    )
    drawCircle(DiscoPalette.PanelDark, radius = r * 0.07f, center = pivot)
    drawCircle(DiscoPalette.Cyan, radius = r * 0.03f, center = pivot)
}

@Composable
private fun DiscoTransportKey(
    iconRes: Int,
    lit: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "discoKeyScale",
    )
    Box(
        modifier =
            Modifier
                .size(40.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.discoKey(CircleShape, pressed, lit, DiscoPalette.Magenta)
                .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun DiscoMiniPlayer(modifier: Modifier = Modifier) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val audio = rememberRetroAudio(isPlaying)
    val tape = rememberTapeProgress()
    val swipeSensitivity by rememberPreference(SwipeSensitivityKey, 0.73f)
    val swipeThumbnailPref by rememberPreference(SwipeThumbnailKey, true)
    val listenTogetherManager = LocalListenTogetherManager.current
    val isListenTogetherGuest = listenTogetherManager?.let { it.isInRoom && !it.isHost } ?: false
    val swipeEnabled = swipeThumbnailPref && !isListenTogetherGuest
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val settle = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow) }
    val autoThreshold =
        remember(swipeSensitivity) {
            (600 / (1f + exp(-(-11.44748 * swipeSensitivity + 9.04945)))).roundToInt()
        }
    val deckHeight = DiscoMiniPlayerHeight - 12.dp

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(DiscoMiniPlayerHeight)
                .clipToBounds()
                .pointerInput(swipeEnabled, swipeSensitivity) {
                    if (!swipeEnabled) return@pointerInput
                    var startTime = 0L
                    var travelled = 0f
                    detectHorizontalDragGestures(
                        onDragStart = {
                            startTime = System.currentTimeMillis()
                            travelled = 0f
                        },
                        onDragCancel = { scope.launch { offsetX.animateTo(0f, settle) } },
                        onHorizontalDrag = { _, amount ->
                            val drag = if (layoutDirection == LayoutDirection.Rtl) -amount else amount
                            val player = playerConnection.player
                            val canPrevious = player.previousMediaItemIndex != -1
                            val canNext = player.nextMediaItemIndex != -1
                            val toRight = drag > 0
                            val toLeft = drag < 0
                            val comingBack =
                                (toRight && !canPrevious && offsetX.value < 0) || (toLeft && !canNext && offsetX.value > 0)
                            if ((toLeft && canNext) || (toRight && canPrevious) || comingBack) {
                                travelled += abs(drag)
                                scope.launch { offsetX.snapTo(offsetX.value + drag) }
                            }
                        },
                        onDragEnd = {
                            val duration = System.currentTimeMillis() - startTime
                            val velocity = if (duration > 0) travelled / duration else 0f
                            val current = offsetX.value
                            val changeSong =
                                (abs(current) > 50f && velocity > (swipeSensitivity * -8.25f) + 8.5f) ||
                                    abs(current) > autoThreshold
                            if (changeSong) {
                                val player = playerConnection.player
                                if (current > 0 && player.previousMediaItemIndex != -1) {
                                    player.seekToPreviousMediaItem()
                                } else if (current <= 0 && player.nextMediaItemIndex != -1) {
                                    player.seekToNext()
                                }
                            }
                            scope.launch { offsetX.animateTo(0f, settle) }
                        },
                    )
                },
    ) {
        Row(
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(start = 12.dp, end = 12.dp, top = 6.dp)
                    .fillMaxWidth()
                    .height(deckHeight)
                    .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                    .discoPanel(RoundedCornerShape(28.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DiscoTurntable(
                size = deckHeight - 8.dp,
                coverUrl = mediaMetadata?.thumbnailUrl,
                playing = isPlaying,
                level = { audio.level },
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    text = mediaMetadata?.title.orEmpty(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = DiscoPalette.Silver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = mediaMetadata?.artists?.joinToString { it.name }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = DiscoPalette.Chrome,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .drawBehind {
                                drawRect(
                                    Brush.horizontalGradient(
                                        listOf(DiscoPalette.Magenta, DiscoPalette.Cyan),
                                        endX = size.width,
                                    ),
                                    size = Size(size.width * tape.floatValue, size.height),
                                )
                            },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiscoTransportKey(
                    iconRes = if (isPlaying) R.drawable.pause else R.drawable.play,
                    lit = isPlaying,
                    enabled = true,
                    onClick = playerConnection::togglePlayPause,
                )
                DiscoTransportKey(
                    iconRes = R.drawable.skip_next,
                    lit = false,
                    enabled = canSkipNext,
                    onClick = playerConnection::seekToNext,
                )
            }
        }
    }
}

@Composable
fun DiscoPlayerTurntable(modifier: Modifier = Modifier) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val audio = rememberRetroAudio(isPlaying)
    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val s = minOf((maxWidth - 24.dp) / 1.32f, (maxHeight - 8.dp) / 1.1f, 380.dp).coerceAtLeast(120.dp)
        Box(
            modifier =
                Modifier
                    .graphicsLayer {
                        val scale = 1f + 0.012f * audio.beat
                        scaleX = scale
                        scaleY = scale
                    }.discoPanel(RoundedCornerShape(s * 0.12f))
                    .padding(s * 0.05f),
        ) {
            DiscoTurntable(
                size = s,
                coverUrl = mediaMetadata?.thumbnailUrl,
                playing = isPlaying,
                level = { audio.level },
            )
        }
    }
}
