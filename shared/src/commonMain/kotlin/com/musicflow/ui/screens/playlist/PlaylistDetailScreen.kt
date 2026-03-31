package com.musicflow.ui.screens.playlist

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.musicflow.ui.components.*
import com.musicflow.util.MusicTrack
import com.musicflow.viewmodel.LibraryScreenModel
import com.musicflow.viewmodel.PlayerScreenModel
import androidx.compose.material3.Divider

@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    libraryModel: LibraryScreenModel,
    playerModel: PlayerScreenModel,
    onBack: () -> Unit
) {
    val uiState by libraryModel.uiState.collectAsState()
    val playerState by playerModel.uiState.collectAsState()

    LaunchedEffect(playlistId) { libraryModel.loadPlaylistSongs(playlistId) }

    val playlist = uiState.selectedPlaylist
    val songs = uiState.playlistSongs

    Column(Modifier.fillMaxSize().padding(top = 48.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Back") }
            Text(playlist?.name ?: "Playlist", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
            if (songs.isNotEmpty()) {
                FilledTonalButton(onClick = {
                    val tracks = songs.map { MusicTrack(it.videoId, it.title, it.artist, it.thumbnailUrl, it.duration) }
                    playerModel.playTrack(tracks.first(), tracks, 0)
                }) { Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Play All") }
            }
        }
        Text("${songs.size} songs", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        Divider(Modifier.padding(vertical = 8.dp))

        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 100.dp)) {
            if (songs.isEmpty()) {
                item { EmptyState({ Icon(Icons.Outlined.MusicNote, null, Modifier.size(64.dp), MaterialTheme.colorScheme.onSurfaceVariant) },
                    "No songs yet", "Search for music and add to this playlist") }
            }
            items(songs) { song ->
                val track = MusicTrack(song.videoId, song.title, song.artist, song.thumbnailUrl, song.duration)
                val allTracks = songs.map { MusicTrack(it.videoId, it.title, it.artist, it.thumbnailUrl, it.duration) }
                SongListItem(track = track, onClick = { playerModel.playTrack(track, allTracks, songs.indexOf(song)) },
                    isPlaying = playerState.currentTrack?.videoId == song.videoId,
                    onMoreClick = { libraryModel.removeFromPlaylist(playlistId, song.videoId) })
            }
        }
    }
}
