package com.soundgaze.launcher.gestures

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Persiste qué app abre cada [LauncherGesture]. */
object GestureSettings {

    private const val PREFS_NAME = "gesture_settings"
    private const val KEY_PREFIX = "gesture_"

    private var prefs: SharedPreferences? = null

    private val _bindings = MutableStateFlow<Map<LauncherGesture, ComponentName>>(emptyMap())
    val bindings: StateFlow<Map<LauncherGesture, ComponentName>> = _bindings.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _bindings.value = read()
    }

    /** Asigna una app al gesto, o lo deja libre si [component] es `null`. */
    fun set(gesture: LauncherGesture, component: ComponentName?) {
        prefs?.edit {
            if (component == null) remove(KEY_PREFIX + gesture.name)
            else putString(KEY_PREFIX + gesture.name, component.flattenToString())
        }
        _bindings.value = read()
    }

    private fun read(): Map<LauncherGesture, ComponentName> {
        val p = prefs ?: return emptyMap()
        return LauncherGesture.entries.mapNotNull { g ->
            p.getString(KEY_PREFIX + g.name, null)
                ?.let(ComponentName::unflattenFromString)
                ?.let { g to it }
        }.toMap()
    }
}
