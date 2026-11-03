package com.soundgaze.launcher.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import com.soundgaze.launcher.R

// region Batería

@Immutable
data class BatteryState(val percent: Int, val isCharging: Boolean)

/**
 * Nivel de batería actual. Solo escucha mientras la pantalla está visible
 * (entre ON_START y ON_STOP) y si [enabled] es `true`; si no, devuelve `null`.
 */
@Composable
fun rememberBatteryState(enabled: Boolean): BatteryState? {
    val context = LocalContext.current
    var state by remember { mutableStateOf<BatteryState?>(null) }
    if (!enabled) return null

    LifecycleStartEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                state = intent.toBatteryState() ?: state
            }
        }
        // ACTION_BATTERY_CHANGED es "sticky": registerReceiver devuelve el último valor.
        val sticky = ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        sticky?.toBatteryState()?.let { state = it }
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }
    return state
}

private fun Intent.toBatteryState(): BatteryState? {
    val level = getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return null
    val status = getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    return BatteryState(
        percent = level * 100 / scale,
        isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL,
    )
}

// endregion

// region Salida de audio

enum class AudioOutputType(@StringRes val labelRes: Int, @DrawableRes val iconRes: Int) {
    BLUETOOTH(R.string.output_bluetooth, R.drawable.ic_bluetooth),
    USB(R.string.output_usb, R.drawable.ic_usb),
    WIRED(R.string.output_wired, R.drawable.ic_headphones),
    HDMI(R.string.output_hdmi, R.drawable.ic_tv),
    SPEAKER(R.string.output_speaker, R.drawable.ic_volume_up),
}

/** Salida de audio estimada; [name] es el nombre del dispositivo cuando se conoce (p. ej. BT). */
@Immutable
data class AudioOutput(val type: AudioOutputType, val name: String?)

/**
 * Salida por la que probablemente suena la música. Android enruta el audio multimedia
 * al dispositivo externo conectado, así que se elige por prioridad:
 * Bluetooth > USB > con cable > HDMI > altavoz.
 */
@Composable
fun rememberAudioOutput(enabled: Boolean): AudioOutput? {
    val context = LocalContext.current
    var state by remember { mutableStateOf<AudioOutput?>(null) }
    if (!enabled) return null

    LifecycleStartEffect(context) {
        val audioManager = context.getSystemService(AudioManager::class.java)
        val update = {
            state = resolveOutput(audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS))
        }
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>?) = update()
            override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>?) = update()
        }
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        update()
        onStopOrDispose { audioManager.unregisterAudioDeviceCallback(callback) }
    }
    return state
}

private val BLUETOOTH_TYPES = buildSet {
    add(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(AudioDeviceInfo.TYPE_BLE_HEADSET)
        add(AudioDeviceInfo.TYPE_BLE_SPEAKER)
    }
}
private val USB_TYPES = setOf(
    AudioDeviceInfo.TYPE_USB_HEADSET,
    AudioDeviceInfo.TYPE_USB_DEVICE,
    AudioDeviceInfo.TYPE_USB_ACCESSORY,
)
private val WIRED_TYPES = setOf(
    AudioDeviceInfo.TYPE_WIRED_HEADSET,
    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
    AudioDeviceInfo.TYPE_LINE_ANALOG,
)
private val HDMI_TYPES = setOf(
    AudioDeviceInfo.TYPE_HDMI,
    AudioDeviceInfo.TYPE_HDMI_ARC,
)

private fun resolveOutput(devices: Array<AudioDeviceInfo>): AudioOutput {
    fun find(types: Set<Int>) = devices.firstOrNull { it.type in types }
    fun AudioDeviceInfo.cleanName(): String? =
        productName?.toString()?.trim()?.takeIf { it.isNotEmpty() && it != Build.MODEL }

    find(BLUETOOTH_TYPES)?.let { return AudioOutput(AudioOutputType.BLUETOOTH, it.cleanName()) }
    find(USB_TYPES)?.let { return AudioOutput(AudioOutputType.USB, it.cleanName()) }
    find(WIRED_TYPES)?.let { return AudioOutput(AudioOutputType.WIRED, null) }
    find(HDMI_TYPES)?.let { return AudioOutput(AudioOutputType.HDMI, null) }
    return AudioOutput(AudioOutputType.SPEAKER, null)
}

// endregion
