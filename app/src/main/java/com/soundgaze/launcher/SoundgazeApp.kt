package com.soundgaze.launcher

import android.app.Application
import com.soundgaze.launcher.apps.AppsRepository
import com.soundgaze.launcher.gestures.GestureSettings

class SoundgazeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        GestureSettings.init(this)
        AppsRepository.init(this)
    }
}
