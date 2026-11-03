package com.soundgaze.launcher.media

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.MainThread
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import com.soundgaze.launcher.apps.AppsRepository
import com.soundgaze.launcher.settings.LauncherPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Observa las sesiones multimedia activas del sistema mediante [MediaSessionManager]
 * y expone el estado de reproducción como [StateFlow].
 *
 * Requiere que el usuario haya concedido acceso a notificaciones a
 * [MediaNotificationListener]; sin él, [MediaSessionManager.getActiveSessions] lanza
 * [SecurityException].
 */
object MediaSessionRepository {

    private const val TAG = "MediaSessionRepo"
    private const val CUSTOM_ICON_SIZE_DP = 32

    private val _playback = MutableStateFlow<MediaPlaybackInfo?>(null)
    /** Sesión multimedia más relevante (la que está sonando o, si no, la de mayor prioridad). */
    val playback: StateFlow<MediaPlaybackInfo?> = _playback.asStateFlow()

    private val _isObserving = MutableStateFlow(false)
    val isObserving: StateFlow<Boolean> = _isObserving.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var appContext: Context? = null
    private var sessionManager: MediaSessionManager? = null

    init {
        // Si el usuario cambia los reproductores permitidos en Ajustes, reevaluamos la sesión activa.
        scope.launch {
            LauncherPreferences.state
                .map { it.allowedMediaPackages }
                .distinctUntilChanged()
                .collect { if (sessionManager != null) refresh() }
        }
    }

    /** Controladores registrados, en el orden de prioridad que da el sistema. */
    private var controllers: List<MediaController> = emptyList()
    private val callbacks = mutableMapOf<MediaSession.Token, MediaController.Callback>()
    private var activeController: MediaController? = null

    /** Caché de nombres de apps por packageName para no consultar PackageManager en cada evento. */
    private val appLabelCache = mutableMapOf<String, String>()

    /** Iconos de acciones personalizadas, por "paquete:idRecurso". */
    private val customIconCache = mutableMapOf<String, ImageBitmap?>()

    /** Caché del último Bitmap convertido a ImageBitmap para no recrearlo en cada tick de estado. */
    private var cachedBitmapRef: Bitmap? = null
    private var cachedImageBitmap: ImageBitmap? = null

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { list ->
            onSessionsChanged(list.orEmpty())
        }

    /** Empieza a observar las sesiones. Es idempotente. */
    @MainThread
    fun start(context: Context) {
        if (sessionManager != null) return
        val ctx = context.applicationContext
        val manager = ctx.getSystemService(MediaSessionManager::class.java) ?: return
        val component = ComponentName(ctx, MediaNotificationListener::class.java)
        try {
            manager.addOnActiveSessionsChangedListener(sessionsListener, component, mainHandler)
            appContext = ctx
            sessionManager = manager
            _isObserving.value = true
            onSessionsChanged(manager.getActiveSessions(component))
        } catch (e: SecurityException) {
            Log.w(TAG, "Sin acceso a notificaciones; no se pueden leer las sesiones", e)
        }
    }

    /** Deja de observar y libera los callbacks. */
    @MainThread
    fun stop() {
        sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        sessionManager = null
        controllers.forEach { c -> callbacks[c.sessionToken]?.let(c::unregisterCallback) }
        controllers = emptyList()
        callbacks.clear()
        activeController = null
        cachedBitmapRef = null
        cachedImageBitmap = null
        _isObserving.value = false
        _playback.value = null
    }

    // region Controles de transporte

    fun play() { activeController?.transportControls?.play() }
    fun pause() { activeController?.transportControls?.pause() }
    fun togglePlayPause() { if (_playback.value?.isPlaying == true) pause() else play() }
    fun skipToNext() { activeController?.transportControls?.skipToNext() }
    fun skipToPrevious() { activeController?.transportControls?.skipToPrevious() }
    fun seekTo(positionMs: Long) { activeController?.transportControls?.seekTo(positionMs) }

    /** Ejecuta una acción personalizada de la sesión activa (p. ej. aleatorio). */
    fun sendCustomAction(action: String) {
        val controller = activeController ?: return
        val custom = controller.playbackState?.customActions?.firstOrNull { it.action == action }
        controller.transportControls.sendCustomAction(action, custom?.extras)
    }

