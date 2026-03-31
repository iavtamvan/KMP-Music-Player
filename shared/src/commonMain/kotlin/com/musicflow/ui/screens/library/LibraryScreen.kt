package com.musicflow.ui.screens.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musicflow.ui.components.*
import com.musicflow.util.MusicTrack
import com.musicflow.viewmodel.LibraryScreenModel
import com.musicflow.viewmodel.PlayerScreenModel
import androidx.compose.foundation.clickable

@Composable
fun LibraryScreen(
    libraryModel: LibraryScreenModel,
    playerModel: PlayerScreenModel,
    onPlaylistClick: (Long) -> Unit = {}
) {
    val uiState by libraryModel.uiState.collectAsState()
    val playerState by playerModel.uiState.collectAsState()
    val tabs = listOf("Playlists", "Favorites")

    Column(Modifier.fillMaxSize().padding(top = 48.dp)) {
        Text("Your Library", style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))

        TabRow(uiState.selectedTab, Modifier.padding(horizontal = 16.dp),
            containerColor = MaterialTheme.colorScheme.background, divider = {}) {
            tabs.forEachIndexed { i, t -> Tab(uiState.selectedTab == i, { libraryModel.selectTab(i) }, text = { Text(t) }) }
        }

        when (uiState.selectedTab) {
            0 -> PlaylistsTab(uiState, onPlaylistClick, { libraryModel.showCreatePlaylist() }, { libraryModel.deletePlaylist(it) })
            1 -> FavoritesTab(uiState, playerState, playerModel, libraryModel)
        }

        if (uiState.isCreatingPlaylist) {
            CreatePlaylistDialog(
                onConfirm = { n, d -> libraryModel.createPlaylist(n, d) },
                onDismiss = { libraryModel.hideCreatePlaylist() }
            )
        }
    }
}

@Composable
private fun PlaylistsTab(
    uiState: com.musicflow.viewmodel.LibraryUiState,
    onPlaylistClick: (Long) -> Unit,
    onCreatePlaylist: () -> Unit,
    onDeletePlaylist: (Long) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 100.dp)) {
        item {
            Surface(Modifier.fillMaxWidth().padding(16.dp).clickable(onClick = onCreatePlaylist),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Add, "Create", Modifier.size(28.dp), MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("Create New Playlist", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Organize your favorite music", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                    }
                }
            }
        }
        if (uiState.playlists.isEmpty()) {
            item { EmptyState({ Icon(Icons.Outlined.QueueMusic, null, Modifier.size(64.dp), MaterialTheme.colorScheme.onSurfaceVariant) },
                "No playlists yet", "Create your first playlist") }
        }
        items(uiState.playlists) { playlist ->
            var showMenu by remember { mutableStateOf(false) }
            Row(Modifier.fillMaxWidth().clickable { onPlaylistClick(playlist.id) }
                .padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(Modifier.size(56.dp), RoundedCornerShape(12.dp), MaterialTheme.colorScheme.surfaceVariant) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.QueueMusic, null, Modifier.size(28.dp), MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(playlist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${playlist.songCount} songs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    IconButton({ showMenu = true }) { Icon(Icons.Filled.MoreVert, "More") }
                    DropdownMenu(showMenu, { showMenu = false }) {
                        DropdownMenuItem({ Text("Delete") }, { showMenu = false; onDeletePlaylist(playlist.id) },
                            leadingIcon = { Icon(Icons.Filled.Delete, null) })
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesTab(
    uiState: com.musicflow.viewmodel.LibraryUiState,
    playerState: com.musicflow.viewmodel.PlayerUiState,
    playerModel: PlayerScreenModel,
    libraryModel: LibraryScreenModel
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 100.dp)) {
        if (uiState.favorites.isEmpty()) {
            item { EmptyState({ Icon(Icons.Outlined.FavoriteBorder, null, Modifier.size(64.dp), MaterialTheme.colorScheme.onSurfaceVariant) },
                "No favorites yet", "Tap the heart icon while playing to save songs") }
        }
        if (uiState.favorites.isNotEmpty()) {
            item { Text("${uiState.favorites.size} songs", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
        }
        items(uiState.favorites) { fav ->
            val track = MusicTrack(fav.videoId, fav.title, fav.artist, fav.thumbnailUrl, fav.duration)
            val allTracks = uiState.favorites.map { MusicTrack(it.videoId, it.title, it.artist, it.thumbnailUrl, it.duration) }
            SongListItem(track = track, onClick = { playerModel.playTrack(track, allTracks, allTracks.indexOf(track)) },
                isPlaying = playerState.currentTrack?.videoId == fav.videoId,
                onMoreClick = { libraryModel.toggleFavorite(track) })
        }
    }
}
