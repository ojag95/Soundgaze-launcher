package com.ojag95.soundgazelauncher.ui.player

import android.content.res.Configuration
import android.media.AudioManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ojag95.soundgazelauncher.R
import com.ojag95.soundgazelauncher.gestures.LauncherGesture
import com.ojag95.soundgazelauncher.media.MediaCustomAction
import com.ojag95.soundgazelauncher.media.MediaPlaybackInfo
import com.ojag95.soundgazelauncher.settings.LauncherPrefs
import com.ojag95.soundgazelauncher.settings.LauncherToggle
import com.ojag95.soundgazelauncher.settings.OledElement
import com.ojag95.soundgazelauncher.settings.PlayerFontStyle
import com.ojag95.soundgazelauncher.settings.PlayerStyle
import com.ojag95.soundgazelauncher.settings.TrackAlignment
import com.ojag95.soundgazelauncher.system.AudioOutput
import com.ojag95.soundgazelauncher.system.BatteryState
import com.ojag95.soundgazelauncher.system.MusicVolume
import com.ojag95.soundgazelauncher.system.rememberAudioOutput
import com.ojag95.soundgazelauncher.system.rememberBatteryState
import com.ojag95.soundgazelauncher.ui.GestureTarget
import com.ojag95.soundgazelauncher.ui.media.formatTime
import com.ojag95.soundgazelauncher.ui.media.labelRes
import kotlinx.coroutines.delay
import java.util.Date
import kotlin.math.abs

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

@Composable
fun PlayerScreen(
    hasAccess: Boolean,
    playback: MediaPlaybackInfo?,
    gestureTargets: Map<LauncherGesture, GestureTarget?>,
    prefs: LauncherPrefs,
    actions: PlayerActions,
    onOledActiveChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = rememberArtworkColors(
        artwork = playback?.artwork,
        extractAccent = prefs[LauncherToggle.DYNAMIC_ARTWORK_COLOR],
        extractDominant = prefs.playerStyle == PlayerStyle.COLOR_GRADIENT,
    )
    val dominantColor by animateColorAsState(
        targetValue = colors.dominant ?: Color.Black,
        animationSpec = tween(durationMillis = 600),
        label = "dominant",
    )
    ArtworkAccentTheme(colors.accent) {
        PlayerContent(
            hasAccess = hasAccess,
            playback = playback,
            gestureTargets = gestureTargets,
            prefs = prefs,
            actions = actions,
            dominantColor = dominantColor,
            onOledActiveChange = onOledActiveChange,
            modifier = modifier,
        )
    }
}

private const val OLED_IDLE_TIMEOUT_MS = 20_000L

