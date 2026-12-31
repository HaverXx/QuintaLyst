/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.metrolist.music.R
import com.metrolist.music.ui.component.RetroBoomboxColors
import com.metrolist.music.ui.component.RetroBoomboxLed
import com.metrolist.music.ui.component.RetroBoomboxPreview
import com.metrolist.music.ui.component.RetroBoomboxStyle

@Composable
fun RetroBoomboxStylePicker(
    style: RetroBoomboxStyle,
    color: Int,
    led: RetroBoomboxLed,
    onStyleChange: (RetroBoomboxStyle) -> Unit,
) {
    LazyRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(RetroBoomboxStyle.entries) { entry ->
            val selected = entry == style
            Column(
                modifier =
                    Modifier
                        .width(132.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(14.dp),
                        ).clickable { onStyleChange(entry) }
                        .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RetroBoomboxPreview(style = entry, color = color, led = led, modifier = Modifier.fillMaxWidth())
                Text(
                    text = stringResource(entry.nameRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

private val BoomboxColorOptions = listOf(0) + RetroBoomboxColors

@Composable
fun RetroBoomboxColorPicker(
    color: Int,
    onColorChange: (Int) -> Unit,
) {
    LazyRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(BoomboxColorOptions) { entry ->
            val selected = entry == color
            val fill = if (entry == 0) MaterialTheme.colorScheme.surfaceVariant else Color(entry)
            Box(
                modifier =
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(fill)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.35f),
                            shape = CircleShape,
                        ).clickable { onColorChange(entry) },
                contentAlignment = Alignment.Center,
            ) {
                if (entry == 0 || selected) {
                    Icon(
                        painter = painterResource(if (entry == 0) R.drawable.palette else R.drawable.check),
                        contentDescription = if (entry == 0) stringResource(R.string.retro_boombox_color_default) else null,
                        tint = if (fill.luminance() > 0.5f) Color.Black else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun RetroBoomboxLedPicker(
    led: RetroBoomboxLed,
    onLedChange: (RetroBoomboxLed) -> Unit,
) {
    LazyRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(RetroBoomboxLed.entries) { entry ->
            FilterChip(
                selected = entry == led,
                onClick = { onLedChange(entry) },
                label = { Text(stringResource(entry.nameRes)) },
                leadingIcon =
                    entry.color?.let { dot ->
                        { Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(dot)) }
                    },
            )
        }
    }
}
