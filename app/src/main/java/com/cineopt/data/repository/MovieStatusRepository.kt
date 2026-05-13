package com.cineopt.data.repository

import com.cineopt.data.remote.api.CineOptApi
import com.cineopt.data.remote.dto.*
import com.cineopt.util.ApiResult
import com.cineopt.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MovieStatusRepository @Inject constructor(
    private val api: CineOptApi
) {
    /**
     * Встановити/змінити статус фільму. Бекенд робить upsert: якщо у
     * фільму вже є інший статус, він перезаписується. Для статусів
     * watched_liked / watched_disliked бекенд ще й оновить рейтинг.
     */
    suspend fun setStatus(movieId: Int, status: String): ApiResult<StatusResponse> =
        safeApiCall { api.setMovieStatus(SetMovieStatusRequest(movieId, status)) }

    /**
     * Видалити запис статусу. Не зачіпає рейтинг — якщо ти хочеш
     * прибрати "сподобалось", тобі додатково треба окремо змінити
     * або видалити рейтинг через RatingRepository.
     */
    suspend fun deleteStatus(movieId: Int): ApiResult<StatusResponse> =
        safeApiCall { api.deleteMovieStatus(movieId) }

    /**
     * Список усіх статусів — для синхронізації UI на екрані
     * рекомендацій (показати бейджик "у списку" або "переглянуто"
     * біля картки).
     */
    suspend fun getAllStatuses(): ApiResult<List<MovieStatusDto>> =
        safeApiCall { api.getAllMyStatuses() }

    /**
     * Список watchlist з повними даними фільмів — для рендера
     * WatchlistScreen.
     */
    suspend fun getWatchlist(): ApiResult<MovieStatusListResponse> =
        safeApiCall { api.getMyWatchlist() }
}
