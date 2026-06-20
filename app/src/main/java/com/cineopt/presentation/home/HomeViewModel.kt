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

    fun loadData() {
        viewModelScope.launch {
            // Завантажуємо share code з локального сховища
            val shareCode = tokenDataStore.getShareCode()

            // ВИПРАВЛЕННЯ: Додаємо errorMessage = null, щоб банер зник ОДРАЗУ при початку запиту
            _uiState.update { it.copy(shareCode = shareCode, isLoading = true, errorMessage = null) }

            // Завантажуємо популярні фільми
            when (val result = movieRepository.getPopularMovies(20)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            popularMovies = result.data,
                            isLoading     = false
                            // errorMessage вже null завдяки рядку вище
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

    fun refresh() {
        // 1. Примусово вбиваємо помилку одразу, до запуску мережі
        _uiState.update { it.copy(errorMessage = null, isLoading = true) }

        // 2. Тепер запускаємо завантаження
        loadData()
    }

    fun retryIfError() { if (_uiState.value.errorMessage != null) loadData() }
}
