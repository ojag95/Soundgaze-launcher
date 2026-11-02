package com.soundgaze.launcher.media

import android.content.ComponentName
import android.service.notification.NotificationListenerService

/**
 * Servicio receptor de notificaciones. Su único propósito es otorgar a la app el
 * permiso para leer las sesiones multimedia activas del sistema; cuando el sistema
 * lo conecta, arrancamos [MediaSessionRepository].
 */
class MediaNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        MediaSessionRepository.start(this)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        MediaSessionRepository.stop()
        // Pide al sistema que vuelva a vincular el servicio si se desconectó.
        requestRebind(ComponentName(this, MediaNotificationListener::class.java))
    }
}
