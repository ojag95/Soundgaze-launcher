package com.soundgaze.launcher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.soundgaze.launcher.R
import com.soundgaze.launcher.apps.AppsRepository
import com.soundgaze.launcher.gestures.GestureSettings
import com.soundgaze.launcher.gestures.LauncherGesture
import com.soundgaze.launcher.media.MediaSessionRepository
import com.soundgaze.launcher.media.NotificationAccess
import com.soundgaze.launcher.settings.LauncherPreferences
import com.soundgaze.launcher.settings.LauncherToggle
import com.soundgaze.launcher.ui.apps.AppGridScreen
import com.soundgaze.launcher.ui.apps.MiniPlayerConfig
import com.soundgaze.launcher.ui.onboarding.OnboardingScreen
import com.soundgaze.launcher.ui.player.PlayerActions
import com.soundgaze.launcher.ui.player.PlayerScreen
import com.soundgaze.launcher.ui.settings.SettingsScreen

/** Pantallas del launcher. La navegación es un simple estado, sin librerías extra. */
sealed interface LauncherScreen {
    data object Onboarding : LauncherScreen
    data object Player : LauncherScreen
    data object AllApps : LauncherScreen
    data object Settings : LauncherScreen
    data object AllowedPlayersPicker : LauncherScreen
    data class GesturePicker(val gesture: LauncherGesture) : LauncherScreen

    companion object {
        fun serialize(screen: LauncherScreen): String = when (screen) {
            Onboarding -> "onboarding"
            Player -> "player"
            AllApps -> "all_apps"
            Settings -> "settings"
            AllowedPlayersPicker -> "allowed_players"
            is GesturePicker -> "picker:${screen.gesture.name}"
        }

        fun deserialize(raw: String): LauncherScreen = when {
            raw == "onboarding" -> Onboarding
            raw == "all_apps" -> AllApps
            raw == "settings" -> Settings
            raw == "allowed_players" -> AllowedPlayersPicker
            raw.startsWith("picker:") -> runCatching {
                GesturePicker(LauncherGesture.valueOf(raw.removePrefix("picker:")))
            }.getOrDefault(Player)
            else -> Player
        }

        /** Permite usar `rememberSaveable(stateSaver = LauncherScreen.Saver)` en Compose. */
        val Saver: Saver<LauncherScreen, String> = Saver(
            save = { serialize(it) },
            restore = { deserialize(it) },
        )
    }
}

