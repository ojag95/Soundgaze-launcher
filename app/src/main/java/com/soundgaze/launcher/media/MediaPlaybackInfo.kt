package com.soundgaze.launcher.media

import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

/** Estado de reproducción simplificado e independiente del framework. */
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

/**
 * Botón extra que publica la app reproductora (aleatorio, repetir, me gusta…).
 * El icono es un recurso de la otra app, ya convertido a bitmap.
 */
@Immutable
data class MediaCustomAction(
    val action: String,
    val name: String,
    val icon: ImageBitmap?,
)

/** Instantánea de la sesión multimedia activa del dispositivo. */
@Immutable
data class MediaPlaybackInfo(
    val packageName: String,
    val appLabel: String,
    val title: String?,
    val artist: String?,
    val album: String?,
    val artwork: ImageBitmap?,
    /** Duración de la pista en ms, o `null` si se desconoce (p. ej. streams en vivo). */
    val durationMs: Long?,
    val status: PlaybackStatus,
    /** Posición reportada por la app en el instante [positionUpdateTime]. */
    val positionMs: Long,
    /** Marca de tiempo en base a [SystemClock.elapsedRealtime]. */
    val positionUpdateTime: Long,
    val playbackSpeed: Float,
    /** Máscara de bits con las acciones soportadas (PlaybackState.ACTION_*). */
    val actions: Long,
    /** Acciones personalizadas en el orden que define la app. */
    val customActions: List<MediaCustomAction> = emptyList(),
) {
    val isPlaying: Boolean get() = status == PlaybackStatus.PLAYING

    fun supports(action: Long): Boolean = actions and action != 0L

    /** Calcula la posición actual extrapolando desde la última actualización. */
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
