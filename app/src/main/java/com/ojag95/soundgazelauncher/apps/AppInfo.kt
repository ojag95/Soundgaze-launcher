package com.ojag95.soundgazelauncher.apps

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class AppInfo(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val icon: ImageBitmap,
    val canUninstall: Boolean = true,
    val id: String = "${component.packageName}/${component.className}#${user.hashCode()}",
) {
    val packageName: String get() = component.packageName
}
