package com.soundgaze.launcher.system

import android.media.AudioManager
import android.os.Build
import android.util.Log

/** Envoltorio mínimo sobre el volumen del stream multimedia. */
class MusicVolume(private val audioManager: AudioManager) {

    val min: Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        audioManager.getStreamMinVolume(AudioManager.STREAM_MUSIC)
    } else 0

    val max: Int = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    val range: Int get() = (max - min).coerceAtLeast(1)

    /** `true` si el dispositivo no permite cambiar el volumen (p. ej. salida fija). */
    val isFixed: Boolean get() = audioManager.isVolumeFixed

    fun current(): Int = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

    fun set(value: Int) {
        try {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, value.coerceIn(min, max), 0)
        } catch (e: SecurityException) {
            // Puede ocurrir con "No molestar" en algunos fabricantes.
            Log.w("MusicVolume", "No se pudo cambiar el volumen", e)
        }
    }

    fun fraction(value: Int = current()): Float = (value - min).toFloat() / range
}
