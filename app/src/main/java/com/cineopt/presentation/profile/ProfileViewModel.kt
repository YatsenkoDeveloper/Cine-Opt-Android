package com.cineopt.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.local.TokenDataStore
import com.cineopt.data.remote.dto.RatingDto
import com.cineopt.data.repository.AuthRepository
import com.cineopt.data.repository.RatingRepository
import com.cineopt.data.repository.UserRepository
import com.cineopt.util.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val displayName    : String?         = null,
    val shareCode      : String?         = null,
    val ratings        : List<RatingDto> = emptyList(),
    val isLoading      : Boolean         = true,
    val signedOut      : Boolean         = false,
    val errorMessage   : String?         = null,

    // Phase 3A: для діалогу переоцінки. Зберігаємо саму обрану оцінку
    // як RatingDto щоб мати доступ до movieId і поточного rating.
    val ratingDialogFor: RatingDto?      = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository  : UserRepository,
    private val ratingRepository: RatingRepository,
    private val authRepository  : AuthRepository,
    private val tokenDataStore  : TokenDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val profileResult = userRepository.getMyProfile()
            val ratingsResult = ratingRepository.getMyRatings()

            val displayName = when (profileResult) {
                is ApiResult.Success -> profileResult.data.displayName
                else -> null
            }
            val shareCode = when (profileResult) {
                is ApiResult.Success -> profileResult.data.shareCode
                else -> tokenDataStore.getShareCode()
            }
            val ratings = when (ratingsResult) {
                is ApiResult.Success -> ratingsResult.data
                else -> emptyList()
            }

            _uiState.update {
                it.copy(
                    isLoading   = false,
                    displayName = displayName,
                    shareCode   = shareCode,
                    ratings     = ratings
                )
            }
        }
    }

    // ── Phase 3A: переоцінка ─────────────────────────────────────

    fun openRatingDialog(rating: RatingDto) {
        _uiState.update { it.copy(ratingDialogFor = rating) }
    }

    fun closeRatingDialog() {
        _uiState.update { it.copy(ratingDialogFor = null) }
    }

    fun updateRating(movieId: Int, newRating: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(ratingDialogFor = null) }

            when (val result = ratingRepository.rateMovie(movieId, newRating)) {
                is ApiResult.Success -> {
                    // Оновлюємо локально без перезавантаження
                    _uiState.update { state ->
                        state.copy(
                            ratings = state.ratings.map {
                                if (it.movieId == movieId) it.copy(rating = newRating) else it
                            }
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(errorMessage = result.message) }
                }
                else -> Unit
            }
        }
    }

    fun deleteRating(movieId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(ratingDialogFor = null) }

            when (val result = ratingRepository.deleteRating(movieId)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            ratings = state.ratings.filter { it.movieId != movieId }
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(errorMessage = result.message) }
                }
                else -> Unit
            }
        }
    }

    fun refresh() = loadProfile()

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _uiState.update { it.copy(signedOut = true) }
        }
    }
}
