package com.musicflow.ui.screens.history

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

@Composable
fun HistoryScreen(libraryModel: LibraryScreenModel, playerModel: PlayerScreenModel) {
    val uiState by libraryModel.uiState.collectAsState()
    val playerState by playerModel.uiState.collectAsState()
    var showClearDialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(top = 48.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Play History", style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold))
            if (uiState.history.isNotEmpty()) {
                IconButton({ showClearDialog = true }) { Icon(Icons.Filled.DeleteSweep, "Clear history") }
            }
        }

        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 100.dp)) {
            if (uiState.history.isEmpty()) {
                item { EmptyState({ Icon(Icons.Outlined.History, null, Modifier.size(64.dp), MaterialTheme.colorScheme.onSurfaceVariant) },
                    "No history yet", "Songs you play will appear here") }
            }
            if (uiState.history.isNotEmpty()) {
                item { Text("${uiState.history.size} played songs", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
            }

            val now = kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
            val grouped = uiState.history.groupBy { entry ->
                val hours = (now - entry.playedAt) / (1000 * 60 * 60)
                when { hours < 1 -> "Just now"; hours < 24 -> "Today"; hours < 48 -> "Yesterday"; hours < 168 -> "This week"; else -> "Earlier" }
            }

            grouped.forEach { (label, entries) ->
                item { Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    color = MaterialTheme.colorScheme.primary) }
                items(entries) { entry ->
                    val track = MusicTrack(entry.videoId, entry.title, entry.artist, entry.thumbnailUrl, entry.duration)
                    SongListItem(track = track, onClick = { playerModel.playTrack(track) },
                        isPlaying = playerState.currentTrack?.videoId == entry.videoId)
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(onDismissRequest = { showClearDialog = false },
            title = { Text("Clear History") },
            text = { Text("Are you sure you want to clear all play history?") },
            confirmButton = { TextButton({ libraryModel.clearHistory(); showClearDialog = false }) { Text("Clear", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ showClearDialog = false }) { Text("Cancel") } })
    }
}
