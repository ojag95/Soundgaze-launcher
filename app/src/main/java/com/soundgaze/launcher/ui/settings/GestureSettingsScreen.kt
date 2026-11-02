package com.soundgaze.launcher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import com.soundgaze.launcher.R
import com.soundgaze.launcher.apps.AppInfo
import com.soundgaze.launcher.gestures.LauncherGesture

@Composable
fun GestureSettingsScreen(
    gestureApps: Map<LauncherGesture, AppInfo?>,
    hasNotificationAccess: Boolean,
    onPickGesture: (LauncherGesture) -> Unit,
    onRequestAccess: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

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
                Text(stringResource(R.string.gesture_settings_title), style = MaterialTheme.typography.titleLarge)
            }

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
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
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

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionHeader(stringResource(R.string.gesture_settings_section_access))
            ListItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onRequestAccess),
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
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
