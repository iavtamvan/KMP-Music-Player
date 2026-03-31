package com.musicflow.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicflow.ui.components.TrackImage
import com.musicflow.util.*
import com.musicflow.viewmodel.PlayerScreenModel

@Composable
fun PlayerScreen(playerModel: PlayerScreenModel, onBack: () -> Unit) {
    val uiState by playerModel.uiState.collectAsState()
    val track = uiState.currentTrack
    if (track == null) { Box(Modifier.fillMaxSize(), Alignment.Center) { Text("No track playing") }; return }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
        MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
        MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background
    )))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Top bar
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                IconButton(onBack) { Icon(Icons.Filled.KeyboardArrowDown, "Minimize", Modifier.size(32.dp)) }
                Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall, letterSpacing = 2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton({}) { Icon(Icons.Filled.QueueMusic, "Queue") }
            }
            Spacer(Modifier.height(24.dp))

            // Album art
            Card(Modifier.fillMaxWidth(0.85f).aspectRatio(1f).shadow(24.dp, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(16.dp)) {
                TrackImage(track.thumbnailUrl, Modifier.fillMaxSize(), ContentScale.Crop)
            }
            Spacer(Modifier.height(32.dp))

            // Track info
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text(track.artist, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton({ playerModel.toggleFavorite() }) {
                    Icon(if (uiState.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, "Favorite",
                        tint = if (uiState.isFavorite) Color(0xFFFF4081) else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.height(24.dp))

            // Seek bar
            SeekBar(uiState.currentPositionMs, uiState.durationMs) { playerModel.seekTo(it) }
            Spacer(Modifier.height(20.dp))

            // Controls
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                IconButton({ playerModel.toggleShuffle() }) {
                    Icon(Icons.Filled.Shuffle, "Shuffle", Modifier.size(24.dp),
                        if (uiState.isShuffled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton({ playerModel.skipPrevious() }, Modifier.size(52.dp)) {
                    Icon(Icons.Filled.SkipPrevious, "Previous", Modifier.size(36.dp))
                }
                FloatingActionButton({ playerModel.togglePlayPause() }, Modifier.size(72.dp), CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary) {
                    if (uiState.playerState == PlayerState.LOADING) {
                        CircularProgressIndicator(Modifier.size(32.dp), MaterialTheme.colorScheme.onPrimary, strokeWidth = 3.dp)
                    } else {
                        Icon(if (uiState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play/Pause",
                            Modifier.size(40.dp), MaterialTheme.colorScheme.onPrimary)
                    }
                }
                IconButton({ playerModel.skipNext() }, Modifier.size(52.dp)) {
                    Icon(Icons.Filled.SkipNext, "Next", Modifier.size(36.dp))
                }
                IconButton({ playerModel.toggleRepeatMode() }) {
                    Icon(when (uiState.repeatMode) { RepeatMode.ONE -> Icons.Filled.RepeatOne; else -> Icons.Filled.Repeat }, "Repeat",
                        Modifier.size(24.dp), if (uiState.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(24.dp))

            // Bottom actions
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                IconButton({}) { Icon(Icons.Outlined.Share, "Share", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                IconButton({}) { Icon(Icons.Outlined.PlaylistAdd, "Add to playlist", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                IconButton({}) { Icon(Icons.Outlined.Timer, "Sleep timer", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }

        if (uiState.errorMessage != null) {
            Snackbar(Modifier.align(Alignment.BottomCenter).padding(16.dp),
                action = { TextButton({ playerModel.clearError() }) { Text("Dismiss") } }) { Text(uiState.errorMessage ?: "") }
        }
    }
}

@Composable
private fun SeekBar(currentMs: Long, durationMs: Long, onSeek: (Long) -> Unit) {
    var isSeeking by remember { mutableStateOf(false) }
    var seekPos by remember { mutableFloatStateOf(0f) }
    val progress = if (durationMs > 0) { if (isSeeking) seekPos else (currentMs.toFloat() / durationMs).coerceIn(0f, 1f) } else 0f

    Column {
        Slider(progress, { isSeeking = true; seekPos = it }, Modifier.fillMaxWidth(),
            onValueChangeFinished = { isSeeking = false; onSeek((seekPos * durationMs).toLong()) },
            colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(formatDurationMs(if (isSeeking) (seekPos * durationMs).toLong() else currentMs),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(formatDurationMs(durationMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
