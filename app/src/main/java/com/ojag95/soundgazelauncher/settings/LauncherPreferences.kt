package com.ojag95.soundgazelauncher.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import com.ojag95.soundgazelauncher.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ToggleSection(@StringRes val titleRes: Int) {
    STATUS_BAR(R.string.settings_section_status_bar),
    PLAYER(R.string.settings_section_player),
    APP_DRAWER(R.string.settings_section_app_drawer),
    SYSTEM(R.string.settings_section_system),
}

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
    SHOW_GESTURE_HINTS(
        "show_gesture_hints", false, ToggleSection.PLAYER,
        R.string.toggle_gesture_hints_title, R.string.toggle_gesture_hints_summary,
    ),
    MINI_PLAYER_FULL_WIDTH(
        "mini_player_full_width", false, ToggleSection.APP_DRAWER,
        R.string.toggle_mini_player_full_width_title, R.string.toggle_mini_player_full_width_summary,
    ),
    IMMERSIVE_MODE(
        "immersive_mode", false, ToggleSection.SYSTEM,
        R.string.toggle_immersive_title, R.string.toggle_immersive_summary,
    ),
    KEEP_SCREEN_ON(
        "keep_screen_on", false, ToggleSection.SYSTEM,
        R.string.toggle_keep_screen_on_title, R.string.toggle_keep_screen_on_summary,
    ),
    OLED_SCREEN_SAVER(
        "oled_screen_saver", false, ToggleSection.SYSTEM,
        R.string.toggle_oled_saver_title, R.string.toggle_oled_saver_summary,
    ),
}

enum class MiniPlayerPosition(@StringRes val labelRes: Int) {
    TOP(R.string.mini_player_pos_top),
    BOTTOM(R.string.mini_player_pos_bottom),
    OFF(R.string.mini_player_pos_off),
}

enum class PlayerStyle(@StringRes val labelRes: Int) {
    CLASSIC(R.string.player_style_classic),
    FULLSCREEN_ARTWORK(R.string.player_style_fullscreen),
    COLOR_GRADIENT(R.string.player_style_color_gradient),
}

enum class TrackAlignment(@StringRes val labelRes: Int) {
    CENTER(R.string.track_alignment_center),
    START(R.string.track_alignment_start),
}

enum class PlayerFontStyle(@StringRes val labelRes: Int) {
    DEFAULT(R.string.player_font_default),
    SERIF(R.string.player_font_serif),
    MONOSPACE(R.string.player_font_monospace),
}

enum class OledElement(@StringRes val labelRes: Int, val key: String, val default: Boolean) {
    CLOCK(R.string.oled_element_clock, "oled_show_clock", true),
    TRACK(R.string.oled_element_track, "oled_show_track", true),
    ARTWORK(R.string.oled_element_artwork, "oled_show_artwork", false),
    BATTERY(R.string.oled_element_battery, "oled_show_battery", true),
}

@Immutable
data class LauncherPrefs(
    private val values: Map<LauncherToggle, Boolean> = emptyMap(),
    val miniPlayerPosition: MiniPlayerPosition = MiniPlayerPosition.BOTTOM,
    val playerStyle: PlayerStyle = PlayerStyle.CLASSIC,
    val colorGradientIntensity: Float = 0.7f,
    val trackAlignment: TrackAlignment = TrackAlignment.CENTER,
    val playerFontStyle: PlayerFontStyle = PlayerFontStyle.DEFAULT,
    val oledElements: Set<OledElement> = OledElement.entries.filter { it.default }.toSet(),
    val allowedMediaPackages: Set<String> = emptySet(),
    val hiddenPackages: Set<String> = emptySet(),
    val pinnedPackages: Set<String> = emptySet(),
    val onboardingCompleted: Boolean = true,
) {
    operator fun get(toggle: LauncherToggle): Boolean = values[toggle] ?: toggle.default
}

object LauncherPreferences {

    private const val PREFS_NAME = "launcher_preferences"
    private const val KEY_MINI_PLAYER_POSITION = "mini_player_position"
    private const val KEY_PLAYER_STYLE = "player_style"
    private const val KEY_COLOR_GRADIENT_INTENSITY = "color_gradient_intensity"
    private const val KEY_TRACK_ALIGNMENT = "track_alignment"
    private const val KEY_PLAYER_FONT_STYLE = "player_font_style"
    private const val KEY_ALLOWED_MEDIA_PACKAGES = "allowed_media_packages"
    private const val KEY_HIDDEN_PACKAGES = "hidden_packages"
    private const val KEY_PINNED_PACKAGES = "pinned_packages"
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

    fun setPlayerStyle(style: PlayerStyle) {
        prefs?.edit { putString(KEY_PLAYER_STYLE, style.name) }
        _state.value = read()
    }

