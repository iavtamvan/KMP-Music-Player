package com.musicflow.ui.screens.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.musicflow.ui.components.*
import com.musicflow.viewmodel.PlayerScreenModel
import com.musicflow.viewmodel.SearchScreenModel

@Composable
fun SearchScreen(searchModel: SearchScreenModel, playerModel: PlayerScreenModel) {
    val uiState by searchModel.uiState.collectAsState()
    val playerState by playerModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    Column(Modifier.fillMaxSize().padding(top = 48.dp)) {
        OutlinedTextField(
            value = uiState.query, onValueChange = { searchModel.updateQuery(it) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            placeholder = { Text("Search songs, artists, albums...") },
            leadingIcon = { Icon(Icons.Filled.Search, "Search") },
            trailingIcon = {
                if (uiState.query.isNotEmpty()) IconButton({ searchModel.clearSearch() }) { Icon(Icons.Filled.Close, "Clear") }
            },
            singleLine = true, shape = MaterialTheme.shapes.extraLarge,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { searchModel.search(); focusManager.clearFocus() })
        )
        Spacer(Modifier.height(8.dp))

        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 100.dp)) {
            if (uiState.isLoading) {
                item { Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator() } }
            }

            // Suggestions
            if (uiState.suggestions.isNotEmpty() && uiState.results.isEmpty()) {
                item { Text("Suggestions", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
                items(uiState.suggestions) { suggestion ->
                    Row(Modifier.fillMaxWidth().clickable { searchModel.updateQuery(suggestion); searchModel.search(suggestion); focusManager.clearFocus() }
                        .padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.TrendingUp, null, Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(16.dp))
                        Text(suggestion, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Icon(Icons.Filled.NorthWest, "Apply", Modifier.size(16.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Search history
            if (!uiState.hasSearched && uiState.query.isEmpty() && uiState.searchHistory.isNotEmpty()) {
                item { Text("Recent Searches", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
                items(uiState.searchHistory.take(10)) { query ->
                    Row(Modifier.fillMaxWidth().clickable { searchModel.updateQuery(query); searchModel.search(query); focusManager.clearFocus() }
                        .padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.History, null, Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(16.dp))
                        Text(query, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        IconButton({ searchModel.removeFromHistory(query) }, Modifier.size(24.dp)) {
                            Icon(Icons.Filled.Close, "Remove", Modifier.size(16.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Results
            if (uiState.results.isNotEmpty()) {
                item { Text("${uiState.results.size} results", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
                items(uiState.results) { track ->
                    SongListItem(track = track, onClick = {
                        playerModel.playTrack(track, uiState.results, uiState.results.indexOf(track))
                    }, isPlaying = playerState.currentTrack?.videoId == track.videoId)
                }
            }

            // Empty
            if (uiState.hasSearched && uiState.results.isEmpty() && !uiState.isLoading) {
                item { EmptyState({ Icon(Icons.Outlined.SearchOff, null, Modifier.size(64.dp), MaterialTheme.colorScheme.onSurfaceVariant) },
                    "No results found", "Try searching with different keywords") }
            }

            if (!uiState.hasSearched && uiState.query.isEmpty() && uiState.searchHistory.isEmpty()) {
                item { EmptyState({ Icon(Icons.Outlined.MusicNote, null, Modifier.size(64.dp), MaterialTheme.colorScheme.primary) },
                    "Search for music", "Find your favorite songs, artists, and more") }
            }
        }
    }
}
