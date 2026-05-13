package com.cineopt.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ── Movie ─────────────────────────────────────────────────────

@Serializable
data class GenreDto(
    val id  : Int,
    val name: String
)

@Serializable
data class MovieDto(
    val id               : Int,
    val title            : String,
    val overview         : String?  = null,
    @SerialName("releaseYear")
    val releaseYear      : Int?     = null,
    val runtime          : Int?     = null,
    val voteAverage      : Double   = 0.0,
    val popularity       : Double   = 0.0,
    val originalLanguage : String?  = null,
    val genres           : List<GenreDto> = emptyList(),
    val posterPath       : String?  = null
)

@Serializable
data class MovieSearchResponse(
    val movies  : List<MovieDto>,
    val total   : Int,
    val page    : Int,
    val pageSize: Int
)

// ── User ──────────────────────────────────────────────────────

@Serializable
data class UserDto(
    val id          : String,
    val displayName : String,
    val shareCode   : String,
    val ratingsCount: Int     = 0,
    val hasVector   : Boolean = false,
    val birthDate   : String? = null
)

@Serializable
data class UpdateProfileRequest(
    val displayName: String,
    val birthDate  : String? = null
)

@Serializable
data class PublicUserDto(
    val id          : String,
    val displayName : String,
    val shareCode   : String
)

// ── Ratings ───────────────────────────────────────────────────

@Serializable
data class RateMovieRequest(
    val movieId: Int,
    val rating : Double
)

@Serializable
data class BatchRatingsRequest(
    val ratings: List<RateMovieRequest>
)

@Serializable
data class RatingDto(
    val movieId   : Int,
    val movieTitle: String,
    val rating    : Double,
    val createdAt : String
)

// ── Recommendations ───────────────────────────────────────────

@Serializable
data class RecommendationDto(
    val movie: MovieDto,
    val score: Double
)

@Serializable
data class RecommendationsResponse(
    val recommendations: List<RecommendationDto>,
    val vectorReady    : Boolean,
    val ratingsCount   : Int
)

// ── Movie Status (Phase 2) ────────────────────────────────────
//
// Допустимі значення `status` — підтримуються бекендом і
// перевіряються там же:
//   - "watchlist"         — подивитись пізніше
//   - "skipped"           — не цікавить, не показувати
//   - "watched_liked"     — подивлено, сподобалось
//   - "watched_disliked"  — подивлено, не сподобалось
//
// На клієнті є об'єкт MovieStatusValues для уникнення magic strings.

object MovieStatusValues {
    const val WATCHLIST        = "watchlist"
    const val SKIPPED          = "skipped"
    const val WATCHED_LIKED    = "watched_liked"
    const val WATCHED_DISLIKED = "watched_disliked"
}

@Serializable
data class SetMovieStatusRequest(
    val movieId: Int,
    val status : String
)

@Serializable
data class MovieStatusDto(
    val movieId  : Int,
    val status   : String,
    val createdAt: String
)

@Serializable
data class MovieStatusWithMovieDto(
    val movie    : MovieDto,
    val status   : String,
    val createdAt: String
)

@Serializable
data class MovieStatusListResponse(
    val items: List<MovieStatusWithMovieDto>
)

// ── Group Session ─────────────────────────────────────────────

@Serializable
data class CreateSessionRequest(
    val aggregationMethod: String = "average"
)

@Serializable
data class JoinSessionRequest(
    val sessionCode: String
)

@Serializable
data class SessionMemberDto(
    val userId     : String,
    val displayName: String,
    val joinedAt   : String
)

@Serializable
data class SessionDto(
    val id                : String,
    val code              : String,
    val status            : String,
    val aggregationMethod : String,
    val members           : List<SessionMemberDto>,
    val results           : List<RecommendationDto>? = null,
    val createdAt         : String,
    val expiresAt         : String
)

@Serializable
data class RecalculateRequest(
    val aggregationMethod: String
)

// ── Generic ───────────────────────────────────────────────────

@Serializable
data class StatusResponse(
    val status: String,
    val rated  : Int? = null
)

@Serializable
data class ApiError(
    val code   : String,
    val message: String
)
