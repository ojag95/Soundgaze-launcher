package com.soundgaze.launcher.ui.player

import android.content.res.Configuration
import android.media.AudioManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.soundgaze.launcher.R
import com.soundgaze.launcher.apps.AppInfo
import com.soundgaze.launcher.gestures.LauncherGesture
import com.soundgaze.launcher.media.MediaCustomAction
import com.soundgaze.launcher.media.MediaPlaybackInfo
import com.soundgaze.launcher.settings.LauncherPrefs
import com.soundgaze.launcher.settings.LauncherToggle
import com.soundgaze.launcher.system.AudioOutput
import com.soundgaze.launcher.system.BatteryState
import com.soundgaze.launcher.system.MusicVolume
import com.soundgaze.launcher.system.rememberAudioOutput
import com.soundgaze.launcher.system.rememberBatteryState
import com.soundgaze.launcher.ui.media.formatTime
import com.soundgaze.launcher.ui.media.labelRes
import kotlinx.coroutines.delay
import java.util.Date
import kotlin.math.abs

/** Acciones que la pantalla del reproductor puede disparar. */
@androidx.compose.runtime.Immutable
data class PlayerActions(
    val onPlayPause: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onSeek: (Long) -> Unit = {},
    val onOpenSessionApp: () -> Unit = {},
    val onOpenApps: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onRequestAccess: () -> Unit = {},
    val onGesture: (LauncherGesture) -> Unit = {},
    val onCustomAction: (String) -> Unit = {},
)

/**
 * Pantalla principal: reproductor a pantalla completa estilo "walkman".
 *
 * @param gestureApps app asignada a cada gesto (o `null` si está libre).
 */
@Composable
fun PlayerScreen(
    hasAccess: Boolean,
    playback: MediaPlaybackInfo?,
    gestureApps: Map<LauncherGesture, AppInfo?>,
    prefs: LauncherPrefs,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
) {
    val accent = rememberArtworkAccent(
        artwork = playback?.artwork,
        enabled = prefs[LauncherToggle.DYNAMIC_ARTWORK_COLOR],
    )
    ArtworkAccentTheme(accent) {
        PlayerContent(hasAccess, playback, gestureApps, prefs, actions, modifier)
    }
}

@Composable
private fun PlayerContent(
    hasAccess: Boolean,
    playback: MediaPlaybackInfo?,
    gestureApps: Map<LauncherGesture, AppInfo?>,
    prefs: LauncherPrefs,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
) {
    var swipe by remember { mutableStateOf<SwipeProgress?>(null) }
    // Último gesto no nulo: se conserva para la animación de salida del indicador.
    var lastSwipe by remember { mutableStateOf<SwipeProgress?>(null) }
    val artwork = playback?.artwork
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .launcherSwipeGestures(
                onProgress = {
                    swipe = it
                    if (it != null) lastSwipe = it
                },
                onGesture = actions.onGesture,
            )
    ) {
        BlurredBackground(artwork)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopBar(
                prefs = prefs,
                onOpenSettings = actions.onOpenSettings,
                onOpenApps = actions.onOpenApps,
            )

            val artworkClick = if (prefs[LauncherToggle.TAP_ARTWORK_PLAY_PAUSE] && playback != null) {
                actions.onPlayPause
            } else {
                actions.onOpenSessionApp
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Artwork(
                            artwork = artwork,
                            onClick = artworkClick,
                            volumeGesture = prefs[LauncherToggle.ARTWORK_VOLUME_GESTURE],
                            swipeSkipGesture = prefs[LauncherToggle.ARTWORK_SWIPE_SKIP_GESTURE] && playback != null,
                            canSkipNext = playback?.supports(PlaybackState.ACTION_SKIP_TO_NEXT) == true,
                            canSkipPrevious = playback?.supports(PlaybackState.ACTION_SKIP_TO_PREVIOUS) == true,
                            onNext = actions.onNext,
                            onPrevious = actions.onPrevious,
                            modifier = Modifier.aspectRatio(1f, matchHeightConstraintsFirst = true),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                !hasAccess -> AccessPrompt(actions.onRequestAccess)
                                playback == null -> NothingPlaying()
                                else -> NowPlaying(
                                    info = playback,
                                    actions = actions,
                                    showCustomActions = prefs[LauncherToggle.SHOW_CUSTOM_ACTIONS],
                                    wavyProgressBar = prefs[LauncherToggle.WAVY_PROGRESS_BAR],
                                    compact = true,
                                )
                            }
                        }
                        GestureHints(gestureApps)
                    }
                }
            } else {
                // Diseño vertical (Portrait): la portada ocupa el espacio libre.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Artwork(
                        artwork = artwork,
                        onClick = artworkClick,
                        volumeGesture = prefs[LauncherToggle.ARTWORK_VOLUME_GESTURE],
                        swipeSkipGesture = prefs[LauncherToggle.ARTWORK_SWIPE_SKIP_GESTURE] && playback != null,
                        canSkipNext = playback?.supports(PlaybackState.ACTION_SKIP_TO_NEXT) == true,
                        canSkipPrevious = playback?.supports(PlaybackState.ACTION_SKIP_TO_PREVIOUS) == true,
                        onNext = actions.onNext,
                        onPrevious = actions.onPrevious,
                        modifier = Modifier.aspectRatio(1f, matchHeightConstraintsFirst = true),
                    )
                }

                when {
                    !hasAccess -> AccessPrompt(actions.onRequestAccess)
                    playback == null -> NothingPlaying()
                    else -> NowPlaying(
                        info = playback,
                        actions = actions,
                        showCustomActions = prefs[LauncherToggle.SHOW_CUSTOM_ACTIONS],
                        wavyProgressBar = prefs[LauncherToggle.WAVY_PROGRESS_BAR],
                        compact = false,
                    )
                }

                Spacer(Modifier.height(16.dp))
                GestureHints(gestureApps)
            }
        }

        SwipeFeedback(
            visible = (swipe?.fraction ?: 0f) > 0.15f,
            progress = lastSwipe,
            gestureApps = gestureApps,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Composable
private fun BlurredBackground(artwork: ImageBitmap?) {
    Crossfade(targetState = artwork, label = "background") { image ->
        Box(Modifier.fillMaxSize()) {
            if (image != null) {
                // El blur solo tiene efecto en Android 12+; en versiones previas
                // el degradado oscuro mantiene la legibilidad.
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(48.dp)
                        .alpha(0.55f),
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.35f),
                            0.6f to Color.Black.copy(alpha = 0.6f),
                            1f to Color.Black.copy(alpha = 0.9f),
                        )
                    )
            )
        }
    }
}

