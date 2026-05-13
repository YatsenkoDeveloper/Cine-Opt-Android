package com.cineopt.data.repository

import com.cineopt.data.remote.api.CineOptApi
import com.cineopt.data.remote.dto.*
import com.cineopt.util.ApiResult
import com.cineopt.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val api: CineOptApi
) {
    suspend fun getMyProfile(): ApiResult<UserDto> =
        safeApiCall { api.getMyProfile() }

    // FIX: попередня версія створювала UpdateProfileRequest(displayName)
    // без birthDate, тому дата народження після онбордингу ніколи не
    // долітала до бекенду. Це блокувало роботу вікового фільтра
    // у RecommendationService.isAllowedForAge().
    suspend fun updateProfile(displayName: String, birthDate: String? = null): ApiResult<UserDto> =
        safeApiCall { api.updateProfile(UpdateProfileRequest(displayName, birthDate)) }

    suspend fun getUserByShareCode(shareCode: String): ApiResult<PublicUserDto> =
        safeApiCall { api.getUserByShareCode(shareCode) }
}
