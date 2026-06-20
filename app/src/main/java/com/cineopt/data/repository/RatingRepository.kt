package com.cineopt.data.repository

import com.cineopt.data.remote.api.CineOptApi
import com.cineopt.data.remote.dto.*
import com.cineopt.util.ApiResult
import com.cineopt.util.ApiCallWrapper
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RatingRepository @Inject constructor(
    private val api: CineOptApi,
    private val apiWrapper: ApiCallWrapper
) {
    suspend fun getMyRatings(): ApiResult<List<RatingDto>> =
        apiWrapper.execute { api.getMyRatings() }

    // Phase 3A: дозволяємо викликати або через окремі параметри (legacy),
    // або через готовий DTO (як зручніше у новому коді).
    suspend fun rateMovie(movieId: Int, rating: Double): ApiResult<StatusResponse> =
        apiWrapper.execute { api.rateMovie(RateMovieRequest(movieId, rating)) }

    suspend fun rateMovie(request: RateMovieRequest): ApiResult<StatusResponse> =
        apiWrapper.execute { api.rateMovie(request) }

    suspend fun batchRateMovies(ratings: List<RateMovieRequest>): ApiResult<StatusResponse> =
        apiWrapper.execute { api.batchRateMovies(BatchRatingsRequest(ratings)) }

    suspend fun deleteRating(movieId: Int): ApiResult<StatusResponse> =
        apiWrapper.execute { api.deleteRating(movieId) }
}
