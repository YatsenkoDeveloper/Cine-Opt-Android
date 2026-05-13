package com.cineopt.data.repository
 
import com.cineopt.data.remote.api.CineOptApi
import com.cineopt.data.remote.dto.*
import com.cineopt.util.ApiResult
import com.cineopt.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton
 
@Singleton
class RecommendationRepository @Inject constructor(
    private val api: CineOptApi
) {
    suspend fun getRecommendations(): ApiResult<RecommendationsResponse> =
        safeApiCall { api.getRecommendations() }
}