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
            repository.sendHeartbeat("${com.hassan.livetv.core.network.NetworkConfig.MOVIE_BASE_URL}/$movieId")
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

    // Navigate immediately — the player fetches and resolves the stream URL itself.
    // Pre-validating here would make the same embed request twice.
    fun playTrailer(onPlay: (videoId: String) -> Unit) {
        _uiState.value.detail?.trailerVideoId?.let { onPlay(it) }
    }

    fun playMovie(onPlay: (videoId: String) -> Unit) {
        _uiState.value.detail?.playVideoId?.let { onPlay(it) }
    }
}
