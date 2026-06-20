package com.cineopt.data.remote.api

import com.cineopt.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

interface CineOptApi {

    // ── Movies ────────────────────────────────────────────────

    @GET("movies/popular")
    suspend fun getPopularMovies(
        @Query("limit") limit: Int = 20
    ): Response<List<MovieDto>>

    @GET("movies/search")
    suspend fun searchMovies(
        @Query("q")        query   : String,
        @Query("page")     page    : Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): Response<MovieSearchResponse>

    @GET("movies/{id}")
    suspend fun getMovie(
        @Path("id") movieId: Int
    ): Response<MovieDto>

    // Phase 3A: повна детальна інформація з акторами/режисером
    @GET("movies/{id}/detail")
    suspend fun getMovieDetail(
        @Path("id") movieId: Int
    ): Response<MovieDetailDto>

    // ── Users ─────────────────────────────────────────────────

    @GET("users/me")
    suspend fun getMyProfile(): Response<UserDto>

    @PATCH("users/me")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequest
    ): Response<UserDto>

    @GET("users/by-code/{shareCode}")
    suspend fun getUserByShareCode(
        @Path("shareCode") shareCode: String
    ): Response<PublicUserDto>

    // ── Ratings ───────────────────────────────────────────────

    @GET("ratings")
    suspend fun getMyRatings(): Response<List<RatingDto>>

    @POST("ratings")
    suspend fun rateMovie(
        @Body request: RateMovieRequest
    ): Response<StatusResponse>

    @POST("ratings/batch")
    suspend fun batchRateMovies(
        @Body request: BatchRatingsRequest
    ): Response<StatusResponse>

    @DELETE("ratings/{movieId}")
    suspend fun deleteRating(
        @Path("movieId") movieId: Int
    ): Response<StatusResponse>

    // ── Recommendations ───────────────────────────────────────

    @GET("recommendations")
    suspend fun getRecommendations(): Response<RecommendationsResponse>

    // ── Movie Status (Phase 2) ────────────────────────────────

    @POST("movie-status")
    suspend fun setMovieStatus(
        @Body request: SetMovieStatusRequest
    ): Response<StatusResponse>

    @DELETE("movie-status/{movieId}")
    suspend fun deleteMovieStatus(
        @Path("movieId") movieId: Int
    ): Response<StatusResponse>

    @GET("movie-status")
    suspend fun getAllMyStatuses(): Response<List<MovieStatusDto>>

    @GET("movie-status/watchlist")
    suspend fun getMyWatchlist(): Response<MovieStatusListResponse>

    // ── Sessions ──────────────────────────────────────────────

    @POST("sessions")
    suspend fun createSession(
        @Body request: CreateSessionRequest
    ): Response<SessionDto>

    @POST("sessions/join")
    suspend fun joinSession(
        @Body request: JoinSessionRequest
    ): Response<SessionDto>

    @GET("sessions/{code}")
    suspend fun getSession(
        @Path("code") code: String
    ): Response<SessionDto>

    @POST("sessions/{code}/recalculate")
    suspend fun recalculateSession(
        @Path("code") code   : String,
        @Body         request: RecalculateRequest
    ): Response<SessionDto>
}
