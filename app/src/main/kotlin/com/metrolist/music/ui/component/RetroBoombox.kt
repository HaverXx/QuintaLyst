/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.RetroBoomboxColorKey
import com.metrolist.music.constants.RetroBoomboxHandleKey
import com.metrolist.music.constants.RetroBoomboxLedKey
import com.metrolist.music.constants.RetroBoomboxPulseKey
import com.metrolist.music.constants.RetroBoomboxStyleKey
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import kotlin.math.ceil
import kotlin.math.sin
import kotlinx.coroutines.flow.first

enum class RetroBoomboxStyle(
    @StringRes val nameRes: Int,
) {
    CLASSIC(R.string.retro_boombox_classic),
    BLACK_SQUARE(R.string.retro_boombox_black_square),
    MOVIE(R.string.retro_boombox_movie),
    WOOD(R.string.retro_boombox_wood),
    NEON(R.string.retro_boombox_neon),
    MINT(R.string.retro_boombox_mint),
    NONE(R.string.retro_boombox_none),
}

enum class RetroBoomboxLed(
    @StringRes val nameRes: Int,
    val color: Color?,
) {
    STYLE(R.string.retro_boombox_led_style, null),
    SPECTRUM(R.string.retro_boombox_led_spectrum, null),
    GREEN(R.string.palette_green, Color(0xFF7CFFB2)),
    CYAN(R.string.palette_cyan, Color(0xFF4DE8FF)),
    PINK(R.string.palette_rose, Color(0xFFFF4DA6)),
    AMBER(R.string.palette_amber, Color(0xFFFFB347)),
    WHITE(R.string.retro_boombox_led_white, Color(0xFFF2F2F2)),
}

val RetroBoomboxColors =
    listOf(
        0xFFC62828.toInt(),
        0xFFEF6C00.toInt(),
        0xFFF9A825.toInt(),
        0xFF2E7D32.toInt(),
        0xFF00796B.toInt(),
        0xFF1565C0.toInt(),
        0xFF6A1B9A.toInt(),
        0xFFD81B60.toInt(),
        0xFFECECF0.toInt(),
        0xFF1B1B1F.toInt(),
    )

@Immutable
private data class BoomboxSpec(
    val bodyTop: Color,
    val bodyBottom: Color,
    val outline: Color,
    val panel: Color,
    val coneCenter: Color,
    val coneEdge: Color,
    val ring: Color,
    val handle: Color,
    val trim: Color,
    val keyTop: Color,
    val keyBottom: Color,
    val display: Color,
    val corner: Float,
    val square: Boolean,
    val wood: Boolean,
    val stripe: Color?,
    val glow: Color?,
    val led: RetroBoomboxLed,
)

