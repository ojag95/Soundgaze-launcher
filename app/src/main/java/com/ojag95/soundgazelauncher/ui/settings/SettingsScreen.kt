package com.ojag95.soundgazelauncher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ojag95.soundgazelauncher.R
import com.ojag95.soundgazelauncher.apps.AppInfo
import com.ojag95.soundgazelauncher.gestures.LauncherGesture
import com.ojag95.soundgazelauncher.settings.LauncherPrefs
import com.ojag95.soundgazelauncher.settings.LauncherToggle
import com.ojag95.soundgazelauncher.settings.MiniPlayerPosition
import com.ojag95.soundgazelauncher.settings.OledElement
import com.ojag95.soundgazelauncher.settings.PlayerFontStyle
import com.ojag95.soundgazelauncher.settings.PlayerStyle
import com.ojag95.soundgazelauncher.settings.ToggleSection
import com.ojag95.soundgazelauncher.settings.TrackAlignment
import com.ojag95.soundgazelauncher.ui.GestureTarget

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    gestureTargets: Map<LauncherGesture, GestureTarget?>,
    allowedPlayerApps: List<AppInfo>,
    hiddenApps: List<AppInfo>,
    prefs: LauncherPrefs,
    hasNotificationAccess: Boolean,
    onPickGesture: (LauncherGesture) -> Unit,
    onPickAllowedPlayers: () -> Unit,
    onPickHiddenApps: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onToggle: (LauncherToggle, Boolean) -> Unit,
    onMiniPlayerPositionChange: (MiniPlayerPosition) -> Unit,
    onPlayerStyleChange: (PlayerStyle) -> Unit,
    onColorGradientIntensityChange: (Float) -> Unit,
    onTrackAlignmentChange: (TrackAlignment) -> Unit,
    onPlayerFontStyleChange: (PlayerFontStyle) -> Unit,
    onToggleOledElement: (OledElement) -> Unit,
    onRequestAccess: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val uriHandler = LocalUriHandler.current
    val githubUrl = stringResource(R.string.about_github_url)
    val itemColors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background)

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.action_back))
                }
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge)
            }

            SectionHeader(stringResource(R.string.gesture_settings_section_gestures))
            Text(
                stringResource(R.string.gesture_settings_section_gestures_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            LauncherGesture.entries.forEach { gesture ->
                val target = gestureTargets[gesture]
                val label = when (target) {
                    is GestureTarget.App -> target.app.label
                    is GestureTarget.System -> stringResource(target.action.labelRes)
                    null -> null
                }
                ListItem(
                    modifier = Modifier.clickable { onPickGesture(gesture) },
                    colors = itemColors,
                    leadingContent = { Icon(painterResource(gesture.iconRes), contentDescription = null) },
                    headlineContent = { Text(stringResource(gesture.labelRes)) },
                    supportingContent = {
                        Text(
                            label ?: stringResource(R.string.gesture_unassigned),
                            color = if (target != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingContent = when (target) {
                        is GestureTarget.App -> {
                            { Image(target.app.icon, contentDescription = null, modifier = Modifier.size(40.dp)) }
                        }
                        is GestureTarget.System -> {
                            {
                                Icon(
                                    painterResource(target.action.iconRes),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                        null -> null
                    },
                )
            }

            ToggleSection.entries.forEach { section ->
                val toggles = LauncherToggle.entries.filter { it.section == section }
                if (toggles.isEmpty() && section != ToggleSection.APP_DRAWER) return@forEach
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                SectionHeader(stringResource(section.titleRes))
                if (section == ToggleSection.PLAYER) {
                    val summary = if (allowedPlayerApps.isEmpty()) {
                        stringResource(R.string.allowed_players_all)
                    } else {
                        allowedPlayerApps.joinToString(", ") { it.label }
                    }
                    ListItem(
                        modifier = Modifier.clickable(onClick = onPickAllowedPlayers),
                        colors = itemColors,
                        headlineContent = { Text(stringResource(R.string.allowed_players_title)) },
                        supportingContent = {
                            Text(
                                text = summary,
                                color = if (allowedPlayerApps.isNotEmpty()) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                    ListItem(
                        colors = itemColors,
                        headlineContent = { Text(stringResource(R.string.player_style_title)) },
                        supportingContent = {
                            Column {
                                Text(stringResource(R.string.player_style_summary))
                                FlowRow(
                                    modifier = Modifier.padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    PlayerStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = prefs.playerStyle == style,
                                            onClick = { onPlayerStyleChange(style) },
                                            label = { Text(stringResource(style.labelRes)) },
                                        )
                                    }
                                }
                            }
                        },
                    )
                    AnimatedVisibility(visible = prefs.playerStyle == PlayerStyle.COLOR_GRADIENT) {
                        ListItem(
                            colors = itemColors,
                            headlineContent = { Text(stringResource(R.string.color_gradient_intensity_title)) },
                            supportingContent = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Slider(
                                        value = prefs.colorGradientIntensity,
                                        onValueChange = onColorGradientIntensityChange,
                                        valueRange = 0.2f..1.0f,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${(prefs.colorGradientIntensity * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            },
                        )
                    }
                    ListItem(
                        colors = itemColors,
                        headlineContent = { Text(stringResource(R.string.track_alignment_title)) },
                        supportingContent = {
                            FlowRow(
                                modifier = Modifier.padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TrackAlignment.entries.forEach { alignment ->
                                    FilterChip(
                                        selected = prefs.trackAlignment == alignment,
                                        onClick = { onTrackAlignmentChange(alignment) },
                                        label = { Text(stringResource(alignment.labelRes)) },
                                    )
                                }
                            }
                        },
                    )
                    ListItem(
                        colors = itemColors,
                        headlineContent = { Text(stringResource(R.string.player_font_title)) },
                        supportingContent = {
                            FlowRow(
                                modifier = Modifier.padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                PlayerFontStyle.entries.forEach { font ->
                                    FilterChip(
                                        selected = prefs.playerFontStyle == font,
                                        onClick = { onPlayerFontStyleChange(font) },
                                        label = { Text(stringResource(font.labelRes)) },
                                    )
                                }
                            }
                        },
                    )
                }
                if (section == ToggleSection.APP_DRAWER) {
                    val hiddenSummary = if (hiddenApps.isEmpty()) {
                        stringResource(R.string.hidden_apps_none)
                    } else {
                        hiddenApps.joinToString(", ") { it.label }
                    }
                    ListItem(
                        modifier = Modifier.clickable(onClick = onPickHiddenApps),
                        colors = itemColors,
                        headlineContent = { Text(stringResource(R.string.hidden_apps_title)) },
                        supportingContent = {
                            Text(
                                text = hiddenSummary,
                                color = if (hiddenApps.isNotEmpty()) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                    ListItem(
                        colors = itemColors,
                        headlineContent = { Text(stringResource(R.string.mini_player_position_title)) },
                        supportingContent = {
                            Column {
                                Text(stringResource(R.string.mini_player_position_summary))
                                Row(
                                    modifier = Modifier.padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    MiniPlayerPosition.entries.forEach { pos ->
                                        FilterChip(
                                            selected = prefs.miniPlayerPosition == pos,
                                            onClick = { onMiniPlayerPositionChange(pos) },
                                            label = { Text(stringResource(pos.labelRes)) },
                                        )
                                    }
                                }
                            }
                        },
                    )
                }
                toggles.forEach { toggle ->
                    val checked = prefs[toggle]
                    ListItem(
                        modifier = Modifier.toggleable(
                            value = checked,
                            role = Role.Switch,
                            onValueChange = { onToggle(toggle, it) },
                        ),
                        colors = itemColors,
                        headlineContent = { Text(stringResource(toggle.titleRes)) },
                        supportingContent = { Text(stringResource(toggle.summaryRes)) },
                        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
                    )
                    if (toggle == LauncherToggle.OLED_SCREEN_SAVER) {
                        AnimatedVisibility(visible = checked) {
                            ListItem(
                                colors = itemColors,
                                headlineContent = { Text(stringResource(R.string.oled_elements_title)) },
                                supportingContent = {
                                    FlowRow(
                                        modifier = Modifier.padding(top = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        OledElement.entries.forEach { element ->
                                            FilterChip(
                                                selected = element in prefs.oledElements,
                                                onClick = { onToggleOledElement(element) },
                                                label = { Text(stringResource(element.labelRes)) },
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionHeader(stringResource(R.string.gesture_settings_section_access))
            ListItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onRequestAccess),
                colors = itemColors,
                headlineContent = { Text(stringResource(R.string.media_access_title)) },
                supportingContent = {
                    Text(
                        stringResource(
                            if (hasNotificationAccess) R.string.media_access_granted
                            else R.string.media_access_denied
                        ),
                        color = if (hasNotificationAccess) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                    )
                },
            )
            ListItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenOnboarding),
                colors = itemColors,
                headlineContent = { Text(stringResource(R.string.onboarding_reopen_title)) },
                supportingContent = { Text(stringResource(R.string.onboarding_reopen_summary)) },
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionHeader(stringResource(R.string.settings_section_about))
            ListItem(
                colors = itemColors,
                headlineContent = { Text(stringResource(R.string.about_app_title)) },
                supportingContent = { Text(stringResource(R.string.about_app_version)) },
            )
            ListItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        runCatching { uriHandler.openUri(githubUrl) }
                    },
                colors = itemColors,
                headlineContent = { Text(stringResource(R.string.about_developer)) },
                supportingContent = {
                    Text(
                        text = stringResource(R.string.about_github_handle),
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}
