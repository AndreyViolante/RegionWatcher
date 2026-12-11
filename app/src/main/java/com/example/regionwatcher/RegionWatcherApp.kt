package com.example.regionwatcher

import android.app.Application
import com.example.regionwatcher.util.NotificationChannels

class RegionWatcherApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createChannels(this)
    }
}
