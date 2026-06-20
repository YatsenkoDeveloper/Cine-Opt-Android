package com.cineopt.data.repository
 
import com.cineopt.data.remote.api.CineOptApi
import com.cineopt.data.remote.dto.*
import com.cineopt.util.ApiResult
import com.cineopt.util.ApiCallWrapper
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepository @Inject constructor(
    private val api: CineOptApi,
    private val apiWrapper: ApiCallWrapper
) {
    suspend fun createSession(
        aggregationMethod: String = "average"
    ): ApiResult<SessionDto> =
        apiWrapper.execute { api.createSession(CreateSessionRequest(aggregationMethod)) }
 
    suspend fun joinSession(code: String): ApiResult<SessionDto> =
        apiWrapper.execute { api.joinSession(JoinSessionRequest(code)) }
 
    suspend fun getSession(code: String): ApiResult<SessionDto> =
        apiWrapper.execute { api.getSession(code) }
 
    suspend fun recalculateSession(
        code             : String,
        aggregationMethod: String
    ): ApiResult<SessionDto> =
        apiWrapper.execute { api.recalculateSession(code, RecalculateRequest(aggregationMethod)) }
}