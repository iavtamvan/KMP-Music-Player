package com.musicflow.ui

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.musicflow.ui.components.MiniPlayerBar
import com.musicflow.ui.screens.history.HistoryScreen
import com.musicflow.ui.screens.home.HomeScreen
import com.musicflow.ui.screens.library.LibraryScreen
import com.musicflow.ui.screens.player.PlayerScreen
import com.musicflow.ui.screens.playlist.PlaylistDetailScreen
import com.musicflow.ui.screens.search.SearchScreen
import com.musicflow.ui.theme.MusicFlowTheme
import com.musicflow.viewmodel.HomeScreenModel
import com.musicflow.viewmodel.LibraryScreenModel
import com.musicflow.viewmodel.PlayerScreenModel
import com.musicflow.viewmodel.SearchScreenModel
import org.koin.compose.koinInject

enum class NavTab(val label: String, val selectedIcon: ImageVector, val unselectedIcon: ImageVector) {
    Home("Home", Icons.Filled.Home, Icons.Outlined.Home),
    Search("Search", Icons.Filled.Search, Icons.Outlined.Search),
    Library("Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
    History("History", Icons.Filled.History, Icons.Outlined.History)
}

sealed class AppScreen {
    data object Main : AppScreen()
    data object FullPlayer : AppScreen()
    data class PlaylistDetail(val playlistId: Long) : AppScreen()
}

@Composable
fun MusicFlowApp() {
    MusicFlowTheme {
        val playerModel: PlayerScreenModel = koinInject()
        val homeModel: HomeScreenModel = koinInject()
        val searchModel: SearchScreenModel = koinInject()
        val libraryModel: LibraryScreenModel = koinInject()

        val playerState by playerModel.uiState.collectAsState()
        var currentTab by remember { mutableStateOf(NavTab.Home) }
        var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Main) }

        Box(Modifier.fillMaxSize()) {
            when (currentScreen) {
                is AppScreen.FullPlayer -> {
                    PlayerScreen(playerModel) { currentScreen = AppScreen.Main }
                }
                is AppScreen.PlaylistDetail -> {
                    val pid = (currentScreen as AppScreen.PlaylistDetail).playlistId
                    PlaylistDetailScreen(pid, libraryModel, playerModel) { currentScreen = AppScreen.Main }
                }
                is AppScreen.Main -> {
                    Scaffold(
                        bottomBar = {
                            NavigationBar(tonalElevation = 3.dp) {
                                NavTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        icon = { Icon(if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon, tab.label) },
                                        label = { Text(tab.label) },
                                        selected = currentTab == tab,
                                        onClick = { currentTab = tab }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(Modifier.padding(innerPadding)) {
                            when (currentTab) {
                                NavTab.Home -> HomeScreen(homeModel, playerModel, onNavigateToSearch = { currentTab = NavTab.Search })
                                NavTab.Search -> SearchScreen(searchModel, playerModel)
                                NavTab.Library -> LibraryScreen(libraryModel, playerModel, onPlaylistClick = { currentScreen = AppScreen.PlaylistDetail(it) })
                                NavTab.History -> HistoryScreen(libraryModel, playerModel)
                            }
                        }
                    }

                    // Mini player
                    AnimatedVisibility(
                        visible = playerState.currentTrack != null,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it }),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp)
                    ) {
                        MiniPlayerBar(playerState,
                            onTap = { currentScreen = AppScreen.FullPlayer },
                            onPlayPause = { playerModel.togglePlayPause() },
                            onSkipNext = { playerModel.skipNext() })
                    }
                }
            }
        }
    }
}