    /**
     * Abre la pantalla de la app que controla la sesión activa. Usa el
     * `sessionActivity` que publica la app y, si no existe, su actividad principal.
     * Devuelve `false` si no hay sesión o no se pudo abrir.
     */
    fun openSessionApp(context: Context): Boolean {
        val controller = activeController ?: return false
        controller.sessionActivity?.let { pendingIntent ->
            try {
                val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                        .toBundle()
                } else null
                pendingIntent.send(context, 0, null, null, null, null, options)
                return true
            } catch (e: PendingIntent.CanceledException) {
                Log.w(TAG, "sessionActivity cancelado", e)
            }
        }
        return AppsRepository.launchPackage(context, controller.packageName)
    }

    // endregion

    private fun onSessionsChanged(newList: List<MediaController>) {
        val newTokens = newList.map { it.sessionToken }.toSet()

        // Quita callbacks de sesiones que ya no existen.
        controllers.filter { it.sessionToken !in newTokens }.forEach { old ->
            callbacks.remove(old.sessionToken)?.let(old::unregisterCallback)
        }

        // Reutiliza los controladores ya registrados y registra los nuevos.
        val previous = controllers.associateBy { it.sessionToken }
        controllers = newList.map { candidate ->
            previous[candidate.sessionToken] ?: candidate.also { c ->
                val cb = createCallback()
                c.registerCallback(cb, mainHandler)
                callbacks[c.sessionToken] = cb
            }
        }
        refresh()
    }

    private fun createCallback() = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = refresh()
        override fun onMetadataChanged(metadata: MediaMetadata?) = refresh()
        override fun onSessionDestroyed() = refresh()
    }

    private fun refresh() {
        val allowed = LauncherPreferences.state.value.allowedMediaPackages
        val eligible = if (allowed.isEmpty()) {
            controllers
        } else {
            controllers.filter { it.packageName in allowed }
        }
        val chosen = eligible.firstOrNull { it.playbackState.isActivelyPlaying() }
            ?: eligible.firstOrNull()
        activeController = chosen
        _playback.value = chosen?.toInfo()
    }

    private fun PlaybackState?.isActivelyPlaying(): Boolean = when (this?.state) {
        PlaybackState.STATE_PLAYING,
        PlaybackState.STATE_BUFFERING,
        PlaybackState.STATE_CONNECTING,
        PlaybackState.STATE_FAST_FORWARDING,
        PlaybackState.STATE_REWINDING -> true
        else -> false
    }

    private fun MediaController.toInfo(): MediaPlaybackInfo {
        val meta = metadata
        val state = playbackState
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 }
        return MediaPlaybackInfo(
            packageName = packageName,
            appLabel = resolveAppLabel(packageName),
            title = meta?.getText(MediaMetadata.METADATA_KEY_TITLE)?.toString()
                ?: meta?.getText(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.toString(),
            artist = meta?.getText(MediaMetadata.METADATA_KEY_ARTIST)?.toString()
                ?: meta?.getText(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.toString()
                ?: meta?.getText(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)?.toString(),
            album = meta?.getText(MediaMetadata.METADATA_KEY_ALBUM)?.toString(),
            artwork = meta?.artworkImageBitmap(),
            durationMs = duration,
            status = PlaybackStatus.from(state?.state),
            positionMs = state?.position ?: 0L,
            positionUpdateTime = state?.lastPositionUpdateTime ?: 0L,
            playbackSpeed = state?.playbackSpeed ?: 1f,
            actions = state?.actions ?: 0L,
            customActions = state?.customActions.orEmpty().map { custom ->
                MediaCustomAction(
                    action = custom.action,
                    name = custom.name.toString(),
                    icon = loadCustomActionIcon(packageName, custom.icon),
                )
            },
        )
    }

    /** Carga el icono (recurso de la app reproductora) una sola vez y lo cachea. */
    private fun loadCustomActionIcon(packageName: String, iconRes: Int): ImageBitmap? {
        if (iconRes == 0) return null
        val key = "$packageName:$iconRes"
        // containsKey en vez de getOrPut: también cacheamos los fallos (null).
        if (customIconCache.containsKey(key)) return customIconCache[key]
        val pm = appContext?.packageManager ?: return null
        val icon = try {
            val res = pm.getResourcesForApplication(packageName)
            ResourcesCompat.getDrawable(res, iconRes, null)?.let { drawable ->
                val size = (CUSTOM_ICON_SIZE_DP * res.displayMetrics.density).toInt()
                drawable.toBitmap(size, size).asImageBitmap()
            }
        } catch (e: Exception) {
            // NameNotFound, Resources.NotFound u otros: simplemente no hay icono.
            Log.w(TAG, "No se pudo cargar el icono $iconRes de $packageName", e)
            null
        }
        customIconCache[key] = icon
        return icon
    }

    private fun MediaMetadata.artworkImageBitmap(): ImageBitmap? {
        val raw = getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: return null
        if (raw === cachedBitmapRef) return cachedImageBitmap
        cachedBitmapRef = raw
        return raw.asImageBitmap().also { cachedImageBitmap = it }
    }

    private fun resolveAppLabel(packageName: String): String =
        appLabelCache.getOrPut(packageName) {
            val pm = appContext?.packageManager ?: return packageName
            try {
                pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
            } catch (_: PackageManager.NameNotFoundException) {
                packageName
            }
        }
}
