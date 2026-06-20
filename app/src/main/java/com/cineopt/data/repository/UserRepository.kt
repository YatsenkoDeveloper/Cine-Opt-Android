package com.cineopt.data.repository

import com.cineopt.data.remote.api.CineOptApi
import com.cineopt.data.remote.dto.*
import com.cineopt.util.ApiResult
import com.cineopt.util.ApiCallWrapper
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val api: CineOptApi,
    private val apiWrapper: ApiCallWrapper
) {
    suspend fun getMyProfile(): ApiResult<UserDto> =
        apiWrapper.execute { api.getMyProfile() }

    // FIX: попередня версія створювала UpdateProfileRequest(displayName)
    // без birthDate, тому дата народження після онбордингу ніколи не
    // долітала до бекенду. Це блокувало роботу вікового фільтра
    // у RecommendationService.isAllowedForAge().
    suspend fun updateProfile(displayName: String, birthDate: String? = null): ApiResult<UserDto> =
        apiWrapper.execute { api.updateProfile(UpdateProfileRequest(displayName, birthDate)) }

    suspend fun getUserByShareCode(shareCode: String): ApiResult<PublicUserDto> =
        apiWrapper.execute { api.getUserByShareCode(shareCode) }
}
