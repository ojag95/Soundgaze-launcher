package com.ojag95.soundgazelauncher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ojag95.soundgazelauncher.R
import com.ojag95.soundgazelauncher.apps.AppInfo
import com.ojag95.soundgazelauncher.apps.AppsRepository
import com.ojag95.soundgazelauncher.gestures.GestureAction
import com.ojag95.soundgazelauncher.gestures.GestureSettings
import com.ojag95.soundgazelauncher.gestures.LauncherGesture
import com.ojag95.soundgazelauncher.gestures.SystemGestureAction
import com.ojag95.soundgazelauncher.gestures.expandNotificationShade
import com.ojag95.soundgazelauncher.gestures.openSystemSettings
import com.ojag95.soundgazelauncher.media.MediaSessionRepository
import com.ojag95.soundgazelauncher.media.NotificationAccess
import com.ojag95.soundgazelauncher.settings.LauncherPreferences
import com.ojag95.soundgazelauncher.settings.LauncherToggle
import com.ojag95.soundgazelauncher.ui.apps.AppContextActions
import com.ojag95.soundgazelauncher.ui.apps.AppGridScreen
import com.ojag95.soundgazelauncher.ui.apps.MiniPlayerConfig
import com.ojag95.soundgazelauncher.ui.onboarding.OnboardingScreen
import com.ojag95.soundgazelauncher.ui.player.PlayerActions
import com.ojag95.soundgazelauncher.ui.player.PlayerScreen
import com.ojag95.soundgazelauncher.ui.settings.SettingsScreen

@Immutable
sealed interface GestureTarget {
    data class App(val app: AppInfo) : GestureTarget
    data class System(val action: SystemGestureAction) : GestureTarget
}

sealed interface LauncherScreen {
    data object Onboarding : LauncherScreen
    data object Player : LauncherScreen
    data object AllApps : LauncherScreen
    data object Settings : LauncherScreen
    data object AllowedPlayersPicker : LauncherScreen
    data object HiddenAppsManager : LauncherScreen
    data class GesturePicker(val gesture: LauncherGesture) : LauncherScreen

