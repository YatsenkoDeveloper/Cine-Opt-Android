package com.cineopt.presentation.recommendations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.remote.dto.MovieStatusValues
import com.cineopt.data.remote.dto.RateMovieRequest
import com.cineopt.data.remote.dto.RecommendationDto
import com.cineopt.data.repository.MovieStatusRepository
import com.cineopt.data.repository.RatingRepository
import com.cineopt.data.repository.RecommendationRepository
import com.cineopt.util.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecommendationsUiState(
    val recommendations : List<RecommendationDto> = emptyList(),
    val vectorReady     : Boolean                 = false,
    val ratingsCount    : Int                     = 0,
    val isLoading       : Boolean                 = true,
    val errorMessage    : String?                 = null,
    val actionInProgress: Set<Int>                = emptySet(),
    val hiddenIds       : Set<Int>                = emptySet(),

    // Phase 3A: який фільм зараз у діалозі оцінювання (null = діалог закритий)
    val ratingDialogFor : RecommendationDto?      = null
)

@HiltViewModel
class RecommendationsViewModel @Inject constructor(
    private val recommendationRepository : RecommendationRepository,
    private val movieStatusRepository    : MovieStatusRepository,
    private val ratingRepository         : RatingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecommendationsUiState())
    val uiState: StateFlow<RecommendationsUiState> = _uiState.asStateFlow()

    init {
        loadRecommendations()
    }

    fun loadRecommendations() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading    = true,
                    errorMessage = null,
                    hiddenIds    = emptySet()
                )
            }

            when (val result = recommendationRepository.getRecommendations()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            recommendations = result.data.recommendations,
                            vectorReady     = result.data.vectorReady,
                            ratingsCount    = result.data.ratingsCount,
                            isLoading       = false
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

    // ── Швидкі статус-дії (Phase 2) ─────────────────────────────

    fun likeMovie(movieId: Int) = runStatusAction(movieId, MovieStatusValues.WATCHED_LIKED)

    fun dislikeMovie(movieId: Int) = runStatusAction(movieId, MovieStatusValues.WATCHED_DISLIKED)

    fun addToWatchlist(movieId: Int) = runStatusAction(movieId, MovieStatusValues.WATCHLIST)

    fun skipMovie(movieId: Int) = runStatusAction(movieId, MovieStatusValues.SKIPPED)

    private fun runStatusAction(movieId: Int, status: String) {
        if (movieId in _uiState.value.actionInProgress) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(actionInProgress = it.actionInProgress + movieId)
            }

            when (val result = movieStatusRepository.setStatus(movieId, status)) {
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
                            errorMessage     = "Не вдалося зберегти: ${result.message}"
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

    fun openRatingDialog(rec: RecommendationDto) {
        _uiState.update { it.copy(ratingDialogFor = rec) }
    }

    fun closeRatingDialog() {
        _uiState.update { it.copy(ratingDialogFor = null) }
    }

    /**
     * Зберегти кастомну оцінку. Це окрема логіка від "лайк" і "дізлайк" бо:
     *   1. Тут довільна оцінка (4.5, 7.0, ...) а не фіксована 10.0 / 1.0
     *   2. Не виставляємо watched_liked/watched_disliked статус — просто
     *      рейтинг. Якщо хочемо щоб фільм зник з рекомендацій після
     *      оцінювання, треба окремо встановити статус.
     *
     * Поки що поведінка: ставимо оцінку + ставимо статус "watched_liked" якщо
     * 6.0+, або "watched_disliked" якщо 5.5-. Так фільм автоматично зникає
     * з рекомендацій. Якщо буде треба інша логіка — змінюємо тут.
     */
    fun rateMovie(movieId: Int, rating: Double) {
        if (movieId in _uiState.value.actionInProgress) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    actionInProgress = it.actionInProgress + movieId,
                    ratingDialogFor  = null
                )
            }

            // 1. Зберігаємо оцінку (це автоматично оновить смаковий вектор)
            val ratingResult = ratingRepository.rateMovie(
                RateMovieRequest(movieId = movieId, rating = rating)
            )

            if (ratingResult is ApiResult.Error) {
                _uiState.update {
                    it.copy(
                        actionInProgress = it.actionInProgress - movieId,
                        errorMessage     = "Не вдалося зберегти оцінку: ${ratingResult.message}"
                    )
                }
                return@launch
            }

            // 2. Ставимо статус щоб фільм зник з рекомендацій.
            //    Поріг 6.0 — те що IMDB вважає "вище середнього".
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
