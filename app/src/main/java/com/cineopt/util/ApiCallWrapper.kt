package com.cineopt.util

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class BackendApiError(
    val code   : String  = "unknown",
    val message: String  = ""
)

/**
 * Утиліта для Repository класів — обгортає API виклики з уніфікованою
 * обробкою помилок та локалізацією повідомлень українською.
 *
 * У CineOpt всі методи Retrofit API оголошені як
 *   suspend fun something(): Response<T>
 *
 * тому головний метод execute розпаковує Response<T> у T і повертає
 * ApiResult<T>. Якщо ваш API колись поверне T напряму — використайте
 * executeRaw.
 */
@Singleton
class ApiCallWrapper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {

    /**
     * Викликає Retrofit-метод що повертає Response<T> і обробляє результат.
     */
    suspend fun <T : Any> execute(block: suspend () -> Response<T>): ApiResult<T> {
        return try {
            val response = block()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error(
                        code     = ErrorMessages.UNKNOWN,
                        message  = ErrorMessages.translate(context, ErrorMessages.UNKNOWN),
                        httpCode = response.code()
                    )
                }
            } else {
                val rawBody = response.errorBody()?.string()
                val code = httpStatusToCode(response.code())
                val backendMessage = parseBackendMessage(rawBody)
                val message = backendMessage
                    ?: ErrorMessages.translate(context, code)

                ApiResult.Error(
                    code       = code,
                    message    = message,
                    rawMessage = rawBody,
                    httpCode   = response.code()
                )
            }
        } catch (e: HttpException) {
            val code = ErrorMessages.codeFromException(e)
            val raw = e.response()?.errorBody()?.string()
            val backendMessage = parseBackendMessage(raw)
            val message = backendMessage
                ?: ErrorMessages.translate(context, code)
            ApiResult.Error(
                code       = code,
                message    = message,
                rawMessage = raw,
                httpCode   = e.code()
            )
        } catch (e: Exception) {
            val code = ErrorMessages.codeFromException(e)
            val message = ErrorMessages.translate(context, code)
            ApiResult.Error(
                code       = code,
                message    = message,
                rawMessage = e.message
            )
        }
    }

    /**
     * Альтернативний метод для випадків коли блок повертає T напряму.
     */
    suspend fun <T> executeRaw(block: suspend () -> T): ApiResult<T> {
        return try {
            ApiResult.Success(block())
        } catch (e: HttpException) {
            val code = ErrorMessages.codeFromException(e)
            val raw = e.response()?.errorBody()?.string()
            val backendMessage = parseBackendMessage(raw)
            val message = backendMessage
                ?: ErrorMessages.translate(context, code)
            ApiResult.Error(
                code       = code,
                message    = message,
                rawMessage = raw,
                httpCode   = e.code()
            )
        } catch (e: Exception) {
            val code = ErrorMessages.codeFromException(e)
            val message = ErrorMessages.translate(context, code)
            ApiResult.Error(
                code       = code,
                message    = message,
                rawMessage = e.message
            )
        }
    }

    private fun httpStatusToCode(httpCode: Int): String = when (httpCode) {
        400      -> ErrorMessages.BAD_REQUEST
        401      -> ErrorMessages.UNAUTHORIZED
        403      -> ErrorMessages.FORBIDDEN
        404      -> ErrorMessages.NOT_FOUND
        409      -> ErrorMessages.CONFLICT
        in 500..599 -> ErrorMessages.SERVER_ERROR
        else     -> ErrorMessages.UNKNOWN
    }

    private fun parseBackendMessage(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return try {
            val parsed = json.decodeFromString(BackendApiError.serializer(), raw)
            parsed.message.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            null
        }
    }
}
