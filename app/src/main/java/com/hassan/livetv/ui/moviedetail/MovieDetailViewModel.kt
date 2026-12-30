package com.hassan.livetv.ui.moviedetail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hassan.livetv.core.util.Result
import com.hassan.livetv.data.repository.MovieRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MovieDetailViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = MovieRepository()

    private val _uiState = MutableStateFlow(MovieDetailUiState())
    val uiState: StateFlow<MovieDetailUiState> = _uiState.asStateFlow()

    fun load(movieId: String) {
        if (_uiState.value.detail?.id == movieId) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.getMovieDetail(movieId)) {
                is Result.Success -> _uiState.update {
                    it.copy(isLoading = false, detail = result.data)
                }
                is Result.Error -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }
                is Result.Loading -> Unit
            }
        }
    }

    fun resolveTrailer(onResolved: (videoId: String) -> Unit) {
        val videoId = _uiState.value.detail?.trailerVideoId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isResolvingTrailer = true, streamResolveError = null) }
            when (val result = repository.resolveStreamUrl(videoId)) {
                is Result.Success -> {
                    _uiState.update { it.copy(isResolvingTrailer = false) }
                    onResolved(videoId)
                }
                is Result.Error -> _uiState.update {
                    it.copy(isResolvingTrailer = false, streamResolveError = result.message)
                }
                is Result.Loading -> Unit
            }
        }
    }

    fun resolvePlay(onResolved: (videoId: String) -> Unit) {
        val videoId = _uiState.value.detail?.playVideoId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isResolvingPlay = true, streamResolveError = null) }
            when (val result = repository.resolveStreamUrl(videoId)) {
                is Result.Success -> {
                    _uiState.update { it.copy(isResolvingPlay = false) }
                    onResolved(videoId)
                }
                is Result.Error -> _uiState.update {
                    it.copy(isResolvingPlay = false, streamResolveError = result.message)
                }
                is Result.Loading -> Unit
            }
        }
    }

    fun clearStreamError() {
        _uiState.update { it.copy(streamResolveError = null) }
    }
}
