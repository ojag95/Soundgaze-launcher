package com.soundgaze.launcher

import android.app.Application
import com.soundgaze.launcher.apps.AppsRepository
import com.soundgaze.launcher.gestures.GestureSettings
import com.soundgaze.launcher.settings.LauncherPreferences

class SoundgazeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        GestureSettings.init(this)
        LauncherPreferences.init(this)
        AppsRepository.init(this)
    }
}
