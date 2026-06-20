package com.cineopt.util

import retrofit2.Response

/**
 * Результат API запиту.
 *
 * Phase 3B (локалізація): Error тепер містить структурований String-код
 * для локалізації + опційний httpCode (для зворотної сумісності зі
 * старим Error.code: Int?).
 */
sealed class ApiResult<out T> {

    data class Success<T>(val data: T) : ApiResult<T>()

    /**
     * Помилка з кодом для локалізації + опційним повідомленням.
     *
     * @param code код для локалізації (ErrorMessages.NETWORK / UNAUTHORIZED / ...)
     * @param message людиночитане повідомлення (зазвичай українською)
     * @param rawMessage сире повідомлення з сервера для логування
     * @param httpCode HTTP статус (зворотна сумісність зі старим Error.code: Int?)
     */
    data class Error(
        val code      : String  = ErrorMessages.UNKNOWN,
        val message   : String  = "Помилка",
        val rawMessage: String? = null,
        val httpCode  : Int?    = null
    ) : ApiResult<Nothing>()

    object Loading : ApiResult<Nothing>()
}

// ── Зворотна сумісність — legacy safeApiCall ──────────────────────────
// Якщо десь у коді ще лишилось пряме використання safeApiCall —
// він далі працює. Новий код повинен використовувати ApiCallWrapper.

suspend fun <T> safeApiCall(call: suspend () -> Response<T>): ApiResult<T> {
    return try {
        val response = call()
        if (response.isSuccessful) {
            val body = response.body()
            if (body != null) {
                ApiResult.Success(body)
            } else {
                ApiResult.Error(
                    code     = ErrorMessages.UNKNOWN,
                    message  = "Empty response body",
                    httpCode = response.code()
                )
            }
        } else {
            ApiResult.Error(
                code     = ErrorMessages.UNKNOWN,
                message  = response.errorBody()?.string() ?: "HTTP ${response.code()}",
                httpCode = response.code()
            )
        }
    } catch (e: Exception) {
        ApiResult.Error(
            code    = ErrorMessages.codeFromException(e),
            message = e.message ?: "Network error"
        )
    }
}

// ── Розширення ────────────────────────────────────────────────────────

inline fun <T> ApiResult<T>.onSuccess(action: (T) -> Unit): ApiResult<T> {
    if (this is ApiResult.Success) action(data)
    return this
}

/**
 * УВАГА: сигнатура коллбека змінилась з (Int?, String) на (String, String).
 * Якщо у тебе десь є код типу:
 *    .onError { code, msg -> if (code == 404) ... }
 * заміни на:
 *    .onError { code, msg -> if (code == ErrorMessages.NOT_FOUND) ... }
 * або використай .onErrorHttp { httpCode, msg -> ... } нижче.
 */
inline fun <T> ApiResult<T>.onError(action: (code: String, message: String) -> Unit): ApiResult<T> {
    if (this is ApiResult.Error) action(code, message)
    return this
}

/**
 * Альтернативна форма для коду що працює з HTTP кодами (Int?).
 * Корисно для зворотної сумісності.
 */
inline fun <T> ApiResult<T>.onErrorHttp(action: (httpCode: Int?, message: String) -> Unit): ApiResult<T> {
    if (this is ApiResult.Error) action(httpCode, message)
    return this
}

fun <T> ApiResult<T>.getOrNull(): T? =
    if (this is ApiResult.Success) data else null
