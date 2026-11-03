package com.soundgaze.launcher.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Barra de progreso con onda sinusoidal animada en el tramo reproducido
 * (estilo reproductor multimedia de Android 13+).
 *
 * Cuando [isPlaying] es `false`, la amplitud se aplana suavemente hasta convertirse
 * en una línea recta.
 */
@Composable
fun WavySeekSlider(
    value: Float,
    isPlaying: Boolean,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = Color.White.copy(alpha = 0.24f),
) {
    val coerced = value.coerceIn(0f, 1f)

    // La onda se aplana cuando está en pausa.
    val amplitudeFraction by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 350),
        label = "waveAmplitude",
    )

    // Fase animada solo mientras hay amplitud visible (ahorra CPU en pausa).
    val phase = if (amplitudeFraction > 0.01f) {
        val transition = rememberInfiniteTransition(label = "wavePhase")
        val animatedPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "phase",
        )
            animatedPhase
    } else {
        0f
    }

    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    var dragWidth by remember { mutableFloatStateOf(1f) }

    val wavePath = remember { Path() }

    val gestureModifier = if (enabled) {
        Modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = size.width.coerceAtLeast(1)
                    currentOnValueChange((offset.x / w).coerceIn(0f, 1f))
                    currentOnValueChangeFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragWidth = size.width.coerceAtLeast(1).toFloat()
                        currentOnValueChange((offset.x / dragWidth).coerceIn(0f, 1f))
                    },
                    onDragEnd = { currentOnValueChangeFinished() },
                    onDragCancel = { currentOnValueChangeFinished() },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        currentOnValueChange((change.position.x / dragWidth).coerceIn(0f, 1f))
                    },
                )
            }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .then(gestureModifier)
    ) {
        val strokePx = 3.dp.toPx()
        val amplitudePx = 4.dp.toPx() * amplitudeFraction
        val wavelengthPx = 28.dp.toPx()
        val thumbWidth = 4.dp.toPx()
        val thumbHeight = 18.dp.toPx()
        val horizontalPadding = 6.dp.toPx()

        val trackStart = horizontalPadding
        val trackEnd = (size.width - horizontalPadding).coerceAtLeast(trackStart)
        val trackWidth = trackEnd - trackStart
        val centerY = size.height / 2f
        val thumbX = trackStart + trackWidth * coerced

        // 1. Tramo inactivo (recto, a la derecha del indicador)
        val inactiveStart = (thumbX + thumbWidth * 1.5f).coerceAtMost(trackEnd)
        if (inactiveStart < trackEnd) {
            drawLine(
                color = inactiveColor,
                start = Offset(inactiveStart, centerY),
                end = Offset(trackEnd, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }

        // 2. Tramo activo (con onda cuando suena, recto en pausa)
        val activeEnd = (thumbX - thumbWidth * 1.5f).coerceAtLeast(trackStart)
        if (activeEnd > trackStart) {
            if (amplitudePx < 0.3f) {
                drawLine(
                    color = activeColor,
                    start = Offset(trackStart, centerY),
                    end = Offset(activeEnd, centerY),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
            } else {
                wavePath.reset()
                val step = 3.dp.toPx().coerceAtLeast(2f)
                var x = trackStart
                val k = (2f * PI / wavelengthPx).toFloat()
                val startY = centerY + amplitudePx * sin((x - trackStart) * k - phase)
                wavePath.moveTo(x, startY)
                x += step
                while (x < activeEnd) {
                    val y = centerY + amplitudePx * sin((x - trackStart) * k - phase)
                    wavePath.lineTo(x, y)
                    x += step
                }
                val endY = centerY + amplitudePx * sin((activeEnd - trackStart) * k - phase)
                wavePath.lineTo(activeEnd, endY)

                drawPath(
                    path = wavePath,
                    color = activeColor,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }

        // 3. Indicador vertical (píldora estilo Android 13+)
        if (enabled) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(thumbX - thumbWidth / 2f, centerY - thumbHeight / 2f),
                size = Size(thumbWidth, thumbHeight),
                cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f),
            )
        }
    }
}
