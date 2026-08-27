package org.lumio.player

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class LumioApplication : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
