package com.ojag95.soundgazelauncher.ui.player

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
import com.ojag95.soundgazelauncher.gestures.LauncherGesture
import kotlin.math.abs

data class SwipeProgress(val gesture: LauncherGesture, val fraction: Float)

@Composable
fun Modifier.launcherSwipeGestures(
    enabled: Boolean = true,
    onProgress: (SwipeProgress?) -> Unit,
    onGesture: (LauncherGesture) -> Unit,
    threshold: Dp = 96.dp,
): Modifier {
    if (!enabled) return this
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

private fun classify(offset: Offset): Pair<LauncherGesture, Float>? {
    val dx = offset.x
    val dy = offset.y
    return when {
        abs(dx) >= abs(dy) && dx > 0 -> LauncherGesture.SWIPE_RIGHT to dx
        abs(dx) >= abs(dy) && dx < 0 -> LauncherGesture.SWIPE_LEFT to -dx
        dy < 0 -> LauncherGesture.SWIPE_UP to -dy
        dy > 0 -> LauncherGesture.SWIPE_DOWN to dy
        else -> null
    }
}