private fun boomboxSpec(
    style: RetroBoomboxStyle,
    color: Int,
    led: RetroBoomboxLed,
): BoomboxSpec {
    val base =
        when (style) {
            RetroBoomboxStyle.CLASSIC, RetroBoomboxStyle.NONE ->
                BoomboxSpec(
                    bodyTop = Color(0xFFB9BBC1),
                    bodyBottom = Color(0xFF6B6D74),
                    outline = Color(0xFF25252A),
                    panel = Color(0xFF0C0C0F),
                    coneCenter = Color(0xFF4A4A52),
                    coneEdge = Color(0xFF111114),
                    ring = Color(0xFF6A6A73),
                    handle = Color(0xFF101013),
                    trim = RetroPalette.Metal,
                    keyTop = Color(0xFF55555C),
                    keyBottom = Color(0xFF26262B),
                    display = Color(0xFF07110D),
                    corner = 0.05f,
                    square = false,
                    wood = false,
                    stripe = null,
                    glow = null,
                    led = RetroBoomboxLed.SPECTRUM,
                )
            RetroBoomboxStyle.BLACK_SQUARE ->
                BoomboxSpec(
                    bodyTop = Color(0xFF34343A),
                    bodyBottom = Color(0xFF0E0E11),
                    outline = Color(0xFF000000),
                    panel = Color(0xFF050507),
                    coneCenter = Color(0xFF2E2E34),
                    coneEdge = Color(0xFF0A0A0C),
                    ring = Color(0xFF5A5A63),
                    handle = Color(0xFF000000),
                    trim = Color(0xFF6B6D74),
                    keyTop = Color(0xFF3A3A40),
                    keyBottom = Color(0xFF141417),
                    display = Color(0xFF020504),
                    corner = 0.012f,
                    square = true,
                    wood = false,
                    stripe = null,
                    glow = null,
                    led = RetroBoomboxLed.CYAN,
                )
            RetroBoomboxStyle.MOVIE ->
                BoomboxSpec(
                    bodyTop = Color(0xFF4A4A50),
                    bodyBottom = Color(0xFF17171A),
                    outline = Color(0xFFD0D2D8),
                    panel = Color(0xFF8D8F97),
                    coneCenter = Color(0xFF2A2A2F),
                    coneEdge = Color(0xFF050506),
                    ring = Color(0xFFC62828),
                    handle = Color(0xFFD0D2D8),
                    trim = Color(0xFFD0D2D8),
                    keyTop = Color(0xFF6B6D74),
                    keyBottom = Color(0xFF2A2A2F),
                    display = Color(0xFF07110D),
                    corner = 0.03f,
                    square = false,
                    wood = false,
                    stripe = Color(0xFFC62828),
                    glow = null,
                    led = RetroBoomboxLed.SPECTRUM,
                )
            RetroBoomboxStyle.WOOD ->
                BoomboxSpec(
                    bodyTop = Color(0xFF9A6A3E),
                    bodyBottom = Color(0xFF4A2E18),
                    outline = Color(0xFF241408),
                    panel = Color(0xFF2A1A10),
                    coneCenter = Color(0xFF5A4636),
                    coneEdge = Color(0xFF1A120C),
                    ring = Color(0xFFC9A66B),
                    handle = Color(0xFF2A1A10),
                    trim = Color(0xFFC9A66B),
                    keyTop = Color(0xFFD8C8A0),
                    keyBottom = Color(0xFF8A7650),
                    display = Color(0xFF120A04),
                    corner = 0.04f,
                    square = false,
                    wood = true,
                    stripe = null,
                    glow = null,
                    led = RetroBoomboxLed.AMBER,
                )
            RetroBoomboxStyle.NEON ->
                BoomboxSpec(
                    bodyTop = Color(0xFF1F1238),
                    bodyBottom = Color(0xFF0A0618),
                    outline = Color(0xFFFF2E9A),
                    panel = Color(0xFF0B0618),
                    coneCenter = Color(0xFF3A1A5A),
                    coneEdge = Color(0xFF0E0820),
                    ring = Color(0xFF2EE6FF),
                    handle = Color(0xFFFF2E9A),
                    trim = Color(0xFF2EE6FF),
                    keyTop = Color(0xFF3A1A5A),
                    keyBottom = Color(0xFF160B2A),
                    display = Color(0xFF05020D),
                    corner = 0.05f,
                    square = false,
                    wood = false,
                    stripe = null,
                    glow = Color(0xFFFF2E9A),
                    led = RetroBoomboxLed.PINK,
                )
            RetroBoomboxStyle.MINT ->
                BoomboxSpec(
                    bodyTop = Color(0xFFA8EBD8),
                    bodyBottom = Color(0xFF5CB8A2),
                    outline = Color(0xFF2F6F60),
                    panel = Color(0xFF2A4A44),
                    coneCenter = Color(0xFF557A73),
                    coneEdge = Color(0xFF1A2E2A),
                    ring = Color(0xFFE8FFF7),
                    handle = Color(0xFFFF8FA3),
                    trim = Color(0xFFFFFFFF),
                    keyTop = Color(0xFFFFFFFF),
                    keyBottom = Color(0xFFBFD8D0),
                    display = Color(0xFF0B1A16),
                    corner = 0.09f,
                    square = false,
                    wood = false,
                    stripe = null,
                    glow = null,
                    led = RetroBoomboxLed.GREEN,
                )
        }
    val tinted =
        when {
            color == 0 -> base
            style == RetroBoomboxStyle.NEON ->
                Color(color).let {
                    base.copy(
                        bodyTop = lerp(it, Color.Black, 0.75f),
                        bodyBottom = lerp(it, Color.Black, 0.92f),
                        outline = it,
                        handle = it,
                        glow = it,
                    )
                }
            else ->
                Color(color).let {
                    base.copy(
                        bodyTop = lerp(it, Color.White, 0.22f),
                        bodyBottom = lerp(it, Color.Black, 0.38f),
                        outline = lerp(it, Color.Black, 0.8f),
                    )
                }
        }
    return if (led == RetroBoomboxLed.STYLE) tinted else tinted.copy(led = led)
}

