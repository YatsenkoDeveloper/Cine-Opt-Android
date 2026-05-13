package com.cineopt.presentation.recommendations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.remote.dto.MovieStatusValues
import com.cineopt.data.remote.dto.RecommendationDto
import com.cineopt.data.repository.MovieStatusRepository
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

    // Phase 2: ід-и фільмів за якими зараз виконується action.
    // Використовуються для блокування кнопок і показу прогрес-індикатора
    // саме на тій картці.
    val actionInProgress: Set<Int>                = emptySet(),

    // Фільми за якими дія щойно успішно виконалась — для миттєвого
    // приховування з UI без повторного запиту до бекенду. На наступному
    // pull-to-refresh / повторному вході у вкладку вони все одно зникнуть
    // (бо бекенд їх не повертатиме в рекомендаціях).
    val hiddenIds       : Set<Int>                = emptySet()
)

@HiltViewModel
class RecommendationsViewModel @Inject constructor(
    private val recommendationRepository : RecommendationRepository,
    private val movieStatusRepository    : MovieStatusRepository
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
                    hiddenIds    = emptySet()   // refresh — забуваємо локальні приховування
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

    // ── Дії над окремим фільмом ─────────────────────────────────
    //
    // Усі чотири action-функції роблять одне й те саме за патерном:
    //   1. позначити фільм як "in progress" (для UI)
    //   2. зробити запит на бекенд
    //   3. на успіх — додати в hiddenIds (картка зникає)
    //   4. на помилку — показати повідомлення, прибрати з in-progress
    //
    // Картка може зникнути одразу — і це нормально. При наступному
    // refresh бекенд її все одно не поверне (бо вона вже не у списку
    // рекомендацій), а до того часу UI не показує застарілий стан.

    fun likeMovie(movieId: Int) = runStatusAction(movieId, MovieStatusValues.WATCHED_LIKED)

    fun dislikeMovie(movieId: Int) = runStatusAction(movieId, MovieStatusValues.WATCHED_DISLIKED)

    fun addToWatchlist(movieId: Int) = runStatusAction(movieId, MovieStatusValues.WATCHLIST)

    fun skipMovie(movieId: Int) = runStatusAction(movieId, MovieStatusValues.SKIPPED)

    private fun runStatusAction(movieId: Int, status: String) {
        // Захист від подвійних кліків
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

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
