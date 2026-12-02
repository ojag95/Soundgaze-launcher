package com.ojag95.soundgazelauncher.ui.apps

import android.media.session.PlaybackState
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ojag95.soundgazelauncher.R
import com.ojag95.soundgazelauncher.apps.AppInfo
import com.ojag95.soundgazelauncher.gestures.SystemGestureAction
import com.ojag95.soundgazelauncher.media.MediaPlaybackInfo
import com.ojag95.soundgazelauncher.settings.MiniPlayerPosition

@Immutable
data class MiniPlayerConfig(
    val position: MiniPlayerPosition,
    val fullWidth: Boolean,
    val playback: MediaPlaybackInfo?,
    val onPlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onClick: () -> Unit,
)

@Immutable
data class AppContextActions(
    val onAppInfo: (AppInfo) -> Unit,
    val onUninstall: (AppInfo) -> Unit,
    val onHide: (AppInfo) -> Unit,
    val onTogglePin: (AppInfo) -> Unit,
)

@Composable
fun AppGridScreen(
    title: String,
    apps: List<AppInfo>,
    onBack: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier,
    selected: AppInfo? = null,
    selectedPackages: Set<String>? = null,
    pinnedPackages: Set<String> = emptySet(),
    clearSelectionLabel: String = stringResource(R.string.gesture_picker_none),
    onClearSelection: (() -> Unit)? = null,
    miniPlayer: MiniPlayerConfig? = null,
    contextActions: AppContextActions? = null,
    systemActions: List<SystemGestureAction> = emptyList(),
    selectedSystemAction: SystemGestureAction? = null,
    onSystemActionClick: ((SystemGestureAction) -> Unit)? = null,
) {
    BackHandler(onBack = onBack)
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
    }
    val pinnedApps = remember(filtered, pinnedPackages) {
        if (pinnedPackages.isEmpty()) emptyList()
        else filtered.filter { it.packageName in pinnedPackages }
    }
    val regularApps = remember(filtered, pinnedPackages) {
        if (pinnedPackages.isEmpty()) filtered
        else filtered.filterNot { it.packageName in pinnedPackages }
    }
    val focusManager = LocalFocusManager.current

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.action_back))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (miniPlayer?.position == MiniPlayerPosition.TOP && miniPlayer.playback != null) {
                MiniPlayerBar(
                    info = miniPlayer.playback,
                    fullWidth = miniPlayer.fullWidth,
                    onPlayPause = miniPlayer.onPlayPause,
                    onNext = miniPlayer.onNext,
                    onPrevious = miniPlayer.onPrevious,
                    onClick = miniPlayer.onClick,
                    modifier = if (miniPlayer.fullWidth) {
                        Modifier.padding(vertical = 6.dp)
                    } else {
                        Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    },
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text(stringResource(R.string.apps_search)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(painterResource(R.drawable.ic_close), stringResource(R.string.apps_clear_search))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = {
                    focusManager.clearFocus()
                    filtered.firstOrNull()?.let(onAppClick)
                }),
            )

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 84.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onClearSelection != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        OutlinedButton(
                            onClick = onClearSelection,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                        ) { Text(clearSelectionLabel) }
                    }
                }
                if (systemActions.isNotEmpty() && onSystemActionClick != null && query.isBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.gesture_actions_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        )
                    }
                    items(
                        items = systemActions,
                        key = { "sys_${it.name}" },
                        contentType = { "system_action_tile" },
                    ) { action ->
                        SystemActionTile(
                            action = action,
                            isSelected = action == selectedSystemAction,
                            onClick = { onSystemActionClick(action) },
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.apps_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                        )
                    }
                }
                if (pinnedApps.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.apps_pinned_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        )
                    }
                    items(
                        items = pinnedApps,
                        key = { "pinned_${it.id}" },
                        contentType = { "app_tile" },
                    ) { app ->
                        val isSelected = if (selectedPackages != null) {
                            app.packageName in selectedPackages
                        } else {
                            app == selected
                        }
                        AppTile(
                            app = app,
                            isSelected = isSelected,
                            isPinned = true,
                            onClick = { onAppClick(app) },
                            contextActions = contextActions,
                        )
                    }
                    if (regularApps.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = stringResource(R.string.apps_all_section),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            stringResource(R.string.apps_empty),
                            modifier = Modifier.padding(24.dp),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(
                    items = regularApps,
                    key = { it.id },
                    contentType = { "app_tile" },
                ) { app ->
                    val isSelected = if (selectedPackages != null) {
                        app.packageName in selectedPackages
                    } else {
                        app == selected
                    }
                    AppTile(
                        app = app,
                        isSelected = isSelected,
                        isPinned = false,
                        onClick = { onAppClick(app) },
                        contextActions = contextActions,
                    )
                }
            }

            if (miniPlayer?.position == MiniPlayerPosition.BOTTOM && miniPlayer.playback != null) {
                MiniPlayerBar(
                    info = miniPlayer.playback,
                    fullWidth = miniPlayer.fullWidth,
                    onPlayPause = miniPlayer.onPlayPause,
                    onNext = miniPlayer.onNext,
                    onPrevious = miniPlayer.onPrevious,
                    onClick = miniPlayer.onClick,
                    modifier = if (miniPlayer.fullWidth) {
                        Modifier
                    } else {
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    },
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    info: MediaPlaybackInfo,
    fullWidth: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = if (fullWidth) RectangleShape else RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (fullWidth) 16.dp else 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val artworkShape = RoundedCornerShape(12.dp)
            val artwork = info.artwork
            if (artwork != null) {
                Image(
                    bitmap = artwork,
                    contentDescription = stringResource(R.string.media_artwork),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(artworkShape),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(artworkShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_music_note),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = info.title ?: stringResource(R.string.media_unknown_title),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = info.artist ?: info.appLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(4.dp))

            IconButton(
                onClick = onPrevious,
                enabled = info.supports(PlaybackState.ACTION_SKIP_TO_PREVIOUS),
            ) {
                Icon(
                    painterResource(R.drawable.ic_skip_previous),
                    contentDescription = stringResource(R.string.media_previous),
                )
            }

            FilledIconButton(
                onClick = onPlayPause,
                shape = CircleShape,
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Icon(
                    painterResource(if (info.isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                    contentDescription = stringResource(
                        if (info.isPlaying) R.string.media_pause else R.string.media_play
                    ),
                    modifier = Modifier.size(22.dp),
                )
            }

            IconButton(
                onClick = onNext,
                enabled = info.supports(PlaybackState.ACTION_SKIP_TO_NEXT),
            ) {
                Icon(
                    painterResource(R.drawable.ic_skip_next),
                    contentDescription = stringResource(R.string.media_next),
                )
            }
        }
    }
}

@Composable
private fun SystemActionTile(
    action: SystemGestureAction,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(action.iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(action.labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(
    app: AppInfo,
    isSelected: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit,
    contextActions: AppContextActions?,
) {
    val shape = RoundedCornerShape(16.dp)
    val haptics = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .then(
                    if (isSelected) Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                    else Modifier
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = if (contextActions != null) {
                        {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuExpanded = true
                        }
                    } else null,
                )
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(app.icon, contentDescription = null, modifier = Modifier.size(52.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (contextActions != null) {
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (isPinned) R.string.app_action_unpin
                                else R.string.app_action_pin
                            )
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        contextActions.onTogglePin(app)
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.app_action_info)) },
                    onClick = {
                        menuExpanded = false
                        contextActions.onAppInfo(app)
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.app_action_hide)) },
                    onClick = {
                        menuExpanded = false
                        contextActions.onHide(app)
                    },
                )
                if (app.canUninstall) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.app_action_uninstall)) },
                        onClick = {
                            menuExpanded = false
                            contextActions.onUninstall(app)
                        },
                    )
                }
            }
        }
    }
}
