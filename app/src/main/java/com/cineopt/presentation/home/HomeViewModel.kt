package com.cineopt.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cineopt.data.local.TokenDataStore
import com.cineopt.data.remote.dto.MovieDto
import com.cineopt.data.repository.MovieRepository
import com.cineopt.util.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val popularMovies : List<MovieDto> = emptyList(),
    val shareCode     : String?        = null,
    val displayName   : String?        = null,
    val isLoading     : Boolean        = true,
    val errorMessage  : String?        = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val movieRepository: MovieRepository,
    private val tokenDataStore : TokenDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            // Завантажуємо share code з локального сховища
            val shareCode = tokenDataStore.getShareCode()
            _uiState.update { it.copy(shareCode = shareCode) }

            // Завантажуємо популярні фільми
            _uiState.update { it.copy(isLoading = true) }
            when (val result = movieRepository.getPopularMovies(20)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            popularMovies = result.data,
                            isLoading     = false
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

    fun refresh() = loadData()
}
