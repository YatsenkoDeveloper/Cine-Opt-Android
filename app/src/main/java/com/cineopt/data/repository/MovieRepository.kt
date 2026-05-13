package com.cineopt.data.repository

import com.cineopt.data.remote.api.CineOptApi
import com.cineopt.data.remote.dto.MovieDto
import com.cineopt.data.remote.dto.MovieSearchResponse
import com.cineopt.util.ApiResult
import com.cineopt.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MovieRepository @Inject constructor(
    private val api: CineOptApi
) {
    suspend fun getPopularMovies(limit: Int = 20): ApiResult<List<MovieDto>> =
        safeApiCall { api.getPopularMovies(limit) }

    suspend fun searchMovies(
        query   : String,
        page    : Int = 1,
        pageSize: Int = 20
    ): ApiResult<MovieSearchResponse> =
        safeApiCall { api.searchMovies(query, page, pageSize) }

    suspend fun getMovie(movieId: Int): ApiResult<MovieDto> =
        safeApiCall { api.getMovie(movieId) }
}
