package com.ojag95.soundgazelauncher.system

import android.media.AudioManager
import android.os.Build
import android.util.Log

class MusicVolume(private val audioManager: AudioManager) {

    val min: Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        audioManager.getStreamMinVolume(AudioManager.STREAM_MUSIC)
    } else 0

    val max: Int = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    val range: Int get() = (max - min).coerceAtLeast(1)

    val isFixed: Boolean get() = audioManager.isVolumeFixed

    fun current(): Int = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

    fun set(value: Int) {
        try {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, value.coerceIn(min, max), 0)
        } catch (e: SecurityException) {
            Log.w("MusicVolume", "No se pudo cambiar el volumen", e)
        }
    }

    fun fraction(value: Int = current()): Float = (value - min).toFloat() / range
}
