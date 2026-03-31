package com.musicflow.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.musicflow.ui.components.*
import com.musicflow.viewmodel.HomeScreenModel
import com.musicflow.viewmodel.PlayerScreenModel
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.clickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    homeModel: HomeScreenModel,
    playerModel: PlayerScreenModel,
    onNavigateToSearch: () -> Unit = {}
) {
    val uiState by homeModel.uiState.collectAsState()
    val playerState by playerModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        // Header
        item {
            Box(
                modifier = Modifier.fillMaxWidth().background(
                    Brush.verticalGradient(listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        MaterialTheme.colorScheme.background
                    ))
                ).padding(top = 48.dp, bottom = 8.dp)
            ) {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text("MusicFlow", style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold))
                    Spacer(Modifier.height(4.dp))
                    Text("Discover & stream music freely", style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Category chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(homeModel.categories) { category ->
                    FilterChip(
                        selected = uiState.selectedCategory == category,
                        onClick = { homeModel.selectCategory(category) },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        // Quick search bar
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                    .clickable(onClick = onNavigateToSearch),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Search, "Search", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(12.dp))
                    Text("Search songs, artists...", style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Loading
        if (uiState.isLoading) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator() }
            }
        }

        // Recently played
        if (uiState.recentlyPlayed.isNotEmpty()) {
            item { SectionHeader("Recently Played") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.recentlyPlayed.take(10)) { track ->
                        SongCard(track = track, onClick = { playerModel.playTrack(track) })
                    }
                }
            }
        }

        // Trending
        if (uiState.trending.isNotEmpty()) {
            item { SectionHeader("Trending Now") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.trending.take(10)) { track ->
                        SongCard(track = track, onClick = {
                            playerModel.playTrack(track, uiState.trending, uiState.trending.indexOf(track))
                        }, width = 170)
                    }
                }
            }
            item { SectionHeader("All Trending") }
            items(uiState.trending) { track ->
                SongListItem(track = track, onClick = {
                    playerModel.playTrack(track, uiState.trending, uiState.trending.indexOf(track))
                }, isPlaying = playerState.currentTrack?.videoId == track.videoId)
            }
        }

        // Recommendations
        if (uiState.recommendations.isNotEmpty()) {
            item { SectionHeader("Recommended For You") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.recommendations) { track ->
                        SongCard(track = track, onClick = {
                            playerModel.playTrack(track, uiState.recommendations, uiState.recommendations.indexOf(track))
                        }, width = 155)
                    }
                }
            }
        }

        // Most played
        if (uiState.mostPlayed.isNotEmpty()) {
            item { SectionHeader("Your Top Tracks") }
            items(uiState.mostPlayed) { track ->
                SongListItem(track = track, onClick = { playerModel.playTrack(track) },
                    isPlaying = playerState.currentTrack?.videoId == track.videoId)
            }
        }

        // Error
        if (uiState.errorMessage != null && uiState.trending.isEmpty()) {
            item {
                EmptyState(
                    icon = { Icon(Icons.Filled.CloudOff, null, Modifier.size(64.dp), MaterialTheme.colorScheme.onSurfaceVariant) },
                    title = "Connection Error", subtitle = "Pull to refresh and try again",
                    action = { Button(onClick = { homeModel.refresh() }) { Text("Retry") } }
                )
            }
        }
    }
}
