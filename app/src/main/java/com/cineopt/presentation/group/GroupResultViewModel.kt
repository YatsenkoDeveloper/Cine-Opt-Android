package com.cineopt.presentation.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.remote.dto.AggregationQualityDto
import com.cineopt.data.remote.dto.RecommendationDto
import com.cineopt.data.remote.dto.SessionMemberDto
import com.cineopt.data.repository.SessionRepository
import com.cineopt.data.repository.UserRepository
import com.cineopt.util.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GroupResultUiState(
    val sessionCode       : String                    = "",
    val members           : List<SessionMemberDto>    = emptyList(),
    val recommendations   : List<RecommendationDto>   = emptyList(),
    val aggregationMethod : String                    = "average",
    val hostUserId        : String?                   = null,
    val currentUserId     : String?                   = null,
    val isLoading         : Boolean                   = true,
    val isRecalculating   : Boolean                   = false,
    val isWaiting         : Boolean                   = false,
    val errorMessage      : String?                   = null,

    // Phase 3B: метрики якості агрегації для UI індикатора
    val quality           : AggregationQualityDto?    = null
) {
    val isHost: Boolean
        get() = hostUserId != null
                && currentUserId != null
                && hostUserId == currentUserId
}

@HiltViewModel
class GroupResultViewModel @Inject constructor(
    private val sessionRepository : SessionRepository,
    private val userRepository    : UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GroupResultUiState())
    val uiState: StateFlow<GroupResultUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            when (val result = userRepository.getMyProfile()) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(currentUserId = result.data.id) }
                }
                else -> Unit
            }
        }
    }

    fun loadSession(code: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, sessionCode = code, errorMessage = null) }

            when (val result = sessionRepository.getSession(code)) {
                is ApiResult.Success -> {
                    val session = result.data
                    val isWaiting = session.status != "ready" || session.results.isNullOrEmpty()

                    _uiState.update {
                        it.copy(
                            isLoading         = false,
                            isWaiting         = isWaiting,
                            members           = session.members,
                            recommendations   = session.results ?: emptyList(),
                            aggregationMethod = session.aggregationMethod,
                            hostUserId        = session.hostUserId,
                            quality           = session.quality        // Phase 3B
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

    fun refresh(code: String) = loadSession(code)

    fun recalculate(code: String, method: String) {
        if (!_uiState.value.isHost) {
            _uiState.update {
                it.copy(errorMessage = "Тільки організатор може змінювати метод")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isRecalculating = true, errorMessage = null) }

            when (val result = sessionRepository.recalculateSession(code, method)) {
                is ApiResult.Success -> {
                    val session = result.data
                    _uiState.update {
                        it.copy(
                            isRecalculating   = false,
                            recommendations   = session.results ?: emptyList(),
                            aggregationMethod = method,
                            quality           = session.quality        // Phase 3B
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isRecalculating = false, errorMessage = result.message)
                    }
                }
                else -> Unit
            }
        }
    }
}
