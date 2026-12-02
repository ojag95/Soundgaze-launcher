package com.ojag95.soundgazelauncher.gestures

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.ojag95.soundgazelauncher.R

enum class LauncherGesture(@StringRes val labelRes: Int, @DrawableRes val iconRes: Int) {
    SWIPE_RIGHT(R.string.gesture_swipe_right, R.drawable.ic_arrow_forward),
    SWIPE_LEFT(R.string.gesture_swipe_left, R.drawable.ic_arrow_back),
    SWIPE_UP(R.string.gesture_swipe_up, R.drawable.ic_arrow_upward),
    SWIPE_DOWN(R.string.gesture_swipe_down, R.drawable.ic_arrow_downward),
}
