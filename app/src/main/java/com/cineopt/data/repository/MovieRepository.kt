package com.cineopt.data.repository

import com.cineopt.data.remote.api.CineOptApi
import com.cineopt.data.remote.dto.MovieDetailDto
import com.cineopt.data.remote.dto.MovieDto
import com.cineopt.data.remote.dto.MovieSearchResponse
import com.cineopt.util.ApiCallWrapper
import com.cineopt.util.ApiResult
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Phase 3B (локалізація): тепер через apiWrapper.execute який автоматично
 * локалізує помилки українською. API методи повертають Response<T>,
 * wrapper розпаковує body та обробляє isSuccessful.
 */
@Singleton
class MovieRepository @Inject constructor(
    private val api       : CineOptApi,
    private val apiWrapper: ApiCallWrapper
) {
    suspend fun getPopularMovies(limit: Int = 20): ApiResult<List<MovieDto>> =
        apiWrapper.execute { api.getPopularMovies(limit) }

    suspend fun searchMovies(
        query   : String,
        page    : Int = 1,
        pageSize: Int = 20
    ): ApiResult<MovieSearchResponse> =
        apiWrapper.execute { api.searchMovies(query, page, pageSize) }

    suspend fun getMovie(movieId: Int): ApiResult<MovieDto> =
        apiWrapper.execute { api.getMovie(movieId) }

    suspend fun getMovieDetail(movieId: Int): ApiResult<MovieDetailDto> =
        apiWrapper.execute { api.getMovieDetail(movieId) }
}
