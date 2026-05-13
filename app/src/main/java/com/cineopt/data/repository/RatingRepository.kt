package com.cineopt.data.repository

import com.cineopt.data.remote.api.CineOptApi
import com.cineopt.data.remote.dto.*
import com.cineopt.util.ApiResult
import com.cineopt.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RatingRepository @Inject constructor(
    private val api: CineOptApi
) {
    suspend fun getMyRatings(): ApiResult<List<RatingDto>> =
        safeApiCall { api.getMyRatings() }

    suspend fun rateMovie(movieId: Int, rating: Double): ApiResult<StatusResponse> =
        safeApiCall { api.rateMovie(RateMovieRequest(movieId, rating)) }

    suspend fun batchRateMovies(ratings: List<RateMovieRequest>): ApiResult<StatusResponse> =
        safeApiCall { api.batchRateMovies(BatchRatingsRequest(ratings)) }

    suspend fun deleteRating(movieId: Int): ApiResult<StatusResponse> =
        safeApiCall { api.deleteRating(movieId) }
}
