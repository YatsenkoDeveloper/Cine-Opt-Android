package com.cineopt.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.remote.dto.RatingDto
import com.cineopt.data.repository.AuthRepository
import com.cineopt.data.repository.RatingRepository
import com.cineopt.data.repository.UserRepository
import com.cineopt.data.local.TokenDataStore
import com.cineopt.util.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val displayName  : String?         = null,
    val shareCode    : String?         = null,
    val ratings      : List<RatingDto> = emptyList(),
    val isLoading    : Boolean         = true,
    val signedOut    : Boolean         = false,
    val errorMessage : String?         = null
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

    private fun loadProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            // Завантажуємо профіль та оцінки паралельно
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

    fun deleteRating(movieId: Int) {
        viewModelScope.launch {
            when (val result = ratingRepository.deleteRating(movieId)) {
                is ApiResult.Success -> {
                    // Видаляємо з локального списку без перезавантаження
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

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _uiState.update { it.copy(signedOut = true) }
        }
    }
}
