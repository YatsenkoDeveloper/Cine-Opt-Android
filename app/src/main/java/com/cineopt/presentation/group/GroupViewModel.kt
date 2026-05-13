package com.cineopt.presentation.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.local.TokenDataStore
import com.cineopt.data.repository.SessionRepository
import com.cineopt.util.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GroupUiState(
    val myShareCode      : String? = null,
    val joinCode         : String  = "",
    val selectedMethod   : String  = "average",
    val isLoading        : Boolean = false,
    val loadingMessage   : String  = "",
    val errorMessage     : String? = null,
    val readySessionCode : String? = null   // не null → навігуємо на результат
)

@HiltViewModel
class GroupViewModel @Inject constructor(
    private val sessionRepository : SessionRepository,
    private val tokenDataStore    : TokenDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(GroupUiState())
    val uiState: StateFlow<GroupUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val shareCode = tokenDataStore.getShareCode()
            _uiState.update { it.copy(myShareCode = shareCode) }
        }
    }

    fun updateJoinCode(code: String) {
        _uiState.update { it.copy(joinCode = code.uppercase(), errorMessage = null) }
    }

    fun selectMethod(method: String) {
        _uiState.update { it.copy(selectedMethod = method) }
    }

    fun createSession() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading      = true,
                    loadingMessage = "Створюємо сесію...",
                    errorMessage   = null
                )
            }

            when (val result = sessionRepository.createSession(_uiState.value.selectedMethod)) {
                is ApiResult.Success -> {
                    val session = result.data
                    // Якщо вже є результати (наприклад тільки один учасник з результатом) — переходимо
                    // В нашому випадку після створення завжди чекаємо другого учасника
                    _uiState.update {
                        it.copy(
                            isLoading        = false,
                            // Показуємо код сесії в полі joinCode щоб можна було поділитись
                            joinCode         = session.code,
                            errorMessage     = null
                        )
                    }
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

    fun joinSession() {
        val code = _uiState.value.joinCode.trim()
        if (code.length < 4) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading      = true,
                    loadingMessage = "Приєднуємось до сесії...",
                    errorMessage   = null
                )
            }

            when (val result = sessionRepository.joinSession(code)) {
                is ApiResult.Success -> {
                    val session = result.data
                    if (session.status == "ready" && !session.results.isNullOrEmpty()) {
                        // Рекомендації готові — переходимо до результатів
                        _uiState.update {
                            it.copy(
                                isLoading        = false,
                                readySessionCode = session.code
                            )
                        }
                    } else {
                        // Чекаємо на інших учасників
                        _uiState.update {
                            it.copy(
                                isLoading      = false,
                                loadingMessage = "Очікуємо інших учасників...",
                                errorMessage   = "Сесія створена. Код: ${session.code}. " +
                                                 "Очікуємо поки всі приєднаються."
                            )
                        }
                    }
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

    fun onNavigated() {
        _uiState.update { it.copy(readySessionCode = null) }
    }
}
