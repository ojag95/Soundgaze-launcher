package com.soundgaze.launcher.ui.player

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.ContentScale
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
import com.soundgaze.launcher.media.MediaPlaybackInfo
import com.soundgaze.launcher.ui.media.formatTime
import com.soundgaze.launcher.ui.media.labelRes
import kotlinx.coroutines.delay
import java.util.Date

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
    actions: PlayerActions,
    modifier: Modifier = Modifier,
) {
    var swipe by remember { mutableStateOf<SwipeProgress?>(null) }
    // Último gesto no nulo: se conserva para la animación de salida del indicador.
    var lastSwipe by remember { mutableStateOf<SwipeProgress?>(null) }
    val artwork = playback?.artwork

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
            TopBar(onOpenSettings = actions.onOpenSettings, onOpenApps = actions.onOpenApps)

            // La portada ocupa el espacio libre y se adapta a pantallas bajas.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Artwork(
                    artwork = artwork,
                    onClick = actions.onOpenSessionApp,
                    modifier = Modifier.aspectRatio(1f, matchHeightConstraintsFirst = true),
                )
            }

            when {
                !hasAccess -> AccessPrompt(actions.onRequestAccess)
                playback == null -> NothingPlaying()
                else -> NowPlaying(playback, actions)
            }

            Spacer(Modifier.height(16.dp))
            GestureHints(gestureApps)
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
private fun TopBar(onOpenSettings: () -> Unit, onOpenApps: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onOpenSettings) {
            Icon(
                painterResource(R.drawable.ic_tune),
                contentDescription = stringResource(R.string.action_gesture_settings),
                tint = Color.White.copy(alpha = 0.8f),
            )
        }
        Clock(Modifier.weight(1f))
        IconButton(onClick = onOpenApps) {
            Icon(
                painterResource(R.drawable.ic_apps),
                contentDescription = stringResource(R.string.action_all_apps),
                tint = Color.White.copy(alpha = 0.8f),
            )
        }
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
private fun Artwork(artwork: ImageBitmap?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .shadow(24.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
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
    }
}

@Composable
private fun NowPlaying(info: MediaPlaybackInfo, actions: PlayerActions) {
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
        TrackInfo(info, onClick = actions.onOpenSessionApp)
        Spacer(Modifier.height(16.dp))
        SeekBar(info, now, actions.onSeek)
        Spacer(Modifier.height(8.dp))
        TransportControls(info, actions)
    }
}

@Composable
private fun TrackInfo(info: MediaPlaybackInfo, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = info.title ?: stringResource(R.string.media_unknown_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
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
private fun SeekBar(info: MediaPlaybackInfo, now: Long, onSeek: (Long) -> Unit) {
    val duration = info.durationMs
    if (duration == null) {
        Spacer(Modifier.height(48.dp))
        return
    }
    // Mientras se arrastra, se muestra la posición elegida en vez de la real.
    var dragFraction by remember(info.title, duration) { mutableStateOf<Float?>(null) }
    val fraction = dragFraction
        ?: (info.currentPositionMs(now).toFloat() / duration).coerceIn(0f, 1f)

    Column(Modifier.fillMaxWidth()) {
        Slider(
            value = fraction,
            onValueChange = { dragFraction = it },
            onValueChangeFinished = {
                dragFraction?.let { onSeek((it * duration).toLong()) }
                dragFraction = null
            },
            enabled = info.supports(PlaybackState.ACTION_SEEK_TO),
            colors = SliderDefaults.colors(
                inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                disabledActiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                disabledThumbColor = Color.Transparent,
                disabledInactiveTrackColor = Color.White.copy(alpha = 0.2f),
            ),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime((fraction * duration).toLong()), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
            Text(formatTime(duration), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun TransportControls(info: MediaPlaybackInfo, actions: PlayerActions) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = actions.onPrevious,
            enabled = info.supports(PlaybackState.ACTION_SKIP_TO_PREVIOUS),
            modifier = Modifier.size(64.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_skip_previous),
                contentDescription = stringResource(R.string.media_previous),
                tint = Color.White,
                modifier = Modifier.size(40.dp),
            )
        }
        FilledIconButton(
            onClick = actions.onPlayPause,
            modifier = Modifier.size(80.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
            Icon(
                painterResource(if (info.isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = stringResource(if (info.isPlaying) R.string.media_pause else R.string.media_play),
                modifier = Modifier.size(44.dp),
            )
        }
        IconButton(
            onClick = actions.onNext,
            enabled = info.supports(PlaybackState.ACTION_SKIP_TO_NEXT),
            modifier = Modifier.size(64.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_skip_next),
                contentDescription = stringResource(R.string.media_next),
                tint = Color.White,
                modifier = Modifier.size(40.dp),
            )
        }
    }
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
