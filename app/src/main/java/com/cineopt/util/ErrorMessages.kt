package com.cineopt.util

import android.content.Context
import com.cineopt.R

/**
 * Централізований перекладач кодів помилок у локалізовані повідомлення.
 *
 * Замість того щоб у кожному ViewModel робити if/else по типах помилок
 * Retrofit/IOException/HttpException, ми обгортаємо все у Repository
 * шарі і повертаємо ApiResult.Error з структурованим кодом
 * (наприклад "network", "unauthorized", "server"). Шар UI потім просто
 * бере цей код і запитує локалізований текст у ErrorMessages.
 */
object ErrorMessages {

    // Коди помилок (узгоджено з ApiError.code з бекенду)
    const val NETWORK         = "network"
    const val UNAUTHORIZED    = "unauthorized"
    const val FORBIDDEN       = "forbidden"
    const val NOT_FOUND       = "not_found"
    const val BAD_REQUEST     = "bad_request"
    const val SERVER_ERROR    = "server_error"
    const val UNKNOWN         = "unknown"
    const val CONFLICT        = "conflict"

    /**
     * Конвертує код помилки у локалізоване українське повідомлення.
     */
    fun translate(context: Context, code: String, fallback: String? = null): String {
        return when (code) {
            NETWORK      -> context.getString(R.string.error_network)
            UNAUTHORIZED -> context.getString(R.string.error_unauthorized)
            FORBIDDEN    -> context.getString(R.string.error_forbidden)
            NOT_FOUND    -> context.getString(R.string.error_not_found)
            BAD_REQUEST  -> context.getString(R.string.error_bad_request)
            SERVER_ERROR -> context.getString(R.string.error_server)
            CONFLICT     -> context.getString(R.string.error_conflict)
            UNKNOWN      -> context.getString(R.string.error_unknown)
            else         -> fallback ?: context.getString(R.string.error_unknown)
        }
    }

    /**
     * Перетворює виключення з Retrofit/OkHttp у код помилки.
     */
    fun codeFromException(throwable: Throwable): String {
        return when (throwable) {
            is java.net.UnknownHostException        -> NETWORK
            is java.net.SocketTimeoutException      -> NETWORK
            is java.net.ConnectException            -> NETWORK
            is java.io.IOException                  -> NETWORK
            is retrofit2.HttpException              -> {
                when (throwable.code()) {
                    400      -> BAD_REQUEST
                    401      -> UNAUTHORIZED
                    403      -> FORBIDDEN
                    404      -> NOT_FOUND
                    409      -> CONFLICT
                    in 500..599 -> SERVER_ERROR
                    else     -> UNKNOWN
                }
            }
            else                                    -> UNKNOWN
        }
    }
}
