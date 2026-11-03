package com.soundgaze.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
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
import com.soundgaze.launcher.media.MediaSessionRepository
import com.soundgaze.launcher.media.NotificationAccess
import com.soundgaze.launcher.settings.LauncherPreferences
import com.soundgaze.launcher.settings.LauncherToggle
import com.soundgaze.launcher.ui.LauncherApp
import com.soundgaze.launcher.ui.LauncherScreen
import com.soundgaze.launcher.ui.theme.SoundgazeLauncherTheme
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** Se reevalúa en cada onResume (p. ej. al volver de Ajustes). */
    private var hasNotificationAccess by mutableStateOf(false)

    private var screen by mutableStateOf<LauncherScreen>(LauncherScreen.Player)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.getString(KEY_SCREEN)?.let { saved ->
            screen = LauncherScreen.deserialize(saved)
        }
        // La UI es siempre oscura: iconos claros en las barras del sistema.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        // Un launcher no debe cerrarse al pulsar "Atrás". Las pantallas secundarias
        // registran su propio BackHandler, que tiene prioridad sobre este.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })

        observeImmersiveMode()

        setContent {
            SoundgazeLauncherTheme(darkTheme = true) {
                LauncherApp(
                    screen = screen,
                    onNavigate = { screen = it },
                    hasNotificationAccess = hasNotificationAccess,
                )
            }
        }
    }

    /**
     * Aplica las barras del sistema según la pantalla y la preferencia de pantalla completa:
     * en el cajón de aplicaciones (`AllApps`), la barra de estado permanece siempre visible.
     */
    private fun observeImmersiveMode() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    LauncherPreferences.state,
                    snapshotFlow { screen },
                ) { prefs, currentScreen ->
                    prefs[LauncherToggle.IMMERSIVE_MODE] to (currentScreen == LauncherScreen.AllApps)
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
        // Pulsar "Inicio" estando en el launcher vuelve siempre al reproductor.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            screen = LauncherScreen.Player
        }
    }

    override fun onResume() {
        super.onResume()
        hasNotificationAccess = NotificationAccess.isGranted(this)
        // El servicio arranca el repositorio al conectarse, pero lo iniciamos también
        // aquí por si el sistema aún no lo ha vinculado (start() es idempotente).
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
