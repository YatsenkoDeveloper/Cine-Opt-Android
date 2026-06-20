package com.cineopt.presentation.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.repository.SessionRepository
import com.cineopt.util.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Стан екрана "Вибір для компанії" (групи).
 *
 * Phase 3A fixes:
 *  - Прибрали myShareCode — це був user-level код, який плутав з кодом
 *    сесії і не використовувався у функціоналі приєднання. Якщо колись
 *    додамо фічу "Додати друга за кодом" — повернемо у тому контексті
 *  - readySessionCode після createSession ставиться одразу, бо хост
 *    тепер автоматично є учасником сесії на бекенді (виправили
 *    SessionRoutes.kt)
 */
data class GroupUiState(
    val joinCode         : String  = "",
    val selectedMethod   : String  = "average",
    val isLoading        : Boolean = false,
    val loadingMessage   : String  = "",
    val errorMessage     : String? = null,
    val readySessionCode : String? = null   // не null → навігуємо на результат
)

@HiltViewModel
class GroupViewModel @Inject constructor(
    private val sessionRepository : SessionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GroupUiState())
    val uiState: StateFlow<GroupUiState> = _uiState.asStateFlow()

    fun updateJoinCode(code: String) {
        // Session code завжди uppercase (бекенд генерує тільки великі
        // літери у setOf "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"). Якщо
        // користувач вводить малі — конвертуємо автоматично.
        _uiState.update { it.copy(joinCode = code.uppercase(), errorMessage = null) }
    }

    fun selectMethod(method: String) {
        _uiState.update { it.copy(selectedMethod = method) }
    }

    /**
     * Створити нову групову сесію. Бекенд автоматично додає хоста як
     * першого учасника, тому одразу після успіху ми переходимо на
     * екран результатів сесії (де хост чекає інших учасників).
     */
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
                    // Хост одразу заходить у сесію (без необхідності
                    // повторно натискати "Приєднатись"). Це фікс UX:
                    // раніше хост залишався на екрані вибору, що було
                    // дивно — він же щойно сесію створив.
                    _uiState.update {
                        it.copy(
                            isLoading        = false,
                            readySessionCode = session.code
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

    /**
     * Приєднатись до існуючої сесії за кодом. На відміну від
     * createSession, тут код вводить користувач — і ми не знаємо чи він
     * вірний поки бекенд не перевірить.
     */
    fun joinSession() {
        val code = _uiState.value.joinCode.trim()
        if (code.length < 4) {
            _uiState.update { it.copy(errorMessage = "Введіть код сесії") }
            return
        }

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
                    // Завжди переходимо на екран результатів — там і
                    // буде видно, чи рекомендації вже готові, чи ще
                    // чекаємо інших учасників.
                    _uiState.update {
                        it.copy(
                            isLoading        = false,
                            readySessionCode = session.code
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

    fun onNavigated() {
        _uiState.update { it.copy(readySessionCode = null) }
    }
}
