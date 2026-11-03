package com.soundgaze.launcher.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import com.soundgaze.launcher.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Secciones en las que se agrupan los interruptores en la pantalla de Ajustes. */
enum class ToggleSection(@StringRes val titleRes: Int) {
    STATUS_BAR(R.string.settings_section_status_bar),
    PLAYER(R.string.settings_section_player),
    APP_DRAWER(R.string.settings_section_app_drawer),
    SYSTEM(R.string.settings_section_system),
}

/**
 * Funciones opcionales del launcher. Cada una se muestra como un interruptor en Ajustes;
 * añadir una nueva solo requiere declararla aquí.
 */
enum class LauncherToggle(
    val key: String,
    val default: Boolean,
    val section: ToggleSection,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
) {
    SHOW_BATTERY(
        "show_battery", true, ToggleSection.STATUS_BAR,
        R.string.toggle_battery_title, R.string.toggle_battery_summary,
    ),
    SHOW_AUDIO_OUTPUT(
        "show_audio_output", true, ToggleSection.STATUS_BAR,
        R.string.toggle_audio_output_title, R.string.toggle_audio_output_summary,
    ),
    SHOW_CUSTOM_ACTIONS(
        "show_custom_actions", true, ToggleSection.PLAYER,
        R.string.toggle_custom_actions_title, R.string.toggle_custom_actions_summary,
    ),
    DYNAMIC_ARTWORK_COLOR(
        "dynamic_artwork_color", true, ToggleSection.PLAYER,
        R.string.toggle_dynamic_color_title, R.string.toggle_dynamic_color_summary,
    ),
    WAVY_PROGRESS_BAR(
        "wavy_progress_bar", true, ToggleSection.PLAYER,
        R.string.toggle_wavy_progress_title, R.string.toggle_wavy_progress_summary,
    ),
    TAP_ARTWORK_PLAY_PAUSE(
        "tap_artwork_play_pause", false, ToggleSection.PLAYER,
        R.string.toggle_tap_artwork_title, R.string.toggle_tap_artwork_summary,
    ),
    ARTWORK_VOLUME_GESTURE(
        "artwork_volume_gesture", false, ToggleSection.PLAYER,
        R.string.toggle_artwork_volume_title, R.string.toggle_artwork_volume_summary,
    ),
    ARTWORK_SWIPE_SKIP_GESTURE(
        "artwork_swipe_skip_gesture", false, ToggleSection.PLAYER,
        R.string.toggle_artwork_swipe_skip_title, R.string.toggle_artwork_swipe_skip_summary,
    ),
    MINI_PLAYER_FULL_WIDTH(
        "mini_player_full_width", false, ToggleSection.APP_DRAWER,
        R.string.toggle_mini_player_full_width_title, R.string.toggle_mini_player_full_width_summary,
    ),
    IMMERSIVE_MODE(
        "immersive_mode", false, ToggleSection.SYSTEM,
        R.string.toggle_immersive_title, R.string.toggle_immersive_summary,
    ),
}

/** Ubicación del mini reproductor dentro del cajón de aplicaciones. */
enum class MiniPlayerPosition(@StringRes val labelRes: Int) {
    TOP(R.string.mini_player_pos_top),
    BOTTOM(R.string.mini_player_pos_bottom),
    OFF(R.string.mini_player_pos_off),
}

/** Instantánea inmutable de todas las preferencias. */
@Immutable
data class LauncherPrefs(
    private val values: Map<LauncherToggle, Boolean> = emptyMap(),
    val miniPlayerPosition: MiniPlayerPosition = MiniPlayerPosition.BOTTOM,
    /**
     * Conjunto de paquetes (`packageName`) permitidos como sesiones multimedia.
     * Si está vacío (`emptySet()`), se aceptan sesiones de cualquier aplicación.
     */
    val allowedMediaPackages: Set<String> = emptySet(),
    /** `true` si el usuario ya completó la guía inicial. */
    val onboardingCompleted: Boolean = true,
) {
    operator fun get(toggle: LauncherToggle): Boolean = values[toggle] ?: toggle.default
}

/** Persiste y expone de forma reactiva las preferencias del launcher. */
object LauncherPreferences {

    private const val PREFS_NAME = "launcher_preferences"
    private const val KEY_MINI_PLAYER_POSITION = "mini_player_position"
    private const val KEY_ALLOWED_MEDIA_PACKAGES = "allowed_media_packages"
    private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"

    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(LauncherPrefs())
    val state: StateFlow<LauncherPrefs> = _state.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _state.value = read()
    }

    fun set(toggle: LauncherToggle, enabled: Boolean) {
        prefs?.edit { putBoolean(toggle.key, enabled) }
        _state.value = read()
    }

    fun setMiniPlayerPosition(position: MiniPlayerPosition) {
        prefs?.edit { putString(KEY_MINI_PLAYER_POSITION, position.name) }
        _state.value = read()
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs?.edit { putBoolean(KEY_ONBOARDING_COMPLETED, completed) }
        _state.value = read()
    }

    fun toggleAllowedMediaPackage(packageName: String) {
        val current = _state.value.allowedMediaPackages
        val updated = if (packageName in current) current - packageName else current + packageName
        setAllowedMediaPackages(updated)
    }

    fun clearAllowedMediaPackages() {
        setAllowedMediaPackages(emptySet())
    }

    private fun setAllowedMediaPackages(packages: Set<String>) {
        prefs?.edit {
            if (packages.isEmpty()) remove(KEY_ALLOWED_MEDIA_PACKAGES)
            else putStringSet(KEY_ALLOWED_MEDIA_PACKAGES, packages)
        }
        _state.value = read()
    }

    private fun read(): LauncherPrefs {
        val p = prefs ?: return LauncherPrefs()
        val posName = p.getString(KEY_MINI_PLAYER_POSITION, null)
        val pos = posName?.let {
            runCatching { MiniPlayerPosition.valueOf(it) }.getOrNull()
        } ?: MiniPlayerPosition.BOTTOM
        val allowed = p.getStringSet(KEY_ALLOWED_MEDIA_PACKAGES, null)?.toSet().orEmpty()
        return LauncherPrefs(
            values = LauncherToggle.entries.associateWith { p.getBoolean(it.key, it.default) },
            miniPlayerPosition = pos,
            allowedMediaPackages = allowed,
            onboardingCompleted = p.getBoolean(KEY_ONBOARDING_COMPLETED, false),
        )
    }
}
