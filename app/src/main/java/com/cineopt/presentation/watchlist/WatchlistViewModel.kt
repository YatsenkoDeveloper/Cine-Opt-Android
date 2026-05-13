package com.cineopt.presentation.watchlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.remote.dto.MovieStatusValues
import com.cineopt.data.remote.dto.MovieStatusWithMovieDto
import com.cineopt.data.repository.MovieStatusRepository
import com.cineopt.util.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WatchlistUiState(
    val items           : List<MovieStatusWithMovieDto> = emptyList(),
    val isLoading       : Boolean                       = true,
    val errorMessage    : String?                       = null,

    // Як і в RecommendationsViewModel — ці множини потрібні для
    // правильної UI-поведінки при асинхронних діях над окремими картками.
    val actionInProgress: Set<Int>                      = emptySet(),
    val hiddenIds       : Set<Int>                      = emptySet()
)

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val movieStatusRepository: MovieStatusRepository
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

    /**
     * Прибрати фільм з watchlist. Просто видаляє статус — рейтинг
     * якщо був не зачіпається.
     */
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

    /**
     * "Подивився, сподобалось" — конвертує запис з watchlist у
     * watched_liked (upsert на бекенді). Рейтинг 5.0 додається
     * автоматично через бекенд-маршрут.
     */
    fun markAsWatchedLiked(movieId: Int) =
        changeStatus(movieId, MovieStatusValues.WATCHED_LIKED)

    /**
     * "Подивився, не сподобалось" — конвертує у watched_disliked.
     */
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
                    // Фільм залишає watchlist (статус змінився, а
                    // ендпоінт /watchlist повертає лише записи зі
                    // статусом watchlist) — приховуємо локально.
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

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
