package com.musicflow.viewmodel

import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import com.musicflow.data.repository.MusicRepository
import com.musicflow.util.MusicTrack
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val results: List<MusicTrack> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val hasSearched: Boolean = false,
    val errorMessage: String? = null,
    val searchHistory: List<String> = emptyList()
)

class SearchScreenModel(
    private val repository: MusicRepository
) : ScreenModel {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var suggestionsJob: Job? = null
    private var searchJob: Job? = null
    private val historyList = mutableListOf<String>()

    fun updateQuery(query: String) {
        _uiState.update { it.copy(query = query) }
        if (query.length >= 2) {
            suggestionsJob?.cancel()
            suggestionsJob = screenModelScope.launch {
                delay(300)
                repository.getSuggestions(query).onSuccess { s ->
                    _uiState.update { it.copy(suggestions = s.take(8)) }
                }
            }
        } else {
            _uiState.update { it.copy(suggestions = emptyList()) }
        }
    }

    fun search(query: String = _uiState.value.query) {
        if (query.isBlank()) return
        historyList.remove(query)
        historyList.add(0, query)
        if (historyList.size > 20) historyList.removeLast()

        searchJob?.cancel()
        searchJob = screenModelScope.launch {
            _uiState.update {
                it.copy(query = query, isLoading = true, hasSearched = true,
                    suggestions = emptyList(), errorMessage = null,
                    searchHistory = historyList.toList())
            }
            repository.searchMusic(query).onSuccess { tracks ->
                _uiState.update { it.copy(results = tracks, isLoading = false) }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }

    fun clearSearch() {
        _uiState.update { SearchUiState(searchHistory = historyList.toList()) }
    }

    fun removeFromHistory(query: String) {
        historyList.remove(query)
        _uiState.update { it.copy(searchHistory = historyList.toList()) }
    }
}
