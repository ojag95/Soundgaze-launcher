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
import com.soundgaze.launcher.media.MediaSessionRepository
import com.soundgaze.launcher.media.NotificationAccess
import com.soundgaze.launcher.ui.LauncherApp
import com.soundgaze.launcher.ui.LauncherScreen
import com.soundgaze.launcher.ui.theme.SoundgazeLauncherTheme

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
