package com.ojag95.soundgazelauncher.media

import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

enum class PlaybackStatus {
    NONE, STOPPED, PAUSED, PLAYING, BUFFERING, CONNECTING,
    FAST_FORWARDING, REWINDING, SKIPPING, ERROR;

    companion object {
        fun from(state: Int?): PlaybackStatus = when (state) {
            PlaybackState.STATE_STOPPED -> STOPPED
            PlaybackState.STATE_PAUSED -> PAUSED
            PlaybackState.STATE_PLAYING -> PLAYING
            PlaybackState.STATE_BUFFERING -> BUFFERING
            PlaybackState.STATE_CONNECTING -> CONNECTING
            PlaybackState.STATE_FAST_FORWARDING -> FAST_FORWARDING
            PlaybackState.STATE_REWINDING -> REWINDING
            PlaybackState.STATE_SKIPPING_TO_NEXT,
            PlaybackState.STATE_SKIPPING_TO_PREVIOUS,
            PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM -> SKIPPING
            PlaybackState.STATE_ERROR -> ERROR
            else -> NONE
        }
    }
}

@Immutable
data class MediaCustomAction(
    val action: String,
    val name: String,
    val icon: ImageBitmap?,
)

@Immutable
data class MediaPlaybackInfo(
    val packageName: String,
    val appLabel: String,
    val title: String?,
    val artist: String?,
    val album: String?,
    val artwork: ImageBitmap?,
    val durationMs: Long?,
    val status: PlaybackStatus,
    val positionMs: Long,
    val positionUpdateTime: Long,
    val playbackSpeed: Float,
    val actions: Long,
    val customActions: List<MediaCustomAction> = emptyList(),
) {
    val isPlaying: Boolean get() = status == PlaybackStatus.PLAYING

    fun supports(action: Long): Boolean = actions and action != 0L

    fun currentPositionMs(now: Long = SystemClock.elapsedRealtime()): Long {
        if (positionMs < 0) return 0L
        val position = if (isPlaying) {
            positionMs + ((now - positionUpdateTime) * playbackSpeed).toLong()
        } else {
            positionMs
        }
        return durationMs?.let { position.coerceIn(0L, it) } ?: position.coerceAtLeast(0L)
    }
}
