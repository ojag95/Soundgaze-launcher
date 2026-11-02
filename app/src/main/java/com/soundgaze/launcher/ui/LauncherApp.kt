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
import com.soundgaze.launcher.ui.apps.AppGridScreen
import com.soundgaze.launcher.ui.player.PlayerActions
import com.soundgaze.launcher.ui.player.PlayerScreen
import com.soundgaze.launcher.ui.settings.GestureSettingsScreen

/** Pantallas del launcher. La navegación es un simple estado, sin librerías extra. */
sealed interface LauncherScreen {
    data object Player : LauncherScreen
    data object AllApps : LauncherScreen
    data object GestureSettings : LauncherScreen
    data class GesturePicker(val gesture: LauncherGesture) : LauncherScreen

    companion object {
        fun serialize(screen: LauncherScreen): String = when (screen) {
            Player -> "player"
            AllApps -> "all_apps"
            GestureSettings -> "gesture_settings"
            is GesturePicker -> "picker:${screen.gesture.name}"
        }

        fun deserialize(raw: String): LauncherScreen = when {
            raw == "all_apps" -> AllApps
            raw == "gesture_settings" -> GestureSettings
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

    // Resuelve cada gesto a su AppInfo (null si no está asignado o ya no existe).
    val gestureApps = remember(apps, bindings) {
        LauncherGesture.entries.associateWith { g -> bindings[g]?.let(AppsRepository::find) }
    }

    val playerActions = remember(context) {
        PlayerActions(
            onPlayPause = MediaSessionRepository::togglePlayPause,
            onNext = MediaSessionRepository::skipToNext,
            onPrevious = MediaSessionRepository::skipToPrevious,
            onSeek = MediaSessionRepository::seekTo,
            onOpenSessionApp = { MediaSessionRepository.openSessionApp(context) },
            onOpenApps = { onNavigate(LauncherScreen.AllApps) },
            onOpenSettings = { onNavigate(LauncherScreen.GestureSettings) },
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

    AnimatedContent(
        targetState = screen,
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
            LauncherScreen.Player -> PlayerScreen(
                hasAccess = hasNotificationAccess,
                playback = playback,
                gestureApps = gestureApps,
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
            )

            LauncherScreen.GestureSettings -> GestureSettingsScreen(
                gestureApps = gestureApps,
                hasNotificationAccess = hasNotificationAccess,
                onPickGesture = { onNavigate(LauncherScreen.GesturePicker(it)) },
                onRequestAccess = { NotificationAccess.openSettings(context) },
                onBack = { onNavigate(LauncherScreen.Player) },
            )

            is LauncherScreen.GesturePicker -> AppGridScreen(
                title = stringResource(current.gesture.labelRes),
                apps = apps,
                selected = gestureApps[current.gesture],
                onBack = { onNavigate(LauncherScreen.GestureSettings) },
                onAppClick = { app ->
                    GestureSettings.set(current.gesture, app.component)
                    onNavigate(LauncherScreen.GestureSettings)
                },
                onClearSelection = {
                    GestureSettings.set(current.gesture, null)
                    onNavigate(LauncherScreen.GestureSettings)
                },
            )
        }
    }
}