@Composable
private fun TopBar(prefs: LauncherPrefs, onOpenSettings: () -> Unit, onOpenApps: () -> Unit) {
    // El reloj y la batería solo se muestran en modo pantalla completa para no
    // duplicar la información que ya enseña la barra de estado del sistema.
    val immersive = prefs[LauncherToggle.IMMERSIVE_MODE]
    val battery = rememberBatteryState(enabled = immersive && prefs[LauncherToggle.SHOW_BATTERY])
    val output = rememberAudioOutput(enabled = prefs[LauncherToggle.SHOW_AUDIO_OUTPUT])
    val tint = Color.White.copy(alpha = 0.8f)

    Box(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerTooltipBox(text = stringResource(R.string.action_settings)) {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        painterResource(R.drawable.ic_tune),
                        contentDescription = stringResource(R.string.action_settings),
                        tint = tint,
                    )
                }
            }
            output?.let { AudioOutputIndicator(it, tint) }
        }
        if (immersive) {
            Clock(Modifier.align(Alignment.Center))
        }
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            battery?.let { BatteryIndicator(it, tint) }
            PlayerTooltipBox(text = stringResource(R.string.action_all_apps)) {
                IconButton(onClick = onOpenApps) {
                    Icon(
                        painterResource(R.drawable.ic_apps),
                        contentDescription = stringResource(R.string.action_all_apps),
                        tint = tint,
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioOutputIndicator(output: AudioOutput, tint: Color) {
    Row(
        modifier = Modifier.widthIn(max = 112.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(output.type.iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = output.name ?: stringResource(output.type.labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BatteryIndicator(battery: BatteryState, tint: Color) {
    val low = battery.percent <= 15 && !battery.isCharging
    val color = if (low) MaterialTheme.colorScheme.error else tint
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.battery_level, battery.percent),
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
        Icon(
            painterResource(if (battery.isCharging) R.drawable.ic_battery_charging else R.drawable.ic_battery),
            contentDescription = if (battery.isCharging) stringResource(R.string.battery_charging) else null,
            tint = color,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun Clock(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val formatter = remember(context) { DateFormat.getTimeFormat(context) }
    var text by remember { mutableStateOf(formatter.format(Date())) }
    // Pausa el reloj automáticamente cuando el launcher pasa a segundo plano (ON_STOP).
    LaunchedEffect(formatter, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                text = formatter.format(Date())
                // Se sincroniza con el cambio de minuto (o cada 15s por seguridad).
                delay(60_000 - System.currentTimeMillis() % 60_000)
            }
        }
    }
    Text(
        text = text,
        modifier = modifier,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.titleMedium,
        color = Color.White.copy(alpha = 0.9f),
    )
}

@Composable
private fun Artwork(
    artwork: ImageBitmap?,
    onClick: () -> Unit,
    volumeGesture: Boolean,
    swipeSkipGesture: Boolean,
    canSkipNext: Boolean,
    canSkipPrevious: Boolean,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    val context = LocalContext.current
    val volume = remember(context) { MusicVolume(context.getSystemService(AudioManager::class.java)) }
    // Nivel mostrado mientras se arrastra (null = sin overlay) y último valor para la animación de salida.
    var volumeLevel by remember { mutableStateOf<Float?>(null) }
    var lastVolumeLevel by remember { mutableFloatStateOf(0f) }

    // Progreso de deslizamiento horizontal en la portada (> 0 = derecha, < 0 = izquierda).
    var skipOffset by remember { mutableStateOf<Float?>(null) }
    var lastSkipOffset by remember { mutableFloatStateOf(0f) }

    val currentOnNext by rememberUpdatedState(onNext)
    val currentOnPrevious by rememberUpdatedState(onPrevious)
    val currentCanNext by rememberUpdatedState(canSkipNext)
    val currentCanPrevious by rememberUpdatedState(canSkipPrevious)

    Box(
        modifier = modifier
            .shadow(24.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .then(
                if (volumeGesture && !volume.isFixed) {
                    Modifier.volumeDrag(volume) { level ->
                        volumeLevel = level
                        if (level != null) lastVolumeLevel = level
                    }
                } else Modifier
            )
            .then(
                if (swipeSkipGesture) {
                    Modifier.skipTrackDrag(
                        onProgress = { progress ->
                            skipOffset = progress
                            if (progress != null) lastSkipOffset = progress
                        },
                        onSwipeLeft = { if (currentCanNext) currentOnNext() },
                        onSwipeRight = { if (currentCanPrevious) currentOnPrevious() },
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = artwork, label = "artwork") { image ->
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = stringResource(R.string.media_artwork),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(R.drawable.ic_music_note),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(96.dp),
                    )
                }
            }
        }
        AnimatedVisibility(visible = volumeLevel != null, enter = fadeIn(), exit = fadeOut()) {
            VolumeOverlay(lastVolumeLevel)
        }
        AnimatedVisibility(
            visible = skipOffset != null && abs(skipOffset ?: 0f) > 0.15f,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            SkipTrackOverlay(lastSkipOffset)
        }
    }
}

/**
 * Arrastre horizontal sobre la portada para cambiar de pista:
 * deslizar a la izquierda pasa a la siguiente canción y a la derecha vuelve a la anterior
 * (igual que pasar páginas de portadas). Consume el evento para no activar los gestos de apps.
 */
private fun Modifier.skipTrackDrag(
    onProgress: (Float?) -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
): Modifier = pointerInput(Unit) {
    var accumulated = 0f
    var thresholdPx = 1f
    detectHorizontalDragGestures(
        onDragStart = {
            accumulated = 0f
            thresholdPx = (size.width * 0.25f).coerceAtLeast(56.dp.toPx())
            onProgress(0f)
        },
        onDragEnd = {
            when {
                accumulated <= -thresholdPx -> onSwipeLeft()
                accumulated >= thresholdPx -> onSwipeRight()
            }
            onProgress(null)
        },
        onDragCancel = { onProgress(null) },
        onHorizontalDrag = { change, dragAmount ->
            change.consume()
            accumulated += dragAmount
            onProgress((accumulated / thresholdPx).coerceIn(-1f, 1f))
        },
    )
}

@Composable
private fun SkipTrackOverlay(offsetFraction: Float) {
    val isNext = offsetFraction < 0f
    val ready = abs(offsetFraction) >= 1f
    val label = stringResource(if (isNext) R.string.media_next else R.string.media_previous)
    val iconRes = if (isNext) R.drawable.ic_skip_next else R.drawable.ic_skip_previous

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Black.copy(alpha = 0.75f),
        modifier = Modifier.alpha(0.4f + 0.6f * abs(offsetFraction).coerceIn(0f, 1f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = null,
                tint = if (ready) MaterialTheme.colorScheme.primary else Color.White,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
        }
    }
}

/**
 * Arrastre vertical que ajusta el volumen multimedia: recorrer ~80 % de la altura
 * equivale al rango completo. Consume el arrastre, así que no dispara el gesto de app.
 */
private fun Modifier.volumeDrag(volume: MusicVolume, onLevel: (Float?) -> Unit): Modifier =
    pointerInput(volume) {
        var startVolume = 0
        var accumulated = 0f
        var stepPx = 1f
        detectVerticalDragGestures(
            onDragStart = {
                startVolume = volume.current()
                accumulated = 0f
                stepPx = (size.height * 0.8f / volume.range).coerceAtLeast(8.dp.toPx())
                onLevel(volume.fraction(startVolume))
            },
            onDragEnd = { onLevel(null) },
            onDragCancel = { onLevel(null) },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                accumulated -= dragAmount // Arrastrar hacia arriba sube el volumen.
                val target = (startVolume + (accumulated / stepPx).toInt()).coerceIn(volume.min, volume.max)
                if (target != volume.current()) volume.set(target)
                onLevel(volume.fraction())
            },
        )
    }

@Composable
private fun VolumeOverlay(level: Float) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Black.copy(alpha = 0.7f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(R.drawable.ic_volume_up),
                contentDescription = stringResource(R.string.volume_label),
                tint = Color.White,
            )
            Spacer(Modifier.width(12.dp))
            LinearProgressIndicator(
                progress = { level },
                modifier = Modifier.width(120.dp),
                trackColor = Color.White.copy(alpha = 0.2f),
            )
        }
    }
}

@Composable
private fun NowPlaying(
    info: MediaPlaybackInfo,
    actions: PlayerActions,
    showCustomActions: Boolean,
    wavyProgressBar: Boolean,
    compact: Boolean,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    // Reloj local para que la barra avance solo cuando suena y la pantalla está visible.
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(info.isPlaying, info.positionUpdateTime, lifecycleOwner) {
        now = SystemClock.elapsedRealtime()
        if (!info.isPlaying) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = SystemClock.elapsedRealtime()
                delay(250)
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TrackInfo(info, compact = compact, onClick = actions.onOpenSessionApp)
        Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
        SeekBar(info, now, wavyProgressBar, actions.onSeek)
        Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
        TransportControls(info, actions, compact = compact)
        if (showCustomActions && info.customActions.isNotEmpty()) {
            CustomActionsRow(info.customActions, actions.onCustomAction)
        }
    }
}

/** Fila con los botones extra que publica la app (aleatorio, repetir, me gusta…). */
@Composable
private fun CustomActionsRow(customActions: List<MediaCustomAction>, onAction: (String) -> Unit) {
    val iconTint = Color.White.copy(alpha = 0.85f)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        customActions.take(MAX_CUSTOM_ACTIONS).forEach { custom ->
            PlayerTooltipBox(text = custom.name) {
                val icon = custom.icon
                if (icon != null) {
                    IconButton(onClick = { onAction(custom.action) }) {
                        // Las apps suelen publicar iconos monocromos (negros con canal alfa),
                        // por lo que los teñimos de blanco como el resto de botones.
                        Icon(
                            bitmap = icon,
                            contentDescription = custom.name,
                            tint = iconTint,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                } else {
                    TextButton(onClick = { onAction(custom.action) }) {
                        Text(
                            text = custom.name,
                            color = iconTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private const val MAX_CUSTOM_ACTIONS = 5

@Composable
private fun TrackInfo(info: MediaPlaybackInfo, compact: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = info.title ?: stringResource(R.string.media_unknown_title),
            style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
        )
        info.artist?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        info.album?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${info.appLabel} · ${stringResource(info.status.labelRes())}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.5f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SeekBar(
    info: MediaPlaybackInfo,
    now: Long,
    wavy: Boolean,
    onSeek: (Long) -> Unit,
) {
    val duration = info.durationMs
    if (duration == null) {
        Spacer(Modifier.height(48.dp))
        return
    }
    // Mientras se arrastra, se muestra la posición elegida en vez de la real.
    var dragFraction by remember(info.title, duration) { mutableStateOf<Float?>(null) }
    val fraction = dragFraction
        ?: (info.currentPositionMs(now).toFloat() / duration).coerceIn(0f, 1f)
    val seekEnabled = info.supports(PlaybackState.ACTION_SEEK_TO)

    Column(Modifier.fillMaxWidth()) {
        if (wavy) {
            WavySeekSlider(
                value = fraction,
                isPlaying = info.isPlaying,
                enabled = seekEnabled,
                onValueChange = { dragFraction = it },
                onValueChangeFinished = {
                    dragFraction?.let { onSeek((it * duration).toLong()) }
                    dragFraction = null
                },
            )
        } else {
            Slider(
                value = fraction,
                onValueChange = { dragFraction = it },
                onValueChangeFinished = {
                    dragFraction?.let { onSeek((it * duration).toLong()) }
                    dragFraction = null
                },
                enabled = seekEnabled,
                colors = SliderDefaults.colors(
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                    disabledActiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    disabledThumbColor = Color.Transparent,
                    disabledInactiveTrackColor = Color.White.copy(alpha = 0.2f),
                ),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime((fraction * duration).toLong()), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
            Text(formatTime(duration), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun TransportControls(
    info: MediaPlaybackInfo,
    actions: PlayerActions,
    compact: Boolean = false,
) {
    val sideButtonSize = if (compact) 52.dp else 64.dp
    val sideIconSize = if (compact) 32.dp else 40.dp
    val mainButtonSize = if (compact) 64.dp else 80.dp
    val mainIconSize = if (compact) 36.dp else 44.dp

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val prevLabel = stringResource(R.string.media_previous)
        PlayerTooltipBox(text = prevLabel) {
            IconButton(
                onClick = actions.onPrevious,
                enabled = info.supports(PlaybackState.ACTION_SKIP_TO_PREVIOUS),
                modifier = Modifier.size(sideButtonSize),
            ) {
                Icon(
                    painterResource(R.drawable.ic_skip_previous),
                    contentDescription = prevLabel,
                    tint = Color.White,
                    modifier = Modifier.size(sideIconSize),
                )
            }
        }

        val playPauseLabel = stringResource(if (info.isPlaying) R.string.media_pause else R.string.media_play)
        PlayerTooltipBox(text = playPauseLabel) {
            FilledIconButton(
                onClick = actions.onPlayPause,
                modifier = Modifier.size(mainButtonSize),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Icon(
                    painterResource(if (info.isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                    contentDescription = playPauseLabel,
                    modifier = Modifier.size(mainIconSize),
                )
            }
        }

        val nextLabel = stringResource(R.string.media_next)
        PlayerTooltipBox(text = nextLabel) {
            IconButton(
                onClick = actions.onNext,
                enabled = info.supports(PlaybackState.ACTION_SKIP_TO_NEXT),
                modifier = Modifier.size(sideButtonSize),
            ) {
                Icon(
                    painterResource(R.drawable.ic_skip_next),
                    contentDescription = nextLabel,
                    tint = Color.White,
                    modifier = Modifier.size(sideIconSize),
                )
            }
        }
    }
}

/** Envuelve un botón para mostrar un tooltip al mantenerlo pulsado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerTooltipBox(
    text: String,
    content: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(text) } },
        state = rememberTooltipState(),
        content = content,
    )
}

@Composable
private fun NothingPlaying() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(R.string.media_nothing_playing),
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.media_nothing_playing_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AccessPrompt(onRequestAccess: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.media_access_title), style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(
            stringResource(R.string.media_access_message),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
        )
        Button(onClick = onRequestAccess) { Text(stringResource(R.string.media_access_button)) }
    }
}

/** Fila discreta que recuerda qué app abre cada gesto asignado. */
@Composable
private fun GestureHints(gestureApps: Map<LauncherGesture, AppInfo?>) {
    val assigned = LauncherGesture.entries.mapNotNull { g -> gestureApps[g]?.let { g to it } }
    if (assigned.isEmpty()) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        assigned.forEach { (gesture, app) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(gesture.iconRes),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.4f),
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    app.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.4f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Indicador central que muestra qué app se abrirá al soltar el gesto. */
@Composable
private fun SwipeFeedback(
    visible: Boolean,
    progress: SwipeProgress?,
    gestureApps: Map<LauncherGesture, AppInfo?>,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        val p = progress ?: return@AnimatedVisibility
        val app = gestureApps[p.gesture]
        val ready = p.fraction >= 1f

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Black.copy(alpha = 0.75f),
            modifier = Modifier.alpha(0.4f + 0.6f * p.fraction),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(p.gesture.iconRes),
                    contentDescription = null,
                    tint = if (ready) MaterialTheme.colorScheme.primary else Color.White,
                )
                Spacer(Modifier.width(12.dp))
                if (app != null) {
                    Image(app.icon, contentDescription = null, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = app?.label ?: stringResource(R.string.gesture_unassigned_hint),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
            }
        }
    }
}
