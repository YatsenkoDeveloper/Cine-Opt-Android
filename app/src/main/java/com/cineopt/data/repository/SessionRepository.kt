package com.cineopt.data.repository
 
import com.cineopt.data.remote.api.CineOptApi
import com.cineopt.data.remote.dto.*
import com.cineopt.util.ApiResult
import com.cineopt.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepository @Inject constructor(
    private val api: CineOptApi
) {
    suspend fun createSession(
        aggregationMethod: String = "average"
    ): ApiResult<SessionDto> =
        safeApiCall { api.createSession(CreateSessionRequest(aggregationMethod)) }
 
    suspend fun joinSession(code: String): ApiResult<SessionDto> =
        safeApiCall { api.joinSession(JoinSessionRequest(code)) }
 
    suspend fun getSession(code: String): ApiResult<SessionDto> =
        safeApiCall { api.getSession(code) }
 
    suspend fun recalculateSession(
        code             : String,
        aggregationMethod: String
    ): ApiResult<SessionDto> =
        safeApiCall { api.recalculateSession(code, RecalculateRequest(aggregationMethod)) }
}