package com.musicflow.platform

import com.musicflow.di.platformModule
import com.musicflow.di.sharedModule
import org.koin.core.context.startKoin

fun initKoin() {
    startKoin {
        modules(sharedModule, platformModule())
    }
}
