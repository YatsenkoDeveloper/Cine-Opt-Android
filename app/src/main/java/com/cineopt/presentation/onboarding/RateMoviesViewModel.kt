package com.cineopt.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.remote.dto.MovieDto
import com.cineopt.data.remote.dto.RateMovieRequest
import com.cineopt.data.repository.MovieRepository
import com.cineopt.data.repository.RatingRepository
import com.cineopt.data.repository.UserRepository
import com.cineopt.util.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RateMoviesUiState(
    val movies       : List<MovieDto>   = emptyList(),
    val ratings      : Map<Int, Double> = emptyMap(),
    val birthDate    : String?          = null,
    val isLoading    : Boolean          = true,
    val isSubmitting : Boolean          = false,
    val isCompleted  : Boolean          = false,
    val errorMessage : String?          = null
)

@HiltViewModel
class RateMoviesViewModel @Inject constructor(
    private val movieRepository : MovieRepository,
    private val ratingRepository: RatingRepository,
    private val userRepository  : UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RateMoviesUiState())
    val uiState: StateFlow<RateMoviesUiState> = _uiState.asStateFlow()

    init {
        loadMovies()
    }

    private fun loadMovies() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val result = movieRepository.getPopularMovies(50)) {
                is ApiResult.Success -> {
                    // Беремо 10 різних фільмів для онбордингу
                    // Перемішуємо щоб кожен раз були різні
                    val movies = result.data.shuffled().take(10)
                    _uiState.update { it.copy(movies = movies, isLoading = false) }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
                else -> Unit
            }
        }
    }

    fun rateMovie(movieId: Int, rating: Double) {
        _uiState.update { state ->
            state.copy(ratings = state.ratings + (movieId to rating))
        }
    }

    fun setBirthDate(date: String) {
        _uiState.update { it.copy(birthDate = date) }
    }

    fun submitRatings() {
        val ratings = _uiState.value.ratings
        if (ratings.size < 5) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }

            val requests = ratings.map { (movieId, rating) ->
                RateMovieRequest(movieId, rating)
            }

            _uiState.value.birthDate?.let { date ->
                userRepository.updateProfile(displayName = "", birthDate = date)
            }

            when (val result = ratingRepository.batchRateMovies(requests)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, isCompleted = true) }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, errorMessage = result.message)
                    }
                }
                else -> Unit
            }
        }
    }
}
