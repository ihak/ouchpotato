package com.hassan.livetv.ui.movies

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hassan.livetv.core.network.NetworkConfig
import com.hassan.livetv.core.util.Result
import com.hassan.livetv.data.repository.MovieRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val HEARTBEAT_INTERVAL_MS = 270_000L

class MoviesViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = MovieRepository()

    private val _uiState = MutableStateFlow(MoviesUiState())
    val uiState: StateFlow<MoviesUiState> = _uiState.asStateFlow()

    init {
        startHeartbeat()
        loadPage(1)
    }

    fun nextPage() {
        if (_uiState.value.hasNextPage) loadPage(_uiState.value.currentPage + 1)
    }

    fun prevPage() {
        if (_uiState.value.hasPrevPage) loadPage(_uiState.value.currentPage - 1)
    }

    fun goToPage(page: Int) {
        if (page >= 1) loadPage(page)
    }

    fun reload() = loadPage(_uiState.value.currentPage)

    private fun loadPage(page: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.loadMovies(page)) {
                is Result.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        movies = result.data.movies,
                        currentPage = page,
                        hasNextPage = result.data.hasNextPage,
                        hasPrevPage = result.data.hasPrevPage,
                    )
                }
                is Result.Error -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }
                is Result.Loading -> Unit
            }
        }
    }

    private fun startHeartbeat() {
        viewModelScope.launch {
            while (true) {
                repository.sendHeartbeat(NetworkConfig.MOVIE_LIST_URL)
                delay(HEARTBEAT_INTERVAL_MS)
            }
        }
    }
}
