package com.musicflow.di

import com.musicflow.platform.DatabaseDriverFactory
import com.musicflow.platform.MusicPlayer
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single { DatabaseDriverFactory(get()) }
    single { MusicPlayer(get()) }
}
