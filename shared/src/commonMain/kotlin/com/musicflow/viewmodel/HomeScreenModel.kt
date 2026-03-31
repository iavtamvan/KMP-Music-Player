package com.musicflow.viewmodel

import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import com.musicflow.data.repository.MusicRepository
import com.musicflow.util.MusicTrack
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HomeUiState(
    val trending: List<MusicTrack> = emptyList(),
    val recentlyPlayed: List<MusicTrack> = emptyList(),
    val mostPlayed: List<MusicTrack> = emptyList(),
    val recommendations: List<MusicTrack> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val selectedCategory: String = "All"
)

class HomeScreenModel(
    private val repository: MusicRepository
) : ScreenModel {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val categories = listOf("All", "Pop", "Rock", "Hip-Hop", "EDM", "R&B", "Jazz", "Classical", "Lo-Fi", "K-Pop")

    init {
        loadHomeData()
        loadHistory()
    }

    fun loadHomeData() {
        screenModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.getTrending("ID").onSuccess { tracks ->
                _uiState.update { it.copy(trending = tracks, isLoading = false) }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.message, isLoading = false) }
            }
        }
    }

    private fun loadHistory() {
        screenModelScope.launch {
            try {
                val history = repository.getRecentHistory(10).executeAsList()
                val tracks = history.map {
                    MusicTrack(it.videoId, it.title, it.artist, it.thumbnailUrl, it.duration)
                }.distinctBy { it.videoId }
                _uiState.update { it.copy(recentlyPlayed = tracks) }

                if (history.isNotEmpty()) {
                    repository.getRelatedTracks(history.first().videoId).onSuccess { related ->
                        _uiState.update { it.copy(recommendations = related.take(15)) }
                    }
                }

                val mostPlayed = repository.getMostPlayed(10).executeAsList()
                _uiState.update {
                    it.copy(mostPlayed = mostPlayed.map { mp ->
                        MusicTrack(mp.videoId, mp.title, mp.artist, mp.thumbnailUrl, mp.duration)
                    })
                }
            } catch (_: Exception) {}
        }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
        if (category != "All") {
            screenModelScope.launch {
                _uiState.update { it.copy(isLoading = true) }
                repository.searchMusic("$category music 2024").onSuccess { tracks ->
                    _uiState.update { it.copy(trending = tracks, isLoading = false) }
                }.onFailure { _uiState.update { it.copy(isLoading = false) } }
            }
        } else loadHomeData()
    }

    fun refresh() {
        loadHomeData()
        loadHistory()
    }
}
