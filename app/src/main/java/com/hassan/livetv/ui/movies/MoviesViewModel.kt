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

private const val HEARTBEAT_INTERVAL_MS = 270_000L  // 270 s — safely under the 300 s server window

class MoviesViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = MovieRepository()

    private val _uiState = MutableStateFlow(MoviesUiState())
    val uiState: StateFlow<MoviesUiState> = _uiState.asStateFlow()

    init {
        startHeartbeat()
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.loadMovies()) {
                is Result.Success -> _uiState.update {
                    it.copy(isLoading = false, movies = result.data)
                }
                is Result.Error -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }
                is Result.Loading -> Unit
            }
        }
    }

    // Mimics the browser JS: POST /heartBeat immediately then every 270 s.
    private fun startHeartbeat() {
        viewModelScope.launch {
            while (true) {
                repository.sendHeartbeat(NetworkConfig.MOVIE_LIST_URL)
                delay(HEARTBEAT_INTERVAL_MS)
            }
        }
    }
}