@Composable
fun LauncherApp(
    screen: LauncherScreen,
    onNavigate: (LauncherScreen) -> Unit,
    hasNotificationAccess: Boolean,
) {
    val context = LocalContext.current
    val playback by MediaSessionRepository.playback.collectAsStateWithLifecycle()
    val apps by AppsRepository.apps.collectAsStateWithLifecycle()
    val bindings by GestureSettings.bindings.collectAsStateWithLifecycle()
    val prefs by LauncherPreferences.state.collectAsStateWithLifecycle()

    // Resuelve cada gesto a su AppInfo (null si no está asignado o ya no existe).
    val gestureApps = remember(apps, bindings) {
        LauncherGesture.entries.associateWith { g -> bindings[g]?.let(AppsRepository::find) }
    }

    // Apps seleccionadas como reproductores permitidos (deduplicadas por paquete).
    val allowedPlayerApps = remember(apps, prefs.allowedMediaPackages) {
        if (prefs.allowedMediaPackages.isEmpty()) emptyList()
        else apps.filter { it.packageName in prefs.allowedMediaPackages }
            .distinctBy { it.packageName }
    }
    val uniquePackageApps = remember(apps) { apps.distinctBy { it.packageName } }

    val playerActions = remember(context) {
        PlayerActions(
            onPlayPause = MediaSessionRepository::togglePlayPause,
            onNext = MediaSessionRepository::skipToNext,
            onPrevious = MediaSessionRepository::skipToPrevious,
            onSeek = MediaSessionRepository::seekTo,
            onCustomAction = MediaSessionRepository::sendCustomAction,
            onOpenSessionApp = { MediaSessionRepository.openSessionApp(context) },
            onOpenApps = { onNavigate(LauncherScreen.AllApps) },
            onOpenSettings = { onNavigate(LauncherScreen.Settings) },
            onRequestAccess = { NotificationAccess.openSettings(context) },
            onGesture = { gesture ->
                val component = GestureSettings.bindings.value[gesture]
                // Si el gesto está libre o la app ya no existe, abrimos el selector.
                if (component == null || !AppsRepository.launch(context, component)) {
                    onNavigate(LauncherScreen.GesturePicker(gesture))
                }
            },
        )
    }

    // Si el usuario aún no completó el onboarding, mostramos el asistente primero.
    val activeScreen = if (!prefs.onboardingCompleted) LauncherScreen.Onboarding else screen

    AnimatedContent(
        targetState = activeScreen,
        transitionSpec = {
            if (targetState == LauncherScreen.Player) {
                fadeIn() togetherWith (fadeOut() + slideOutVertically { it / 8 })
            } else {
                (fadeIn() + slideInVertically { it / 8 }) togetherWith fadeOut()
            }
        },
        label = "screen",
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) { current ->
        when (current) {
            LauncherScreen.Onboarding -> OnboardingScreen(
                apps = uniquePackageApps,
                prefs = prefs,
                hasNotificationAccess = hasNotificationAccess,
                onRequestAccess = { NotificationAccess.openSettings(context) },
                onToggleAllowedPackage = LauncherPreferences::toggleAllowedMediaPackage,
                onClearAllowedPackages = LauncherPreferences::clearAllowedMediaPackages,
                onToggleSetting = LauncherPreferences::set,
                onFinish = {
                    LauncherPreferences.setOnboardingCompleted(true)
                    onNavigate(LauncherScreen.Player)
                },
            )

            LauncherScreen.Player -> PlayerScreen(
                hasAccess = hasNotificationAccess,
                playback = playback,
                gestureApps = gestureApps,
                prefs = prefs,
                actions = playerActions,
            )

            LauncherScreen.AllApps -> AppGridScreen(
                title = stringResource(R.string.apps_title),
                apps = apps,
                onBack = { onNavigate(LauncherScreen.Player) },
                onAppClick = { app ->
                    AppsRepository.launch(context, app)
                    onNavigate(LauncherScreen.Player)
                },
                miniPlayer = MiniPlayerConfig(
                    position = prefs.miniPlayerPosition,
                    fullWidth = prefs[LauncherToggle.MINI_PLAYER_FULL_WIDTH],
                    playback = playback,
                    onPlayPause = MediaSessionRepository::togglePlayPause,
                    onNext = MediaSessionRepository::skipToNext,
                    onPrevious = MediaSessionRepository::skipToPrevious,
                    onClick = { onNavigate(LauncherScreen.Player) },
                ),
            )

            LauncherScreen.Settings -> SettingsScreen(
                gestureApps = gestureApps,
                allowedPlayerApps = allowedPlayerApps,
                prefs = prefs,
                hasNotificationAccess = hasNotificationAccess,
                onPickGesture = { onNavigate(LauncherScreen.GesturePicker(it)) },
                onPickAllowedPlayers = { onNavigate(LauncherScreen.AllowedPlayersPicker) },
                onOpenOnboarding = { onNavigate(LauncherScreen.Onboarding) },
                onToggle = LauncherPreferences::set,
                onMiniPlayerPositionChange = LauncherPreferences::setMiniPlayerPosition,
                onRequestAccess = { NotificationAccess.openSettings(context) },
                onBack = { onNavigate(LauncherScreen.Player) },
            )

            LauncherScreen.AllowedPlayersPicker -> AppGridScreen(
                title = stringResource(R.string.allowed_players_title),
                apps = uniquePackageApps,
                selectedPackages = prefs.allowedMediaPackages,
                clearSelectionLabel = stringResource(R.string.allowed_players_allow_all_button),
                onBack = { onNavigate(LauncherScreen.Settings) },
                onAppClick = { app ->
                    LauncherPreferences.toggleAllowedMediaPackage(app.packageName)
                },
                onClearSelection = if (prefs.allowedMediaPackages.isNotEmpty()) {
                    { LauncherPreferences.clearAllowedMediaPackages() }
                } else null,
            )

            is LauncherScreen.GesturePicker -> AppGridScreen(
                title = stringResource(current.gesture.labelRes),
                apps = apps,
                selected = gestureApps[current.gesture],
                onBack = { onNavigate(LauncherScreen.Settings) },
                onAppClick = { app ->
                    GestureSettings.set(current.gesture, app.component)
                    onNavigate(LauncherScreen.Settings)
                },
                onClearSelection = {
                    GestureSettings.set(current.gesture, null)
                    onNavigate(LauncherScreen.Settings)
                },
            )
        }
    }
}
