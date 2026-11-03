package com.soundgaze.launcher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.soundgaze.launcher.R
import com.soundgaze.launcher.apps.AppInfo
import com.soundgaze.launcher.gestures.LauncherGesture
import com.soundgaze.launcher.settings.LauncherPrefs
import com.soundgaze.launcher.settings.LauncherToggle
import com.soundgaze.launcher.settings.MiniPlayerPosition
import com.soundgaze.launcher.settings.ToggleSection

@Composable
fun SettingsScreen(
    gestureApps: Map<LauncherGesture, AppInfo?>,
    allowedPlayerApps: List<AppInfo>,
    prefs: LauncherPrefs,
    hasNotificationAccess: Boolean,
    onPickGesture: (LauncherGesture) -> Unit,
    onPickAllowedPlayers: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onToggle: (LauncherToggle, Boolean) -> Unit,
    onMiniPlayerPositionChange: (MiniPlayerPosition) -> Unit,
    onRequestAccess: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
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

            // Gestos
            SectionHeader(stringResource(R.string.gesture_settings_section_gestures))
            Text(
                stringResource(R.string.gesture_settings_section_gestures_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            LauncherGesture.entries.forEach { gesture ->
                val app = gestureApps[gesture]
                ListItem(
                    modifier = Modifier.clickable { onPickGesture(gesture) },
                    colors = itemColors,
                    leadingContent = { Icon(painterResource(gesture.iconRes), contentDescription = null) },
                    headlineContent = { Text(stringResource(gesture.labelRes)) },
                    supportingContent = {
                        Text(
                            app?.label ?: stringResource(R.string.gesture_unassigned),
                            color = if (app != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingContent = if (app != null) {
                        { Image(app.icon, contentDescription = null, modifier = Modifier.size(40.dp)) }
                    } else null,
                )
            }

            // Interruptores, agrupados por sección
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
                }
                if (section == ToggleSection.APP_DRAWER) {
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
                        // onCheckedChange = null: el clic lo gestiona toda la fila (mejor accesibilidad).
                        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
                    )
                }
            }

            // Permisos y guía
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
