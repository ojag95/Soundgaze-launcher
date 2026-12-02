package com.ojag95.soundgazelauncher

import android.app.Application
import com.ojag95.soundgazelauncher.apps.AppsRepository
import com.ojag95.soundgazelauncher.gestures.GestureSettings
import com.ojag95.soundgazelauncher.settings.LauncherPreferences

class SoundgazeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        GestureSettings.init(this)
        LauncherPreferences.init(this)
        AppsRepository.init(this)
    }
}
