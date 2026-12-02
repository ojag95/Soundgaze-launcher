package com.ojag95.soundgazelauncher.media

import android.content.ComponentName
import android.service.notification.NotificationListenerService

class MediaNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        MediaSessionRepository.start(this)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        MediaSessionRepository.stop()
        requestRebind(ComponentName(this, MediaNotificationListener::class.java))
    }
}
