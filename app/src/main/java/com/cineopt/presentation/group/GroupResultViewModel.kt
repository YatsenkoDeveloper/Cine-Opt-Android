package com.cineopt.presentation.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.remote.dto.RecommendationDto
import com.cineopt.data.remote.dto.SessionMemberDto
import com.cineopt.data.repository.SessionRepository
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
    val isLoading         : Boolean                   = true,
    val isRecalculating   : Boolean                   = false,
    val isWaiting         : Boolean                   = false,
    val errorMessage      : String?                   = null
)

@HiltViewModel
class GroupResultViewModel @Inject constructor(
    private val sessionRepository: SessionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GroupResultUiState())
    val uiState: StateFlow<GroupResultUiState> = _uiState.asStateFlow()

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
                            aggregationMethod = session.aggregationMethod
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
        viewModelScope.launch {
            _uiState.update { it.copy(isRecalculating = true, errorMessage = null) }

            when (val result = sessionRepository.recalculateSession(code, method)) {
                is ApiResult.Success -> {
                    val session = result.data
                    _uiState.update {
                        it.copy(
                            isRecalculating   = false,
                            recommendations   = session.results ?: emptyList(),
                            aggregationMethod = method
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