@Composable
private fun PlayerContent(
    hasAccess: Boolean,
    playback: MediaPlaybackInfo?,
    gestureTargets: Map<LauncherGesture, GestureTarget?>,
    prefs: LauncherPrefs,
    actions: PlayerActions,
    dominantColor: Color,
    onOledActiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var swipe by remember { mutableStateOf<SwipeProgress?>(null) }
    var lastSwipe by remember { mutableStateOf<SwipeProgress?>(null) }
    var isLocked by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var isOledActive by remember { mutableStateOf(false) }
    val oledEnabled = prefs[LauncherToggle.OLED_SCREEN_SAVER]

    LaunchedEffect(oledEnabled, isOledActive) {
        onOledActiveChange(oledEnabled && isOledActive)
    }
    DisposableEffect(Unit) {
        onDispose { onOledActiveChange(false) }
    }

    LaunchedEffect(oledEnabled, interactionTick) {
        isOledActive = false
        if (oledEnabled) {
            delay(OLED_IDLE_TIMEOUT_MS)
            isOledActive = true
        }
    }

    val artwork = playback?.artwork
    val style = prefs.playerStyle
    val intensity = prefs.colorGradientIntensity.coerceIn(0.2f, 1.0f)
    val isClassic = style == PlayerStyle.CLASSIC
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(oledEnabled) {
                if (!oledEnabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed }) {
                            interactionTick++
                        }
                    }
                }
            }
            .launcherSwipeGestures(
                enabled = !isLocked,
                onProgress = {
                    swipe = it
                    if (it != null) lastSwipe = it
                },
                onGesture = actions.onGesture,
            )
    ) {
        BlurredBackground(artwork, style, dominantColor, intensity)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopBar(
                prefs = prefs,
                isLocked = isLocked,
                onToggleLock = { isLocked = !isLocked },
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
                    if (isClassic) {
                        Box(
                            modifier = Modifier
                                .weight(0.45f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Artwork(
                                artwork = artwork,
                                showArtworkCard = true,
                                gesturesEnabled = !isLocked,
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
                    } else {
                        Artwork(
                            artwork = null,
                            showArtworkCard = false,
                            gesturesEnabled = !isLocked,
                            onClick = artworkClick,
                            volumeGesture = prefs[LauncherToggle.ARTWORK_VOLUME_GESTURE],
                            swipeSkipGesture = prefs[LauncherToggle.ARTWORK_SWIPE_SKIP_GESTURE] && playback != null,
                            canSkipNext = playback?.supports(PlaybackState.ACTION_SKIP_TO_NEXT) == true,
                            canSkipPrevious = playback?.supports(PlaybackState.ACTION_SKIP_TO_PREVIOUS) == true,
                            onNext = actions.onNext,
                            onPrevious = actions.onPrevious,
                            modifier = Modifier
                                .weight(0.38f)
                                .fillMaxHeight(),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(if (isClassic) 0.55f else 0.62f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                !hasAccess -> AccessPrompt(actions.onRequestAccess)
                                playback == null -> NothingPlaying()
                                else -> NowPlaying(
                                    info = playback,
                                    actions = actions,
                                    prefs = prefs,
                                    locked = isLocked,
                                    compact = true,
                                )
                            }
                        }
                        if (prefs[LauncherToggle.SHOW_GESTURE_HINTS]) {
                            GestureHints(gestureTargets)
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Artwork(
                        artwork = artwork,
                        showArtworkCard = isClassic,
                        gesturesEnabled = !isLocked,
                        onClick = artworkClick,
                        volumeGesture = prefs[LauncherToggle.ARTWORK_VOLUME_GESTURE],
                        swipeSkipGesture = prefs[LauncherToggle.ARTWORK_SWIPE_SKIP_GESTURE] && playback != null,
                        canSkipNext = playback?.supports(PlaybackState.ACTION_SKIP_TO_NEXT) == true,
                        canSkipPrevious = playback?.supports(PlaybackState.ACTION_SKIP_TO_PREVIOUS) == true,
                        onNext = actions.onNext,
                        onPrevious = actions.onPrevious,
                        modifier = if (isClassic) {
                            Modifier.aspectRatio(1f, matchHeightConstraintsFirst = true)
                        } else {
                            Modifier.fillMaxSize()
                        },
                    )
                }

                when {
                    !hasAccess -> AccessPrompt(actions.onRequestAccess)
                    playback == null -> NothingPlaying()
                    else -> NowPlaying(
                        info = playback,
                        actions = actions,
                        prefs = prefs,
                        locked = isLocked,
                        compact = false,
                    )
                }

                Spacer(Modifier.height(if (prefs[LauncherToggle.SHOW_GESTURE_HINTS]) 16.dp else 8.dp))
                if (prefs[LauncherToggle.SHOW_GESTURE_HINTS]) {
                    GestureHints(gestureTargets)
                }
            }
        }

        SwipeFeedback(
            visible = !isLocked && (swipe?.fraction ?: 0f) > 0.15f,
            progress = lastSwipe,
            gestureTargets = gestureTargets,
            modifier = Modifier.align(Alignment.Center),
        )

        AnimatedVisibility(
            visible = oledEnabled && isOledActive,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            OledScreenSaver(
                playback = playback,
                elements = prefs.oledElements,
                onWake = {
                    isOledActive = false
                    interactionTick++
                },
            )
        }
    }
}

@Composable
private fun BlurredBackground(
    artwork: ImageBitmap?,
    style: PlayerStyle,
    dominantColor: Color,
    intensity: Float,
) {
    Crossfade(targetState = artwork to style, label = "background") { (image, currentStyle) ->
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            if (image != null) {
                val imageModifier = when (currentStyle) {
                    PlayerStyle.CLASSIC -> Modifier
                        .fillMaxSize()
                        .blur(48.dp)
                        .alpha(0.55f)
                    PlayerStyle.FULLSCREEN_ARTWORK,
                    PlayerStyle.COLOR_GRADIENT -> Modifier
                        .fillMaxSize()
                        .alpha(0.95f)
                }
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = imageModifier,
                )
            }
            val tintedColor = lerp(Color.Black, dominantColor, 0.3f + 0.7f * intensity)
            val scrimBrush = when (currentStyle) {
                PlayerStyle.CLASSIC -> Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.35f),
                    0.6f to Color.Black.copy(alpha = 0.6f),
                    1f to Color.Black.copy(alpha = 0.9f),
                )
                PlayerStyle.FULLSCREEN_ARTWORK -> Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.45f),
                    0.35f to Color.Black.copy(alpha = 0.1f),
                    0.65f to Color.Black.copy(alpha = 0.45f),
                    1f to Color.Black.copy(alpha = 0.88f),
                )
                PlayerStyle.COLOR_GRADIENT -> Brush.verticalGradient(
                    0f to tintedColor.copy(alpha = 0.25f + 0.35f * intensity),
                    0.35f to tintedColor.copy(alpha = 0.05f + 0.08f * intensity),
                    0.62f to tintedColor.copy(alpha = 0.35f + 0.35f * intensity),
                    1f to tintedColor.copy(alpha = 0.75f + 0.23f * intensity),
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(scrimBrush)
            )
        }
    }
}

