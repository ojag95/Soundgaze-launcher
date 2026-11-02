package com.soundgaze.launcher.gestures

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.soundgaze.launcher.R

/** Gestos configurables en la pantalla del reproductor. */
enum class LauncherGesture(@StringRes val labelRes: Int, @DrawableRes val iconRes: Int) {
    /** Deslizar de izquierda a derecha. */
    SWIPE_RIGHT(R.string.gesture_swipe_right, R.drawable.ic_arrow_forward),
    /** Deslizar de derecha a izquierda. */
    SWIPE_LEFT(R.string.gesture_swipe_left, R.drawable.ic_arrow_back),
    /** Deslizar de abajo hacia arriba. */
    SWIPE_UP(R.string.gesture_swipe_up, R.drawable.ic_arrow_upward),
}
