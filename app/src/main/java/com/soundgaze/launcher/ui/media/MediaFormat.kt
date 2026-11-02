package com.soundgaze.launcher.ui.media

import androidx.annotation.StringRes
import com.soundgaze.launcher.R
import com.soundgaze.launcher.media.PlaybackStatus

@StringRes
fun PlaybackStatus.labelRes(): Int = when (this) {
    PlaybackStatus.NONE -> R.string.status_none
    PlaybackStatus.STOPPED -> R.string.status_stopped
    PlaybackStatus.PAUSED -> R.string.status_paused
    PlaybackStatus.PLAYING -> R.string.status_playing
    PlaybackStatus.BUFFERING -> R.string.status_buffering
    PlaybackStatus.CONNECTING -> R.string.status_connecting
    PlaybackStatus.FAST_FORWARDING -> R.string.status_fast_forwarding
    PlaybackStatus.REWINDING -> R.string.status_rewinding
    PlaybackStatus.SKIPPING -> R.string.status_skipping
    PlaybackStatus.ERROR -> R.string.status_error
}

/** Formatea milisegundos como `m:ss` o `h:mm:ss`. */
fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%d:%02d".format(minutes, seconds)
}
