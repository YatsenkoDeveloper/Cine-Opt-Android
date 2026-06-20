package com.cineopt.presentation.movie_detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.remote.dto.MovieDetailDto
import com.cineopt.data.remote.dto.MovieStatusValues
import com.cineopt.data.remote.dto.RateMovieRequest
import com.cineopt.data.repository.MovieRepository
import com.cineopt.data.repository.MovieStatusRepository
import com.cineopt.data.repository.RatingRepository
import com.cineopt.util.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MovieDetailUiState(
    val detail          : MovieDetailDto? = null,
    val isLoading       : Boolean         = true,
    val errorMessage    : String?         = null,
    val actionInProgress: Boolean         = false,
    val ratingDialogOpen: Boolean         = false,

    // Поточний статус (якщо є) — для UI бейджа "у вашому списку"
    val currentStatus   : String?         = null,
    // Поточна оцінка (якщо є) — для діалогу редагування
    val currentRating   : Double?         = null
)

@HiltViewModel
class MovieDetailViewModel @Inject constructor(
    savedStateHandle               : SavedStateHandle,
    private val movieRepository    : MovieRepository,
    private val statusRepository   : MovieStatusRepository,
    private val ratingRepository   : RatingRepository
) : ViewModel() {

    private val movieId: Int = checkNotNull(savedStateHandle["movieId"]) {
        "movieId argument is required"
    }

    private val _uiState = MutableStateFlow(MovieDetailUiState())
    val uiState: StateFlow<MovieDetailUiState> = _uiState.asStateFlow()

    init {
        loadDetail()
    }

    fun loadDetail() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            // Паралельно: деталь + статус + рейтинг
            val detailResult = movieRepository.getMovieDetail(movieId)

            when (detailResult) {
                is ApiResult.Success -> {
                    // Шукаємо поточний статус та рейтинг — на бекенді
                    // окремих ендпоінтів для "статус по конкретному фільму"
                    // та "рейтинг по конкретному фільму" немає, тому
                    // звертаємось до повних списків (по факту їх легко
                    // кешує бекенд та сам list невеликий, ~десятки записів).
                    val statusList = statusRepository.getAllStatuses()
                    val ratingsList = ratingRepository.getMyRatings()

                    val currentStatus = (statusList as? ApiResult.Success)?.data
                        ?.firstOrNull { it.movieId == movieId }?.status

                    val currentRating = (ratingsList as? ApiResult.Success)?.data
                        ?.firstOrNull { it.movieId == movieId }?.rating

                    _uiState.update {
                        it.copy(
                            detail        = detailResult.data,
                            isLoading     = false,
                            currentStatus = currentStatus,
                            currentRating = currentRating
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading    = false,
                            errorMessage = detailResult.message
                        )
                    }
                }
                else -> Unit
            }
        }
    }

    fun openRatingDialog()  { _uiState.update { it.copy(ratingDialogOpen = true) } }
    fun closeRatingDialog() { _uiState.update { it.copy(ratingDialogOpen = false) } }

    fun rateMovie(rating: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionInProgress = true, ratingDialogOpen = false) }

            val result = ratingRepository.rateMovie(
                RateMovieRequest(movieId = movieId, rating = rating)
            )

            if (result is ApiResult.Error) {
                _uiState.update {
                    it.copy(
                        actionInProgress = false,
                        errorMessage     = "Не вдалося зберегти: ${result.message}"
                    )
                }
                return@launch
            }

            // Авто-статус: 6.0+ → liked, <6.0 → disliked
            val newStatus = if (rating >= 6.0)
                MovieStatusValues.WATCHED_LIKED
            else
                MovieStatusValues.WATCHED_DISLIKED

            statusRepository.setStatus(movieId, newStatus)

            _uiState.update {
                it.copy(
                    actionInProgress = false,
                    currentRating    = rating,
                    currentStatus    = newStatus
                )
            }
        }
    }

    fun deleteRating() {
        viewModelScope.launch {
            _uiState.update { it.copy(actionInProgress = true, ratingDialogOpen = false) }

            val result = ratingRepository.deleteRating(movieId)
            if (result is ApiResult.Error) {
                _uiState.update {
                    it.copy(
                        actionInProgress = false,
                        errorMessage     = "Не вдалося видалити: ${result.message}"
                    )
                }
                return@launch
            }

            // Видаляємо також статус — щоб фільм знову з'явився у рекомендаціях.
            // Користувач може ще раз його зустріти і поставити нову оцінку.
            statusRepository.deleteStatus(movieId)

            _uiState.update {
                it.copy(
                    actionInProgress = false,
                    currentRating    = null,
                    currentStatus    = null
                )
            }
        }
    }

    fun toggleWatchlist() {
        viewModelScope.launch {
            _uiState.update { it.copy(actionInProgress = true) }

            val isInWatchlist = _uiState.value.currentStatus == MovieStatusValues.WATCHLIST

            val result = if (isInWatchlist) {
                // Прибираємо з watchlist
                statusRepository.deleteStatus(movieId)
            } else {
                // Додаємо в watchlist
                statusRepository.setStatus(movieId, MovieStatusValues.WATCHLIST)
            }

            when (result) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            actionInProgress = false,
                            currentStatus    = if (isInWatchlist) null else MovieStatusValues.WATCHLIST
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            actionInProgress = false,
                            errorMessage     = result.message
                        )
                    }
                }
                else -> _uiState.update { it.copy(actionInProgress = false) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
