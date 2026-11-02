package com.soundgaze.launcher.ui.player

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.soundgaze.launcher.gestures.LauncherGesture
import kotlin.math.abs

/** Progreso del gesto en curso: qué gesto sería y cuánto falta (0..1) para dispararlo. */
data class SwipeProgress(val gesture: LauncherGesture, val fraction: Float)

/**
 * Detecta deslizamientos a derecha, izquierda y arriba en toda la superficie.
 * Los elementos hijos que consumen arrastres (p. ej. la barra de progreso) tienen
 * prioridad, así que no interfieren.
 */
@Composable
fun Modifier.launcherSwipeGestures(
    onProgress: (SwipeProgress?) -> Unit,
    onGesture: (LauncherGesture) -> Unit,
    threshold: Dp = 96.dp,
): Modifier {
    val thresholdPx = with(LocalDensity.current) { threshold.toPx() }
    val currentOnProgress by rememberUpdatedState(onProgress)
    val currentOnGesture by rememberUpdatedState(onGesture)

    return pointerInput(thresholdPx) {
        var total = Offset.Zero
        detectDragGestures(
            onDragStart = { total = Offset.Zero },
            onDragEnd = {
                classify(total)?.let { (gesture, distance) ->
                    if (distance >= thresholdPx) currentOnGesture(gesture)
                }
                currentOnProgress(null)
            },
            onDragCancel = { currentOnProgress(null) },
            onDrag = { change, dragAmount ->
                change.consume()
                total += dragAmount
                currentOnProgress(
                    classify(total)?.let { (gesture, distance) ->
                        SwipeProgress(gesture, (distance / thresholdPx).coerceIn(0f, 1f))
                    }
                )
            },
        )
    }
}

/** Devuelve el gesto según el eje dominante y la distancia recorrida en él. */
private fun classify(offset: Offset): Pair<LauncherGesture, Float>? {
    val dx = offset.x
    val dy = offset.y
    return when {
        abs(dx) >= abs(dy) && dx > 0 -> LauncherGesture.SWIPE_RIGHT to dx
        abs(dx) >= abs(dy) && dx < 0 -> LauncherGesture.SWIPE_LEFT to -dx
        dy < 0 -> LauncherGesture.SWIPE_UP to -dy
        else -> null // Deslizar hacia abajo no tiene acción.
    }
}