private fun ledSegmentColor(
    led: RetroBoomboxLed,
    segment: Int,
): Color {
    val single = led.color ?: return if (segment >= 4) RetroPalette.Red else if (segment == 3) RetroPalette.Amber else RetroPalette.Phosphor
    return if (segment >= 4) lerp(single, Color.White, 0.45f) else single
}

@Composable
fun RetroBoombox(modifier: Modifier = Modifier) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val audio = rememberRetroAudio(isPlaying)
    val angle = rememberReelAngle(isPlaying, audio)
    val tape = rememberTapeProgress()
    val sheetProgress = LocalRetroSheetProgress.current
    val style by rememberEnumPreference(RetroBoomboxStyleKey, RetroBoomboxStyle.CLASSIC)
    val bodyColor by rememberPreference(RetroBoomboxColorKey, 0)
    val led by rememberEnumPreference(RetroBoomboxLedKey, RetroBoomboxLed.STYLE)
    val showHandle by rememberPreference(RetroBoomboxHandleKey, true)
    val pulse by rememberPreference(RetroBoomboxPulseKey, true)
    val spec = remember(style, bodyColor, led) { boomboxSpec(style, bodyColor, led) }
    val insert = remember { Animatable(0f) }

    LaunchedEffect(sheetProgress) {
        snapshotFlow { sheetProgress() >= 0.999f }.first { it }
        insert.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
    }

    if (style == RetroBoomboxStyle.NONE) {
        BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val cassetteWidth = minOf(maxWidth - 32.dp, 380.dp, maxHeight * 0.9f).coerceAtLeast(160.dp)
            val barsModifier = Modifier.width(cassetteWidth).height(cassetteWidth * 0.2f)
            Column(
                modifier =
                    Modifier.graphicsLayer {
                        val scale = if (pulse) 1f + 0.012f * audio.beat else 1f
                        scaleX = scale
                        scaleY = scale
                        alpha = insert.value
                        translationY = (1f - insert.value) * size.height * 0.15f
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RetroBars(audio, led, true, barsModifier)
                Spacer(modifier = Modifier.height(cassetteWidth * 0.04f))
                RetroCassette(
                    width = cassetteWidth,
                    title = mediaMetadata?.title.orEmpty(),
                    artist = mediaMetadata?.artists?.joinToString { it.name }.orEmpty(),
                    coverUrl = mediaMetadata?.thumbnailUrl,
                    tape = { tape.floatValue },
                    reelAngle = { angle.floatValue },
                )
                Spacer(modifier = Modifier.height(cassetteWidth * 0.04f))
                RetroBars(audio, led, false, barsModifier)
            }
        }
        return
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val bodyWidth = minOf(maxWidth - 24.dp, maxHeight / 0.64f, 460.dp).coerceAtLeast(180.dp)
        val handleHeight = bodyWidth * 0.06f
        val bodyHeight = bodyWidth * 0.56f
        val windowWidth = bodyWidth * 0.38f
        val windowHeight = bodyWidth * 0.27f
        Box(
            modifier =
                Modifier
                    .size(bodyWidth, handleHeight + bodyHeight)
                    .graphicsLayer {
                        val scale = if (pulse) 1f + 0.012f * audio.beat else 1f
                        scaleX = scale
                        scaleY = scale
                    },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) { drawBoomboxBody(spec, audio, handleHeight.toPx(), showHandle, pulse) }
            Box(
                modifier =
                    Modifier
                        .offset(x = bodyWidth * 0.31f, y = handleHeight + bodyWidth * 0.14f)
                        .size(windowWidth, windowHeight)
                        .clip(RoundedCornerShape(bodyWidth * 0.015f)),
                contentAlignment = Alignment.Center,
            ) {
                RetroCassette(
                    width = windowWidth * 0.96f,
                    title = mediaMetadata?.title.orEmpty(),
                    artist = mediaMetadata?.artists?.joinToString { it.name }.orEmpty(),
                    coverUrl = mediaMetadata?.thumbnailUrl,
                    tape = { tape.floatValue },
                    reelAngle = { angle.floatValue },
                    modifier =
                        Modifier.graphicsLayer {
                            translationY = (1f - insert.value) * size.height * 1.2f
                        },
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) { drawBoomboxFront(spec, handleHeight.toPx()) }
        }
    }
}

