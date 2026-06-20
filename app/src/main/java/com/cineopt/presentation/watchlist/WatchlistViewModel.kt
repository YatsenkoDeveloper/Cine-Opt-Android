package com.cineopt.presentation.watchlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.remote.dto.MovieStatusValues
import com.cineopt.data.remote.dto.MovieStatusWithMovieDto
import com.cineopt.data.remote.dto.RateMovieRequest
import com.cineopt.data.repository.MovieStatusRepository
import com.cineopt.data.repository.RatingRepository
import com.cineopt.util.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WatchlistUiState(
    val items           : List<MovieStatusWithMovieDto> = emptyList(),
    val isLoading       : Boolean                       = true,
    val errorMessage    : String?                       = null,
    val actionInProgress: Set<Int>                      = emptySet(),
    val hiddenIds       : Set<Int>                      = emptySet(),

    // Phase 3A: підтримка діалогу оцінювання
    val ratingDialogFor : MovieStatusWithMovieDto?      = null
)

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val movieStatusRepository: MovieStatusRepository,
    private val ratingRepository     : RatingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WatchlistUiState())
    val uiState: StateFlow<WatchlistUiState> = _uiState.asStateFlow()

    init {
        loadWatchlist()
    }

    fun loadWatchlist() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, hiddenIds = emptySet())
            }

            when (val result = movieStatusRepository.getWatchlist()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            items     = result.data.items,
                            isLoading = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading    = false,
                            errorMessage = result.message
                        )
                    }
                }
                else -> Unit
            }
        }
    }

    fun removeFromWatchlist(movieId: Int) {
        if (movieId in _uiState.value.actionInProgress) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(actionInProgress = it.actionInProgress + movieId)
            }

            when (val result = movieStatusRepository.deleteStatus(movieId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            actionInProgress = it.actionInProgress - movieId,
                            hiddenIds        = it.hiddenIds + movieId
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            actionInProgress = it.actionInProgress - movieId,
                            errorMessage     = "Не вдалося видалити: ${result.message}"
                        )
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(actionInProgress = it.actionInProgress - movieId)
                    }
                }
            }
        }
    }

    fun markAsWatchedLiked(movieId: Int) =
        changeStatus(movieId, MovieStatusValues.WATCHED_LIKED)

    fun markAsWatchedDisliked(movieId: Int) =
        changeStatus(movieId, MovieStatusValues.WATCHED_DISLIKED)

    private fun changeStatus(movieId: Int, newStatus: String) {
        if (movieId in _uiState.value.actionInProgress) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(actionInProgress = it.actionInProgress + movieId)
            }

            when (val result = movieStatusRepository.setStatus(movieId, newStatus)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            actionInProgress = it.actionInProgress - movieId,
                            hiddenIds        = it.hiddenIds + movieId
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            actionInProgress = it.actionInProgress - movieId,
                            errorMessage     = "Не вдалося оновити: ${result.message}"
                        )
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(actionInProgress = it.actionInProgress - movieId)
                    }
                }
            }
        }
    }

    // ── Phase 3A: гнучке оцінювання ─────────────────────────────

    fun openRatingDialog(item: MovieStatusWithMovieDto) {
        _uiState.update { it.copy(ratingDialogFor = item) }
    }

    fun closeRatingDialog() {
        _uiState.update { it.copy(ratingDialogFor = null) }
    }

    fun rateMovie(movieId: Int, rating: Double) {
        if (movieId in _uiState.value.actionInProgress) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    actionInProgress = it.actionInProgress + movieId,
                    ratingDialogFor  = null
                )
            }

            val ratingResult = ratingRepository.rateMovie(
                RateMovieRequest(movieId = movieId, rating = rating)
            )

            if (ratingResult is ApiResult.Error) {
                _uiState.update {
                    it.copy(
                        actionInProgress = it.actionInProgress - movieId,
                        errorMessage     = "Не вдалося зберегти: ${ratingResult.message}"
                    )
                }
                return@launch
            }

            // Конвертуємо watchlist у watched_liked/watched_disliked
            val status = if (rating >= 6.0)
                MovieStatusValues.WATCHED_LIKED
            else
                MovieStatusValues.WATCHED_DISLIKED

            movieStatusRepository.setStatus(movieId, status)

            _uiState.update {
                it.copy(
                    actionInProgress = it.actionInProgress - movieId,
                    hiddenIds        = it.hiddenIds + movieId
                )
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
