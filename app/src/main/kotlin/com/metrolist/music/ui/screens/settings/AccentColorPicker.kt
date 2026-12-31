/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.metrolist.music.R

@Composable
fun AccentColorPicker(
    color: Int,
    dynamic: Boolean,
    onDynamicSelected: () -> Unit,
    onColorSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val initial = remember(color) { FloatArray(3).also { android.graphics.Color.colorToHSV(color, it) } }
    var hue by remember(color) { mutableFloatStateOf(initial[0]) }
    var saturation by remember(color) { mutableFloatStateOf(initial[1]) }
    var brightness by remember(color) { mutableFloatStateOf(initial[2]) }
    val current = Color.hsv(hue, saturation, brightness)
    val commit = { onColorSelected(Color.hsv(hue, saturation, brightness).toArgb()) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilterChip(
                selected = dynamic,
                onClick = onDynamicSelected,
                label = { Text(stringResource(R.string.palette_dynamic)) },
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier =
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(current)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                )
                Text(
                    text = String.format("#%06X", current.toArgb() and 0xFFFFFF),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        ColorBar(
            label = stringResource(R.string.color_hue),
            value = hue / 360f,
            brush = Brush.horizontalGradient(List(7) { Color.hsv(it * 60f, 1f, 1f) }),
            onChange = { hue = it * 360f },
            onFinish = commit,
        )
        ColorBar(
            label = stringResource(R.string.color_saturation),
            value = saturation,
            brush = Brush.horizontalGradient(listOf(Color.hsv(hue, 0f, brightness), Color.hsv(hue, 1f, brightness))),
            onChange = { saturation = it },
            onFinish = commit,
        )
        ColorBar(
            label = stringResource(R.string.color_brightness),
            value = brightness,
            brush = Brush.horizontalGradient(listOf(Color.hsv(hue, saturation, 0f), Color.hsv(hue, saturation, 1f))),
            onChange = { brightness = it },
            onFinish = commit,
        )
    }
}

@Composable
private fun ColorBar(
    label: String,
    value: Float,
    brush: Brush,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit,
) {
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onFinish)
    val outline = MaterialTheme.colorScheme.outline
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .pointerInput(Unit) {
                        detectTapGestures {
                            change((it.x / size.width).coerceIn(0f, 1f))
                            finish()
                        }
                    }.pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { change((it.x / size.width).coerceIn(0f, 1f)) },
                            onDragEnd = { finish() },
                            onDragCancel = { finish() },
                        ) { pointer, _ ->
                            pointer.consume()
                            change((pointer.position.x / size.width).coerceIn(0f, 1f))
                        }
                    },
        ) {
            val radius = size.height / 2f
            drawRoundRect(brush, Offset(0f, size.height * 0.25f), Size(size.width, size.height * 0.5f), CornerRadius(size.height * 0.25f))
            val thumb = Offset(radius + (size.width - 2f * radius) * value, radius)
            drawCircle(Color.White, radius * 0.85f, thumb)
            drawCircle(outline, radius * 0.85f, thumb, style = Stroke(2.dp.toPx()))
        }
    }
}