@Composable
private fun RetroBars(
    audio: RetroAudioState,
    led: RetroBoomboxLed,
    upward: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val spectrum =
        remember(upward) {
            val colors = listOf(RetroPalette.Red, RetroPalette.Amber, RetroPalette.Phosphor)
            Brush.verticalGradient(if (upward) colors else colors.reversed())
        }
    Canvas(modifier = modifier) {
        val count = 28
        val gap = size.width * 0.012f
        val barWidth = (size.width - gap * (count - 1)) / count
        val flat = led.color ?: accent
        repeat(count) { i ->
            val mix = i / (count - 1f)
            val value =
                ((audio.bass + (audio.level - audio.bass) * mix) * (0.7f + 0.3f * sin(audio.clock * 7f + i * 1.7f)))
                    .coerceIn(0f, 1f)
            val barHeight = maxOf(size.height * value, barWidth)
            val topLeft = Offset(i * (barWidth + gap), if (upward) size.height - barHeight else 0f)
            if (led == RetroBoomboxLed.SPECTRUM) {
                drawRoundRect(spectrum, topLeft, Size(barWidth, barHeight), CornerRadius(barWidth / 2f))
            } else {
                drawRoundRect(flat, topLeft, Size(barWidth, barHeight), CornerRadius(barWidth / 2f))
            }
        }
    }
}

@Composable
fun RetroBoomboxPreview(
    style: RetroBoomboxStyle,
    color: Int,
    led: RetroBoomboxLed,
    modifier: Modifier = Modifier,
) {
    val spec = remember(style, color, led) { boomboxSpec(style, color, led) }
    val audio =
        remember {
            RetroAudioState().apply {
                level = 0.55f
                bass = 0.4f
                clock = 1.3f
            }
        }
    if (style == RetroBoomboxStyle.NONE) {
        val bar = MaterialTheme.colorScheme.primary
        Canvas(modifier = modifier.aspectRatio(1f / 0.62f)) {
            val cassetteWidth = size.width * 0.72f
            val cassetteHeight = cassetteWidth / 1.65f
            val left = (size.width - cassetteWidth) / 2f
            val top = (size.height - cassetteHeight) / 2f
            drawRoundRect(RetroPalette.Cream, Offset(left, top), Size(cassetteWidth, cassetteHeight), CornerRadius(cassetteWidth * 0.04f))
            drawCircle(RetroPalette.Ink, cassetteHeight * 0.14f, Offset(left + cassetteWidth * 0.32f, top + cassetteHeight * 0.62f))
            drawCircle(RetroPalette.Ink, cassetteHeight * 0.14f, Offset(left + cassetteWidth * 0.68f, top + cassetteHeight * 0.62f))
            val count = 14
            val gap = cassetteWidth * 0.015f
            val barWidth = (cassetteWidth - gap * (count - 1)) / count
            repeat(count) { i ->
                val barHeight = top * (0.25f + 0.6f * ((i * 5) % 7) / 6f)
                val x = left + i * (barWidth + gap)
                drawRect(bar, Offset(x, top - gap - barHeight), Size(barWidth, barHeight))
                drawRect(bar, Offset(x, top + cassetteHeight + gap), Size(barWidth, barHeight))
            }
        }
        return
    }
    Canvas(modifier = modifier.aspectRatio(1f / 0.62f)) {
        val handleHeight = size.width * 0.06f
        drawBoomboxBody(spec, audio, handleHeight, true, true)
        drawBoomboxFront(spec, handleHeight)
    }
}

