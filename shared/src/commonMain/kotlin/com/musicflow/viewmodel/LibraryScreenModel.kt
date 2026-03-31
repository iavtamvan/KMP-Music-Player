package com.musicflow.viewmodel

import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import com.musicflow.data.local.Favorite
import com.musicflow.data.local.PlayHistory
import com.musicflow.data.local.Playlist
import com.musicflow.data.local.PlaylistSong
import com.musicflow.data.repository.MusicRepository
import com.musicflow.util.MusicTrack
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class LibraryUiState(
    val playlists: List<Playlist> = emptyList(),
    val favorites: List<Favorite> = emptyList(),
    val history: List<PlayHistory> = emptyList(),
    val playlistSongs: List<PlaylistSong> = emptyList(),
    val selectedPlaylist: Playlist? = null,
    val selectedTab: Int = 0,
    val isCreatingPlaylist: Boolean = false
)

class LibraryScreenModel(
    private val repository: MusicRepository
) : ScreenModel {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    init { refreshAll() }

    fun refreshAll() {
        screenModelScope.launch {
            try {
                val playlists = repository.getAllPlaylists().executeAsList()
                val favorites = repository.getAllFavorites().executeAsList()
                val history = repository.getRecentHistory(100).executeAsList()
                _uiState.update { it.copy(playlists = playlists, favorites = favorites, history = history) }
            } catch (_: Exception) {}
        }
    }

    fun selectTab(tab: Int) { _uiState.update { it.copy(selectedTab = tab) } }

    fun createPlaylist(name: String, description: String = "") {
        repository.createPlaylist(name, description)
        _uiState.update { it.copy(isCreatingPlaylist = false) }
        refreshAll()
    }

    fun deletePlaylist(id: Long) {
        repository.deletePlaylist(id)
        refreshAll()
    }

    fun showCreatePlaylist() { _uiState.update { it.copy(isCreatingPlaylist = true) } }
    fun hideCreatePlaylist() { _uiState.update { it.copy(isCreatingPlaylist = false) } }

    fun loadPlaylistSongs(playlistId: Long) {
        screenModelScope.launch {
            val playlist = _uiState.value.playlists.find { it.id == playlistId }
            val songs = repository.getPlaylistSongs(playlistId).executeAsList()
            _uiState.update { it.copy(selectedPlaylist = playlist, playlistSongs = songs) }
        }
    }

    fun addToPlaylist(playlistId: Long, track: MusicTrack) {
        repository.addSongToPlaylist(playlistId, track)
        refreshAll()
    }

    fun removeFromPlaylist(playlistId: Long, videoId: String) {
        repository.removeSongFromPlaylist(playlistId, videoId)
        loadPlaylistSongs(playlistId)
    }

    fun toggleFavorite(track: MusicTrack) {
        repository.toggleFavorite(track)
        refreshAll()
    }

    fun clearHistory() {
        repository.clearHistory()
        refreshAll()
    }

    fun deleteHistoryItem(id: Long) {
        repository.deleteHistoryItem(id)
        refreshAll()
    }
}
