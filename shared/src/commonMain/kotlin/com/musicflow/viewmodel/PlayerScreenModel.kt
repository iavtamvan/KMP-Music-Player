package com.musicflow.viewmodel

import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import com.musicflow.data.repository.MusicRepository
import com.musicflow.platform.MusicPlayer
import com.musicflow.util.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class PlayerUiState(
    val currentTrack: MusicTrack? = null,
    val queue: List<MusicTrack> = emptyList(),
    val currentIndex: Int = -1,
    val playerState: PlayerState = PlayerState.IDLE,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0,
    val durationMs: Long = 0,
    val isFavorite: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isShuffled: Boolean = false,
    val errorMessage: String? = null
)

class PlayerScreenModel(
    private val repository: MusicRepository,
    private val player: MusicPlayer
) : ScreenModel {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    init {
        // Observe player state
        screenModelScope.launch {
            player.isPlaying.collect { playing ->
                _uiState.update {
                    it.copy(
                        isPlaying = playing,
                        playerState = if (playing) PlayerState.PLAYING else PlayerState.PAUSED
                    )
                }
            }
        }
        screenModelScope.launch {
            player.currentPositionMs.collect { pos ->
                _uiState.update { it.copy(currentPositionMs = pos) }
            }
        }
        screenModelScope.launch {
            player.durationMs.collect { dur ->
                _uiState.update { it.copy(durationMs = dur) }
            }
        }
        screenModelScope.launch {
            player.playerError.collect { err ->
                if (err != null) {
                    _uiState.update { it.copy(playerState = PlayerState.ERROR, errorMessage = err) }
                }
            }
        }
    }

    fun playTrack(track: MusicTrack, queue: List<MusicTrack> = listOf(track), startIndex: Int = 0) {
        screenModelScope.launch {
            _uiState.update {
                it.copy(
                    currentTrack = track, queue = queue, currentIndex = startIndex,
                    playerState = PlayerState.LOADING, errorMessage = null
                )
            }

            repository.getAudioStreamUrl(track.videoId).onSuccess { url ->
                player.play(url, track)
                _uiState.update { it.copy(isFavorite = repository.isFavorite(track.videoId)) }
                repository.addToHistory(track)
            }.onFailure { e ->
                _uiState.update { it.copy(playerState = PlayerState.ERROR, errorMessage = e.message) }
            }
        }
    }

    fun togglePlayPause() {
        if (_uiState.value.isPlaying) player.pause() else player.resume()
    }

    fun skipNext() {
        val state = _uiState.value
        val nextIndex = state.currentIndex + 1
        if (nextIndex < state.queue.size) {
            playTrack(state.queue[nextIndex], state.queue, nextIndex)
        }
    }

    fun skipPrevious() {
        val state = _uiState.value
        if (_uiState.value.currentPositionMs > 3000) {
            player.seekTo(0)
        } else {
            val prevIndex = state.currentIndex - 1
            if (prevIndex >= 0) {
                playTrack(state.queue[prevIndex], state.queue, prevIndex)
            }
        }
    }

    fun seekTo(positionMs: Long) = player.seekTo(positionMs)

    fun toggleRepeatMode() {
        val newMode = when (_uiState.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _uiState.update { it.copy(repeatMode = newMode) }
        player.setRepeatMode(newMode)
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(isShuffled = !it.isShuffled) }
    }

    fun toggleFavorite() {
        val track = _uiState.value.currentTrack ?: return
        repository.toggleFavorite(track)
        _uiState.update { it.copy(isFavorite = !it.isFavorite) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    override fun onDispose() {
        player.release()
    }
}