private fun DrawScope.drawDriver(
    spec: BoomboxSpec,
    center: Offset,
    radius: Float,
    stroke: Float,
) {
    val rim = lerp(spec.panel, Color.White, 0.08f)
    val cone = Brush.radialGradient(listOf(spec.coneCenter, spec.coneEdge), center = center, radius = radius)
    if (spec.square) {
        val corner = CornerRadius(radius * 0.18f)
        drawRoundRect(rim, Offset(center.x - radius * 1.12f, center.y - radius * 1.12f), Size(radius * 2.24f, radius * 2.24f), corner)
        drawRoundRect(cone, Offset(center.x - radius, center.y - radius), Size(radius * 2f, radius * 2f), corner)
        drawRoundRect(
            spec.ring.copy(alpha = 0.5f),
            Offset(center.x - radius * 0.98f, center.y - radius * 0.98f),
            Size(radius * 1.96f, radius * 1.96f),
            corner,
            Stroke(stroke),
        )
    } else {
        drawCircle(rim, radius * 1.12f, center)
        drawCircle(cone, radius, center)
        drawCircle(spec.ring.copy(alpha = 0.5f), radius * 0.98f, center, style = Stroke(stroke))
    }
}

private fun DrawScope.drawBoomboxBody(
    spec: BoomboxSpec,
    audio: RetroAudioState,
    handleHeight: Float,
    showHandle: Boolean,
    pulse: Boolean,
) {
    val beat = if (pulse) audio.beat else 0f
    val w = size.width
    val h = size.height
    val bodyHeight = h - handleHeight
    val bodyCorner = CornerRadius(w * spec.corner)
    if (showHandle) {
        drawRoundRect(
            color = spec.handle,
            topLeft = Offset(w * 0.20f, w * 0.012f),
            size = Size(w * 0.60f, handleHeight * 1.8f),
            cornerRadius = CornerRadius(handleHeight),
            style = Stroke(w * 0.022f),
        )
    }
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(spec.bodyTop, spec.bodyBottom), startY = handleHeight, endY = h),
        topLeft = Offset(0f, handleHeight),
        size = Size(w, bodyHeight),
        cornerRadius = bodyCorner,
    )
    if (spec.wood) {
        repeat(9) { i ->
            val y = handleHeight + bodyHeight * (0.08f + i * 0.1f)
            val drift = if (i % 2 == 0) w * 0.012f else -w * 0.012f
            drawLine(Color.Black.copy(alpha = 0.14f), Offset(w * 0.01f, y), Offset(w * 0.99f, y + drift), w * 0.004f)
        }
    }
    spec.glow?.let {
        drawRoundRect(
            color = it.copy(alpha = 0.25f + 0.5f * beat),
            topLeft = Offset(0f, handleHeight),
            size = Size(w, bodyHeight),
            cornerRadius = bodyCorner,
            style = Stroke(w * 0.018f),
        )
    }
    drawRoundRect(
        color = spec.outline,
        topLeft = Offset(0f, handleHeight),
        size = Size(w, bodyHeight),
        cornerRadius = bodyCorner,
        style = Stroke(w * 0.008f),
    )
    val panelWidth = w * 0.24f
    val panelTop = handleHeight + w * 0.035f
    val panelHeight = bodyHeight - w * 0.07f
    listOf(w * 0.03f, w * 0.73f).forEach { left ->
        drawRoundRect(spec.panel, Offset(left, panelTop), Size(panelWidth, panelHeight), CornerRadius(w * 0.03f))
        val cx = left + panelWidth / 2f
        val wooferCenter = Offset(cx, panelTop + panelHeight * 0.62f)
        val radius = panelWidth * 0.43f * (1f + 0.05f * audio.bass + 0.04f * beat)
        drawDriver(spec, wooferCenter, radius, w * 0.006f)
        val cap = radius * 0.34f * (1f + 0.15f * audio.bass)
        if (spec.square) {
            drawRoundRect(
                lerp(spec.coneEdge, Color.White, 0.1f),
                Offset(wooferCenter.x - cap, wooferCenter.y - cap),
                Size(cap * 2f, cap * 2f),
                CornerRadius(cap * 0.2f),
            )
        } else {
            drawCircle(lerp(spec.coneEdge, Color.White, 0.1f), cap, wooferCenter)
        }
        if (beat > 0f) {
            val ring = (spec.glow ?: RetroPalette.Amber).copy(alpha = 0.55f * beat)
            if (spec.square) {
                drawRoundRect(
                    ring,
                    Offset(wooferCenter.x - radius * 1.14f, wooferCenter.y - radius * 1.14f),
                    Size(radius * 2.28f, radius * 2.28f),
                    CornerRadius(radius * 0.2f),
                    Stroke(w * 0.01f),
                )
            } else {
                drawCircle(ring, radius * 1.14f, wooferCenter, style = Stroke(w * 0.01f))
            }
        }
        drawDriver(
            spec,
            Offset(cx, panelTop + panelHeight * 0.2f),
            panelWidth * 0.17f * (1f + 0.1f * audio.level),
            w * 0.004f,
        )
    }
    val centerLeft = w * 0.30f
    val centerWidth = w * 0.40f
    val displayTop = handleHeight + w * 0.035f
    val displayHeight = w * 0.08f
    drawRoundRect(spec.display, Offset(centerLeft, displayTop), Size(centerWidth, displayHeight), CornerRadius(w * 0.012f))
    val bars = 14
    val gap = centerWidth * 0.02f
    val barWidth = (centerWidth - gap * (bars + 1)) / bars
    val segment = displayHeight * 0.14f
    repeat(bars) { i ->
        val mix = i / (bars - 1f)
        val value =
            ((audio.bass + (audio.level - audio.bass) * mix) * (0.7f + 0.3f * sin(audio.clock * 7f + i * 1.7f)))
                .coerceIn(0f, 1f)
        val lit = ceil(value * 5f).toInt()
        repeat(5) { s ->
            drawRect(
                ledSegmentColor(spec.led, s).copy(alpha = if (s < lit) 1f else 0.12f),
                Offset(
                    centerLeft + gap + i * (barWidth + gap),
                    displayTop + displayHeight - displayHeight * 0.1f - (s + 1) * segment * 1.18f,
                ),
                Size(barWidth, segment),
            )
        }
    }
    drawRoundRect(
        Color(0xFF050507),
        Offset(w * 0.31f, handleHeight + w * 0.14f),
        Size(w * 0.38f, w * 0.27f),
        CornerRadius(w * 0.015f),
    )
    spec.stripe?.let {
        drawRect(it, Offset(centerLeft, handleHeight + w * 0.415f), Size(centerWidth, w * 0.01f))
    }
    val stripTop = handleHeight + w * 0.43f
    val keyWidth = centerWidth / 5f
    repeat(5) { i ->
        drawRoundRect(
            brush =
                Brush.verticalGradient(
                    listOf(spec.keyTop, spec.keyBottom),
                    startY = stripTop,
                    endY = stripTop + w * 0.08f,
                ),
            topLeft = Offset(centerLeft + i * keyWidth + keyWidth * 0.08f, stripTop),
            size = Size(keyWidth * 0.84f, w * 0.08f),
            cornerRadius = CornerRadius(w * 0.008f),
        )
    }
}

private fun DrawScope.drawBoomboxFront(
    spec: BoomboxSpec,
    handleHeight: Float,
) {
    val w = size.width
    val left = w * 0.31f
    val top = handleHeight + w * 0.14f
    val windowWidth = w * 0.38f
    val windowHeight = w * 0.27f
    drawRect(
        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent), startY = top, endY = top + windowHeight * 0.18f),
        Offset(left, top),
        Size(windowWidth, windowHeight * 0.18f),
    )
    val glare =
        Path().apply {
            moveTo(left + windowWidth * 0.08f, top)
            lineTo(left + windowWidth * 0.42f, top)
            lineTo(left + windowWidth * 0.14f, top + windowHeight)
            lineTo(left, top + windowHeight)
            close()
        }
    drawPath(glare, Color.White.copy(alpha = 0.08f))
    drawRoundRect(
        spec.trim.copy(alpha = 0.8f),
        Offset(left, top),
        Size(windowWidth, windowHeight),
        CornerRadius(w * 0.015f),
        Stroke(w * 0.008f),
    )
}
