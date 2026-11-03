package com.soundgaze.launcher.apps

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

/** App lanzable instalada en el dispositivo. */
@Immutable
data class AppInfo(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val icon: ImageBitmap,
    /** Clave precalculada para LazyGrid; evita asignaciones de String al hacer scroll. */
    val id: String = "${component.packageName}/${component.className}#${user.hashCode()}",
) {
    val packageName: String get() = component.packageName
}
