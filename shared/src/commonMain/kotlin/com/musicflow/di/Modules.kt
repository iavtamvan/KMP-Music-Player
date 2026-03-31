package com.musicflow.di

import com.musicflow.data.api.PipedApiClient
import com.musicflow.data.local.MusicFlowDatabase
import com.musicflow.data.repository.MusicRepository
import com.musicflow.platform.DatabaseDriverFactory
import com.musicflow.viewmodel.HomeScreenModel
import com.musicflow.viewmodel.LibraryScreenModel
import com.musicflow.viewmodel.PlayerScreenModel
import com.musicflow.viewmodel.SearchScreenModel
import org.koin.core.module.Module
import org.koin.dsl.module

val sharedModule = module {
    single { PipedApiClient() }
    single { get<DatabaseDriverFactory>().createDriver() }
    single { MusicFlowDatabase(get()) }
    single { MusicRepository(get(), get()) }

    factory { HomeScreenModel(get()) }
    factory { SearchScreenModel(get()) }
    factory { LibraryScreenModel(get()) }
    factory { PlayerScreenModel(get(), get()) }
}

// Platform modules will add DatabaseDriverFactory and MusicPlayer
expect fun platformModule(): Module
