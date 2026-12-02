package com.ojag95.soundgazelauncher.gestures

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import com.ojag95.soundgazelauncher.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SystemGestureAction(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    OPEN_APP_DRAWER(R.string.gesture_action_app_drawer, R.drawable.ic_apps),
    EXPAND_NOTIFICATIONS(R.string.gesture_action_notifications, R.drawable.ic_arrow_downward),
    OPEN_LAUNCHER_SETTINGS(R.string.gesture_action_launcher_settings, R.drawable.ic_tune),
    OPEN_SYSTEM_SETTINGS(R.string.gesture_action_system_settings, R.drawable.ic_tune),
}

@Immutable
sealed interface GestureAction {
    data class LaunchApp(val component: ComponentName) : GestureAction
    data class System(val action: SystemGestureAction) : GestureAction

    companion object {
        private const val PREFIX_SYSTEM = "action:"

        fun serialize(action: GestureAction): String = when (action) {
            is LaunchApp -> action.component.flattenToString()
            is System -> PREFIX_SYSTEM + action.action.name
        }

        fun deserialize(raw: String): GestureAction? = when {
            raw.startsWith(PREFIX_SYSTEM) -> runCatching {
                System(SystemGestureAction.valueOf(raw.removePrefix(PREFIX_SYSTEM)))
            }.getOrNull()
            else -> ComponentName.unflattenFromString(raw)?.let(::LaunchApp)
        }
    }
}

@SuppressLint("WrongConstant")
fun expandNotificationShade(context: Context) {
    runCatching {
        val sb = context.getSystemService("statusbar") ?: return
        sb.javaClass.getMethod("expandNotificationsPanel").invoke(sb)
    }
}

fun openSystemSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

object GestureSettings {

    private const val PREFS_NAME = "gesture_settings"
    private const val KEY_PREFIX = "gesture_"

    private var prefs: SharedPreferences? = null

    private val _bindings = MutableStateFlow<Map<LauncherGesture, GestureAction>>(emptyMap())
    val bindings: StateFlow<Map<LauncherGesture, GestureAction>> = _bindings.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _bindings.value = read()
    }

    fun set(gesture: LauncherGesture, action: GestureAction?) {
        prefs?.edit {
            if (action == null) remove(KEY_PREFIX + gesture.name)
            else putString(KEY_PREFIX + gesture.name, GestureAction.serialize(action))
        }
        _bindings.value = read()
    }

    private fun read(): Map<LauncherGesture, GestureAction> {
        val p = prefs ?: return emptyMap()
        return LauncherGesture.entries.mapNotNull { g ->
            p.getString(KEY_PREFIX + g.name, null)
                ?.let(GestureAction::deserialize)
                ?.let { g to it }
        }.toMap()
    }
}