@Composable
private fun TopBar(
    prefs: LauncherPrefs,
    isLocked: Boolean,
    onToggleLock: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenApps: () -> Unit,
) {
    val immersive = prefs[LauncherToggle.IMMERSIVE_MODE]
    val battery = rememberBatteryState(enabled = immersive && prefs[LauncherToggle.SHOW_BATTERY])
    val output = rememberAudioOutput(enabled = prefs[LauncherToggle.SHOW_AUDIO_OUTPUT])
    val tint = Color.White.copy(alpha = 0.8f)

    Box(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isLocked) {
                PlayerTooltipBox(text = stringResource(R.string.action_settings)) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            painterResource(R.drawable.ic_tune),
                            contentDescription = stringResource(R.string.action_settings),
                            tint = tint,
                        )
                    }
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
            PlayerTooltipBox(
                text = stringResource(if (isLocked) R.string.action_unlock else R.string.action_lock)
            ) {
                IconButton(onClick = onToggleLock) {
                    Icon(
                        painterResource(if (isLocked) R.drawable.ic_lock else R.drawable.ic_lock_open),
                        contentDescription = stringResource(if (isLocked) R.string.action_unlock else R.string.action_lock),
                        tint = if (isLocked) MaterialTheme.colorScheme.primary else tint,
                    )
                }
            }
            if (!isLocked) {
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
    LaunchedEffect(formatter, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                text = formatter.format(Date())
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
    showArtworkCard: Boolean,
    gesturesEnabled: Boolean,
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
    var volumeLevel by remember { mutableStateOf<Float?>(null) }
    var lastVolumeLevel by remember { mutableFloatStateOf(0f) }

    var skipOffset by remember { mutableStateOf<Float?>(null) }
    var lastSkipOffset by remember { mutableFloatStateOf(0f) }

    val currentOnNext by rememberUpdatedState(onNext)
    val currentOnPrevious by rememberUpdatedState(onPrevious)
    val currentCanNext by rememberUpdatedState(canSkipNext)
    val currentCanPrevious by rememberUpdatedState(canSkipPrevious)

    val cardModifier = if (showArtworkCard) {
        Modifier
            .shadow(24.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(cardModifier)
            .clickable(
                enabled = gesturesEnabled,
                interactionSource = null,
                indication = if (showArtworkCard) androidx.compose.foundation.LocalIndication.current else null,
                onClick = onClick,
            )
            .then(
                if (gesturesEnabled && volumeGesture && !volume.isFixed) {
                    Modifier.volumeDrag(volume) { level ->
                        volumeLevel = level
                        if (level != null) lastVolumeLevel = level
                    }
                } else Modifier
            )
            .then(
                if (gesturesEnabled && swipeSkipGesture) {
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
        if (showArtworkCard) {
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
                accumulated -= dragAmount 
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
    prefs: LauncherPrefs,
    locked: Boolean,
    compact: Boolean,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TrackInfo(
            info = info,
            compact = compact,
            alignment = prefs.trackAlignment,
            fontStyle = prefs.playerFontStyle,
            enabled = !locked,
            onClick = actions.onOpenSessionApp,
        )
        Spacer(Modifier.height(if (compact) 4.dp else 16.dp))
        SeekBar(
            info = info,
            wavy = prefs[LauncherToggle.WAVY_PROGRESS_BAR],
            locked = locked,
            onSeek = actions.onSeek,
        )
        Spacer(Modifier.height(if (compact) 2.dp else 8.dp))
        TransportControls(info, actions, locked = locked, compact = compact)
        if (!locked && prefs[LauncherToggle.SHOW_CUSTOM_ACTIONS] && info.customActions.isNotEmpty()) {
            CustomActionsRow(info.customActions, actions.onCustomAction, compact = compact)
        }
    }
}

@Composable
private fun CustomActionsRow(
    customActions: List<MediaCustomAction>,
    onAction: (String) -> Unit,
    compact: Boolean = false,
) {
    val iconTint = Color.White.copy(alpha = 0.85f)
    val buttonSize = if (compact) 36.dp else 48.dp
    val iconSize = if (compact) 20.dp else 24.dp
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        customActions.take(MAX_CUSTOM_ACTIONS).forEach { custom ->
            PlayerTooltipBox(text = custom.name) {
                val icon = custom.icon
                if (icon != null) {
                    IconButton(
                        onClick = { onAction(custom.action) },
                        modifier = Modifier.size(buttonSize),
                    ) {
                        Icon(
                            bitmap = icon,
                            contentDescription = custom.name,
                            tint = iconTint,
                            modifier = Modifier.size(iconSize),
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
private fun TrackInfo(
    info: MediaPlaybackInfo,
    compact: Boolean,
    alignment: TrackAlignment,
    fontStyle: PlayerFontStyle,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val horizontalAlignment = if (alignment == TrackAlignment.START) Alignment.Start else Alignment.CenterHorizontally
    val textAlign = if (alignment == TrackAlignment.START) TextAlign.Start else TextAlign.Center
    val fontFamily = when (fontStyle) {
        PlayerFontStyle.DEFAULT -> FontFamily.Default
        PlayerFontStyle.SERIF -> FontFamily.Serif
        PlayerFontStyle.MONOSPACE -> FontFamily.Monospace
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = horizontalAlignment,
    ) {
        Text(
            text = info.title ?: stringResource(R.string.media_unknown_title),
            style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = textAlign,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
        )
        info.artist?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = fontFamily,
                color = MaterialTheme.colorScheme.primary,
                textAlign = textAlign,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        info.album?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = fontFamily,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = textAlign,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${info.appLabel} · ${stringResource(info.status.labelRes())}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = fontFamily,
            color = Color.White.copy(alpha = 0.5f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SeekBar(
    info: MediaPlaybackInfo,
    wavy: Boolean,
    locked: Boolean,
    onSeek: (Long) -> Unit,
) {
    val duration = info.durationMs
    if (duration == null) {
        Spacer(Modifier.height(48.dp))
        return
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(info.isPlaying, info.positionUpdateTime, lifecycleOwner) {
        now = SystemClock.elapsedRealtime()
        if (!info.isPlaying) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = SystemClock.elapsedRealtime()
                delay(1_000)
            }
        }
    }

    var dragFraction by remember(info.title, duration) { mutableStateOf<Float?>(null) }
    val fraction = dragFraction
        ?: (info.currentPositionMs(now).toFloat() / duration).coerceIn(0f, 1f)
    val seekEnabled = !locked && info.supports(PlaybackState.ACTION_SEEK_TO)

    Column(Modifier.fillMaxWidth()) {
        if (wavy) {
            WavySeekSlider(
                valueProvider = {
                    dragFraction ?: (info.currentPositionMs().toFloat() / duration).coerceIn(0f, 1f)
                },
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
    locked: Boolean,
    compact: Boolean = false,
) {
    val sideButtonSize = if (compact) 44.dp else 64.dp
    val sideIconSize = if (compact) 28.dp else 40.dp
    val mainButtonSize = if (compact) 56.dp else 80.dp
    val mainIconSize = if (compact) 32.dp else 44.dp

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val prevLabel = stringResource(R.string.media_previous)
        PlayerTooltipBox(text = prevLabel) {
            IconButton(
                onClick = actions.onPrevious,
                enabled = !locked && info.supports(PlaybackState.ACTION_SKIP_TO_PREVIOUS),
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
                enabled = !locked,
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
                enabled = !locked && info.supports(PlaybackState.ACTION_SKIP_TO_NEXT),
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

@Composable
private fun GestureHints(gestureTargets: Map<LauncherGesture, GestureTarget?>) {
    val assigned = LauncherGesture.entries.mapNotNull { g -> gestureTargets[g]?.let { g to it } }
    if (assigned.isEmpty()) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        assigned.forEach { (gesture, target) ->
            val label = when (target) {
                is GestureTarget.App -> target.app.label
                is GestureTarget.System -> stringResource(target.action.labelRes)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(gesture.iconRes),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.45f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SwipeFeedback(
    visible: Boolean,
    progress: SwipeProgress?,
    gestureTargets: Map<LauncherGesture, GestureTarget?>,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        val p = progress ?: return@AnimatedVisibility
        val target = gestureTargets[p.gesture]
        val ready = p.fraction >= 1f
        val label = when (target) {
            is GestureTarget.App -> target.app.label
            is GestureTarget.System -> stringResource(target.action.labelRes)
            null -> stringResource(R.string.gesture_unassigned_hint)
        }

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
                when (target) {
                    is GestureTarget.App -> {
                        Image(target.app.icon, contentDescription = null, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    is GestureTarget.System -> {
                        Icon(
                            painterResource(target.action.iconRes),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    null -> Unit
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun OledScreenSaver(
    playback: MediaPlaybackInfo?,
    elements: Set<OledElement>,
    onWake: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val formatter = remember(context) { DateFormat.getTimeFormat(context) }
    var timeText by remember { mutableStateOf(formatter.format(Date())) }
    var shiftStep by remember { mutableIntStateOf(0) }
    val battery = rememberBatteryState(enabled = OledElement.BATTERY in elements)

    LaunchedEffect(formatter, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                timeText = formatter.format(Date())
                shiftStep = ((System.currentTimeMillis() / 60_000L) % 4).toInt()
                delay(60_000 - System.currentTimeMillis() % 60_000)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(interactionSource = null, indication = null, onClick = onWake),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .offset {
                    when (shiftStep) {
                        0 -> IntOffset((-12).dp.roundToPx(), (-18).dp.roundToPx())
                        1 -> IntOffset(12.dp.roundToPx(), (-10).dp.roundToPx())
                        2 -> IntOffset(10.dp.roundToPx(), 18.dp.roundToPx())
                        else -> IntOffset((-10).dp.roundToPx(), 10.dp.roundToPx())
                    }
                }
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val artwork = playback?.artwork
            if (OledElement.ARTWORK in elements && artwork != null) {
                Image(
                    bitmap = artwork,
                    contentDescription = stringResource(R.string.media_artwork),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .alpha(0.75f),
                )
                Spacer(Modifier.height(16.dp))
            }
            if (OledElement.CLOCK in elements) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White.copy(alpha = 0.65f),
                )
            }
            if (OledElement.TRACK in elements && playback != null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = playback.title ?: stringResource(R.string.media_unknown_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.45f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                playback.artist?.let { artist ->
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.35f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (battery != null) {
                Spacer(Modifier.height(12.dp))
                BatteryIndicator(battery = battery, tint = Color.White.copy(alpha = 0.45f))
            }
        }
    }
}
