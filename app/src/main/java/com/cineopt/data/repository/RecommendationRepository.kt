package com.cineopt.data.repository
 
import com.cineopt.data.remote.api.CineOptApi
import com.cineopt.data.remote.dto.*
import com.cineopt.util.ApiResult
import com.cineopt.util.ApiCallWrapper
import javax.inject.Inject
import javax.inject.Singleton
 
@Singleton
class RecommendationRepository @Inject constructor(
    private val api: CineOptApi,
    private val apiWrapper: ApiCallWrapper
) {
    suspend fun getRecommendations(): ApiResult<RecommendationsResponse> =
        apiWrapper.execute { api.getRecommendations() }
}