package com.musicflow.android

import android.app.Application
import com.musicflow.di.platformModule
import com.musicflow.di.sharedModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class MusicFlowApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@MusicFlowApplication)
            modules(sharedModule, platformModule())
        }
    }
}
