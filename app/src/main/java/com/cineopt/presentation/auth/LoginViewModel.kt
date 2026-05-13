package com.cineopt.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.local.TokenDataStore
import com.cineopt.data.repository.AuthRepository
import com.cineopt.data.repository.UserRepository
import com.cineopt.util.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LoginDestination { Home, Onboarding }

data class LoginUiState(
    val isLoading    : Boolean           = false,
    val errorMessage : String?           = null,
    val navigateTo   : LoginDestination? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository  : AuthRepository,
    private val userRepository  : UserRepository,
    private val tokenDataStore  : TokenDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        // Перевіряємо чи вже залогінений
        if (authRepository.isAuthenticated) {
            viewModelScope.launch { checkUserProfile() }
        }
    }

    fun signInWithGoogle(googleIdToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            authRepository.signInWithGoogle(googleIdToken)
                .onSuccess {
                    val token = authRepository.getValidToken()
                    android.util.Log.d("", "Bearer $token")
                    checkUserProfile()
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = e.message)
                    }
                }
        }
    }

    private suspend fun checkUserProfile() {
        // Отримуємо профіль з бекенду
        // Бекенд автоматично створить юзера якщо його ще немає (findOrCreate)
        when (val result = userRepository.getMyProfile()) {
            is ApiResult.Success -> {
                val user = result.data
                tokenDataStore.saveUserId(user.id)
                tokenDataStore.saveShareCode(user.shareCode)

                // Якщо у користувача менше 5 оцінок — відправляємо на онбординг
                val destination = if (user.ratingsCount < 5) {
                    LoginDestination.Onboarding
                } else {
                    LoginDestination.Home
                }
                _uiState.update { it.copy(isLoading = false, navigateTo = destination) }
            }
            is ApiResult.Error -> {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.message)
                }
            }
            else -> Unit
        }
    }

    fun setError(message: String) {
        _uiState.update { it.copy(isLoading = false, errorMessage = message) }
    }
}