    fun setColorGradientIntensity(intensity: Float) {
        prefs?.edit { putFloat(KEY_COLOR_GRADIENT_INTENSITY, intensity.coerceIn(0.2f, 1.0f)) }
        _state.value = read()
    }

    fun setTrackAlignment(alignment: TrackAlignment) {
        prefs?.edit { putString(KEY_TRACK_ALIGNMENT, alignment.name) }
        _state.value = read()
    }

    fun setPlayerFontStyle(fontStyle: PlayerFontStyle) {
        prefs?.edit { putString(KEY_PLAYER_FONT_STYLE, fontStyle.name) }
        _state.value = read()
    }

    fun toggleOledElement(element: OledElement) {
        val current = element in _state.value.oledElements
        prefs?.edit { putBoolean(element.key, !current) }
        _state.value = read()
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs?.edit { putBoolean(KEY_ONBOARDING_COMPLETED, completed) }
        _state.value = read()
    }

    fun toggleAllowedMediaPackage(packageName: String) {
        val current = _state.value.allowedMediaPackages
        val updated = if (packageName in current) current - packageName else current + packageName
        setPackageSet(KEY_ALLOWED_MEDIA_PACKAGES, updated)
    }

    fun clearAllowedMediaPackages() {
        setPackageSet(KEY_ALLOWED_MEDIA_PACKAGES, emptySet())
    }

    fun hidePackage(packageName: String) {
        val current = _state.value.hiddenPackages
        if (packageName !in current) {
            setPackageSet(KEY_HIDDEN_PACKAGES, current + packageName)
        }
    }

    fun toggleHiddenPackage(packageName: String) {
        val current = _state.value.hiddenPackages
        val updated = if (packageName in current) current - packageName else current + packageName
        setPackageSet(KEY_HIDDEN_PACKAGES, updated)
    }

    fun clearHiddenPackages() {
        setPackageSet(KEY_HIDDEN_PACKAGES, emptySet())
    }

    fun togglePinnedPackage(packageName: String) {
        val current = _state.value.pinnedPackages
        val updated = if (packageName in current) current - packageName else current + packageName
        setPackageSet(KEY_PINNED_PACKAGES, updated)
    }

    private fun setPackageSet(key: String, packages: Set<String>) {
        prefs?.edit {
            if (packages.isEmpty()) remove(key)
            else putStringSet(key, packages)
        }
        _state.value = read()
    }

    private fun read(): LauncherPrefs {
        val p = prefs ?: return LauncherPrefs()
        val posName = p.getString(KEY_MINI_PLAYER_POSITION, null)
        val pos = posName?.let {
            runCatching { MiniPlayerPosition.valueOf(it) }.getOrNull()
        } ?: MiniPlayerPosition.BOTTOM
        val styleName = p.getString(KEY_PLAYER_STYLE, null)
        val style = styleName?.let {
            runCatching { PlayerStyle.valueOf(it) }.getOrNull()
        } ?: PlayerStyle.CLASSIC
        val intensity = p.getFloat(KEY_COLOR_GRADIENT_INTENSITY, 0.7f).coerceIn(0.2f, 1.0f)
        val alignName = p.getString(KEY_TRACK_ALIGNMENT, null)
        val alignment = alignName?.let {
            runCatching { TrackAlignment.valueOf(it) }.getOrNull()
        } ?: TrackAlignment.CENTER
        val fontName = p.getString(KEY_PLAYER_FONT_STYLE, null)
        val fontStyle = fontName?.let {
            runCatching { PlayerFontStyle.valueOf(it) }.getOrNull()
        } ?: PlayerFontStyle.DEFAULT
        val oled = OledElement.entries.filter { p.getBoolean(it.key, it.default) }.toSet()
        val allowed = p.getStringSet(KEY_ALLOWED_MEDIA_PACKAGES, null)?.toSet().orEmpty()
        val hidden = p.getStringSet(KEY_HIDDEN_PACKAGES, null)?.toSet().orEmpty()
        val pinned = p.getStringSet(KEY_PINNED_PACKAGES, null)?.toSet().orEmpty()
        return LauncherPrefs(
            values = LauncherToggle.entries.associateWith { p.getBoolean(it.key, it.default) },
            miniPlayerPosition = pos,
            playerStyle = style,
            colorGradientIntensity = intensity,
            trackAlignment = alignment,
            playerFontStyle = fontStyle,
            oledElements = oled,
            allowedMediaPackages = allowed,
            hiddenPackages = hidden,
            pinnedPackages = pinned,
            onboardingCompleted = p.getBoolean(KEY_ONBOARDING_COMPLETED, false),
        )
    }
}
