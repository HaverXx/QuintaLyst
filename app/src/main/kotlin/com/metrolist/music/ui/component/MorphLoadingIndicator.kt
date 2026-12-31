@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.music.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import kotlin.math.roundToInt

private const val CycleMillis = 4550
private const val ActiveFraction = 0.8f
private const val MorphSteps = 24

private object LoadingShapes {
    private val polygons = listOf(
        MaterialShapes.SoftBurst,
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Pentagon,
        MaterialShapes.Pill,
        MaterialShapes.Sunny,
        MaterialShapes.Cookie4Sided,
        MaterialShapes.Oval,
    )

    val morphs = polygons.mapIndexed { index, polygon ->
        Morph(polygon, polygons[(index + 1) % polygons.size])
    }

    val frames = morphs.map { morph ->
        Array(MorphSteps + 1) { step ->
            val cubics = morph.asCubics(FastOutSlowInEasing.transform(step / MorphSteps.toFloat()))
            Path().apply {
                moveTo(cubics.first().anchor0X, cubics.first().anchor0Y)
                for (cubic in cubics) {
                    cubicTo(
                        cubic.control0X, cubic.control0Y,
                        cubic.control1X, cubic.control1Y,
                        cubic.anchor1X, cubic.anchor1Y,
                    )
                }
                close()
            }
        }
    }

    val centerX = polygons.map { it.centerX }.average().toFloat()
    val centerY = polygons.map { it.centerY }.average().toFloat()

    val extent = polygons.maxOf {
        val bounds = it.calculateBounds()
        maxOf(bounds[2] - bounds[0], bounds[3] - bounds[1])
    }
}

@Composable
fun MorphLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 20.dp,
) {
    val phase = rememberInfiniteTransition(label = "morphLoading").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = CycleMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "morphLoadingPhase",
    )
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = phase.value * 360f },
    ) {
        drawMorph(phase.value, color)
    }
}

@Composable
fun ContainedMorphLoadingIndicator(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    indicatorColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    size: Dp = 24.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(containerColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        MorphLoadingIndicator(color = indicatorColor, size = size)
    }
}

private fun DrawScope.drawMorph(phase: Float, color: Color) {
    val morphs = LoadingShapes.morphs
    val position = phase * morphs.size
    val index = position.toInt().coerceAtMost(morphs.lastIndex)
    val local = ((position - index - 0.15f) / 0.7f).coerceIn(0f, 1f)
    val path = LoadingShapes.frames[index][(local * MorphSteps).roundToInt()]

    val factor = size.minDimension * ActiveFraction / LoadingShapes.extent
    withTransform({
        translate(size.width / 2f, size.height / 2f)
        scale(factor, factor, Offset.Zero)
        translate(-LoadingShapes.centerX, -LoadingShapes.centerY)
    }) {
        drawPath(path, color)
    }
}