    companion object {
        fun serialize(screen: LauncherScreen): String = when (screen) {
            Onboarding -> "onboarding"
            Player -> "player"
            AllApps -> "all_apps"
            Settings -> "settings"
            AllowedPlayersPicker -> "allowed_players"
            HiddenAppsManager -> "hidden_apps"
            is GesturePicker -> "picker:${screen.gesture.name}"
        }

        fun deserialize(raw: String): LauncherScreen = when {
            raw == "onboarding" -> Onboarding
            raw == "all_apps" -> AllApps
            raw == "settings" -> Settings
            raw == "allowed_players" -> AllowedPlayersPicker
            raw == "hidden_apps" -> HiddenAppsManager
            raw.startsWith("picker:") -> runCatching {
                GesturePicker(LauncherGesture.valueOf(raw.removePrefix("picker:")))
            }.getOrDefault(Player)
            else -> Player
        }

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
    onOledActiveChange: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val playback by MediaSessionRepository.playback.collectAsStateWithLifecycle()
    val apps by AppsRepository.apps.collectAsStateWithLifecycle()
    val bindings by GestureSettings.bindings.collectAsStateWithLifecycle()
    val prefs by LauncherPreferences.state.collectAsStateWithLifecycle()

    val gestureTargets = remember(apps, bindings) {
        LauncherGesture.entries.associateWith { g ->
            when (val action = bindings[g]) {
                is GestureAction.LaunchApp -> AppsRepository.find(action.component)?.let(GestureTarget::App)
                is GestureAction.System -> GestureTarget.System(action.action)
                null -> null
            }
        }
    }

    val allowedPlayerApps = remember(apps, prefs.allowedMediaPackages) {
        if (prefs.allowedMediaPackages.isEmpty()) emptyList()
        else apps.filter { it.packageName in prefs.allowedMediaPackages }
            .distinctBy { it.packageName }
    }
    val uniquePackageApps = remember(apps) { apps.distinctBy { it.packageName } }
    val visibleDrawerApps = remember(apps, prefs.hiddenPackages) {
        if (prefs.hiddenPackages.isEmpty()) apps
        else apps.filterNot { it.packageName in prefs.hiddenPackages }
    }
    val hiddenApps = remember(uniquePackageApps, prefs.hiddenPackages) {
        if (prefs.hiddenPackages.isEmpty()) emptyList()
        else uniquePackageApps.filter { it.packageName in prefs.hiddenPackages }
    }
    val drawerContextActions = remember(context) {
        AppContextActions(
            onAppInfo = { AppsRepository.openAppInfo(context, it.packageName) },
            onUninstall = { AppsRepository.uninstall(context, it.packageName) },
            onHide = { LauncherPreferences.hidePackage(it.packageName) },
            onTogglePin = { LauncherPreferences.togglePinnedPackage(it.packageName) },
        )
    }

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
                when (val action = GestureSettings.bindings.value[gesture]) {
                    null -> onNavigate(LauncherScreen.GesturePicker(gesture))
                    is GestureAction.LaunchApp -> {
                        if (!AppsRepository.launch(context, action.component)) {
                            onNavigate(LauncherScreen.GesturePicker(gesture))
                        }
                    }
                    is GestureAction.System -> when (action.action) {
                        SystemGestureAction.OPEN_APP_DRAWER -> onNavigate(LauncherScreen.AllApps)
                        SystemGestureAction.EXPAND_NOTIFICATIONS -> expandNotificationShade(context)
                        SystemGestureAction.OPEN_LAUNCHER_SETTINGS -> onNavigate(LauncherScreen.Settings)
                        SystemGestureAction.OPEN_SYSTEM_SETTINGS -> openSystemSettings(context)
                    }
                }
            },
        )
    }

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
                gestureTargets = gestureTargets,
                prefs = prefs,
                actions = playerActions,
                onOledActiveChange = onOledActiveChange,
            )

            LauncherScreen.AllApps -> AppGridScreen(
                title = stringResource(R.string.apps_title),
                apps = visibleDrawerApps,
                pinnedPackages = prefs.pinnedPackages,
                onBack = { onNavigate(LauncherScreen.Player) },
                onAppClick = { app ->
                    AppsRepository.launch(context, app)
                    onNavigate(LauncherScreen.Player)
                },
                contextActions = drawerContextActions,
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
                gestureTargets = gestureTargets,
                allowedPlayerApps = allowedPlayerApps,
                hiddenApps = hiddenApps,
                prefs = prefs,
                hasNotificationAccess = hasNotificationAccess,
                onPickGesture = { onNavigate(LauncherScreen.GesturePicker(it)) },
                onPickAllowedPlayers = { onNavigate(LauncherScreen.AllowedPlayersPicker) },
                onPickHiddenApps = { onNavigate(LauncherScreen.HiddenAppsManager) },
                onOpenOnboarding = { onNavigate(LauncherScreen.Onboarding) },
                onToggle = LauncherPreferences::set,
                onMiniPlayerPositionChange = LauncherPreferences::setMiniPlayerPosition,
                onPlayerStyleChange = LauncherPreferences::setPlayerStyle,
                onColorGradientIntensityChange = LauncherPreferences::setColorGradientIntensity,
                onTrackAlignmentChange = LauncherPreferences::setTrackAlignment,
                onPlayerFontStyleChange = LauncherPreferences::setPlayerFontStyle,
                onToggleOledElement = LauncherPreferences::toggleOledElement,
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

            LauncherScreen.HiddenAppsManager -> AppGridScreen(
                title = stringResource(R.string.hidden_apps_title),
                apps = uniquePackageApps,
                selectedPackages = prefs.hiddenPackages,
                clearSelectionLabel = stringResource(R.string.hidden_apps_show_all_button),
                onBack = { onNavigate(LauncherScreen.Settings) },
                onAppClick = { app ->
                    LauncherPreferences.toggleHiddenPackage(app.packageName)
                },
                onClearSelection = if (prefs.hiddenPackages.isNotEmpty()) {
                    { LauncherPreferences.clearHiddenPackages() }
                } else null,
            )

            is LauncherScreen.GesturePicker -> AppGridScreen(
                title = stringResource(current.gesture.labelRes),
                apps = apps,
                selected = (gestureTargets[current.gesture] as? GestureTarget.App)?.app,
                systemActions = SystemGestureAction.entries,
                selectedSystemAction = (gestureTargets[current.gesture] as? GestureTarget.System)?.action,
                onSystemActionClick = { action ->
                    GestureSettings.set(current.gesture, GestureAction.System(action))
                    onNavigate(LauncherScreen.Settings)
                },
                onBack = { onNavigate(LauncherScreen.Settings) },
                onAppClick = { app ->
                    GestureSettings.set(current.gesture, GestureAction.LaunchApp(app.component))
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
