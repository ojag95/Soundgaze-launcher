package com.ojag95.soundgazelauncher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ojag95.soundgazelauncher.media.MediaSessionRepository
import com.ojag95.soundgazelauncher.media.NotificationAccess
import com.ojag95.soundgazelauncher.settings.LauncherPreferences
import com.ojag95.soundgazelauncher.settings.LauncherToggle
import com.ojag95.soundgazelauncher.ui.LauncherApp
import com.ojag95.soundgazelauncher.ui.LauncherScreen
import com.ojag95.soundgazelauncher.ui.theme.SoundgazeLauncherTheme
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var hasNotificationAccess by mutableStateOf(false)

    private var screen by mutableStateOf<LauncherScreen>(LauncherScreen.Player)
    private var oledActive by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.getString(KEY_SCREEN)?.let { saved ->
            screen = LauncherScreen.deserialize(saved)
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })

        observeImmersiveMode()
        observeKeepScreenOn()

        setContent {
            SoundgazeLauncherTheme(darkTheme = true) {
                LauncherApp(
                    screen = screen,
                    onNavigate = { screen = it },
                    hasNotificationAccess = hasNotificationAccess,
                    onOledActiveChange = { oledActive = it },
                )
            }
        }
    }

    private fun observeKeepScreenOn() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    LauncherPreferences.state,
                    MediaSessionRepository.playback,
                ) { prefs, playback ->
                    prefs[LauncherToggle.KEEP_SCREEN_ON] && playback?.isPlaying == true
                }
                    .distinctUntilChanged()
                    .collect { keepOn ->
                        if (keepOn) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
            }
        }
    }

    private fun observeImmersiveMode() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    LauncherPreferences.state,
                    snapshotFlow { screen },
                    snapshotFlow { oledActive },
                ) { prefs, currentScreen, isOled ->
                    val immersive = isOled || prefs[LauncherToggle.IMMERSIVE_MODE]
                    val forceStatusBar = !isOled && currentScreen == LauncherScreen.AllApps
                    immersive to forceStatusBar
                }
                    .distinctUntilChanged()
                    .collect { (immersive, forceStatusBar) ->
                        applySystemBars(immersive = immersive, forceStatusBar = forceStatusBar)
                    }
            }
        }
    }

    private fun applySystemBars(immersive: Boolean, forceStatusBar: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        when {
            !immersive -> controller.show(WindowInsetsCompat.Type.systemBars())
            forceStatusBar -> {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.show(WindowInsetsCompat.Type.statusBars())
                controller.hide(WindowInsetsCompat.Type.navigationBars())
            }
            else -> {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SCREEN, LauncherScreen.serialize(screen))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            screen = LauncherScreen.Player
        }
    }

    override fun onResume() {
        super.onResume()
        hasNotificationAccess = NotificationAccess.isGranted(this)
        if (hasNotificationAccess) {
            MediaSessionRepository.start(this)
        } else {
            MediaSessionRepository.stop()
        }
    }

    companion object {
        private const val KEY_SCREEN = "current_screen"
    }
}
