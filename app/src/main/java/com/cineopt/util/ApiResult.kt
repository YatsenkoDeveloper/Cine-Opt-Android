package com.cineopt.util

import retrofit2.Response

sealed class ApiResult<out T> {
    data class Success<T>(val data: T)  : ApiResult<T>()
    data class Error(
        val code   : Int?    = null,
        val message: String  = "Unknown error"
    ) : ApiResult<Nothing>()
    object Loading : ApiResult<Nothing>()
}

suspend fun <T> safeApiCall(call: suspend () -> Response<T>): ApiResult<T> {
    return try {
        val response = call()
        if (response.isSuccessful) {
            val body = response.body()
            if (body != null) {
                ApiResult.Success(body)
            } else {
                ApiResult.Error(response.code(), "Empty response body")
            }
        } else {
            ApiResult.Error(
                code    = response.code(),
                message = response.errorBody()?.string() ?: "HTTP ${response.code()}"
            )
        }
    } catch (e: Exception) {
        ApiResult.Error(message = e.message ?: "Network error")
    }
}

// Зручні розширення для обробки результату
inline fun <T> ApiResult<T>.onSuccess(action: (T) -> Unit): ApiResult<T> {
    if (this is ApiResult.Success) action(data)
    return this
}

inline fun <T> ApiResult<T>.onError(action: (code: Int?, message: String) -> Unit): ApiResult<T> {
    if (this is ApiResult.Error) action(code, message)
    return this
}

fun <T> ApiResult<T>.getOrNull(): T? =
    if (this is ApiResult.Success) data else null
