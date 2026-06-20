package com.cineopt.di

import android.content.Context
import com.cineopt.BuildConfig
import com.cineopt.data.local.TokenDataStore
import com.cineopt.data.remote.api.CineOptApi
import com.cineopt.data.repository.*
import com.cineopt.util.ApiCallWrapper
import com.cineopt.util.Environment
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * Об'єднаний AppModule для Phase 3A + seamless URL switching + Phase 3B локалізація.
 *
 * Зміни порівняно з минулою версією:
 *   - Phase 3A: Retrofit використовує Environment.baseUrl (автоматичне
 *     перемикання емулятор / фізичний телефон / release)
 *   - Phase 3B: додано provideApiCallWrapper для уніфікованої обробки
 *     помилок із локалізацією українською. Усі Repository тепер
 *     приймають ApiCallWrapper як другий параметр.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient         = true
        encodeDefaults    = true
        explicitNulls     = false
    }

    @Provides
    @Singleton
    fun provideTokenDataStore(
        @ApplicationContext context: Context
    ): TokenDataStore = TokenDataStore(context)

    @Provides
    @Singleton
    fun provideOkHttpClient(
        tokenDataStore: TokenDataStore
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG)
                HttpLoggingInterceptor.Level.BODY
            else
                HttpLoggingInterceptor.Level.NONE
        }

        return OkHttpClient.Builder()
            .addInterceptor { chain ->
                val token = runBlocking {
                    try {
                        com.google.firebase.auth.FirebaseAuth.getInstance()
                            .currentUser
                            ?.getIdToken(false)
                            ?.await()
                            ?.token
                    } catch (e: Exception) {
                        null
                    }
                }
                val request = if (token != null) {
                    chain.request().newBuilder()
                        .addHeader("Authorization", "Bearer $token")
                        .build()
                } else {
                    chain.request()
                }
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        json        : Json
    ): Retrofit {
        val url = Environment.baseUrl
        android.util.Log.i(
            "CineOpt",
            "Using BASE_URL = $url (emulator=${Environment.isEmulator}, " +
            "debug=${BuildConfig.DEBUG})"
        )

        return Retrofit.Builder()
            .baseUrl("$url/")
            .client(okHttpClient)
            .addConverterFactory(
                json.asConverterFactory("application/json".toMediaType())
            )
            .build()
    }

    @Provides
    @Singleton
    fun provideCineOptApi(retrofit: Retrofit): CineOptApi =
        retrofit.create(CineOptApi::class.java)

    // Phase 3B: ApiCallWrapper для уніфікованої обробки помилок
    @Provides
    @Singleton
    fun provideApiCallWrapper(
        @ApplicationContext context: Context,
        json: Json
    ): ApiCallWrapper = ApiCallWrapper(context, json)

    // ── Repositories ──────────────────────────────────────────────

    @Provides
    @Singleton
    fun provideAuthRepository(
        tokenDataStore: TokenDataStore
    ): AuthRepository = AuthRepository(tokenDataStore)

    @Provides
    @Singleton
    fun provideMovieRepository(
        api: CineOptApi,
        wrapper: ApiCallWrapper
    ): MovieRepository = MovieRepository(api, wrapper)

    @Provides
    @Singleton
    fun provideRatingRepository(
        api: CineOptApi,
        wrapper: ApiCallWrapper
    ): RatingRepository = RatingRepository(api, wrapper)

    @Provides
    @Singleton
    fun provideRecommendationRepository(
        api: CineOptApi,
        wrapper: ApiCallWrapper
    ): RecommendationRepository = RecommendationRepository(api, wrapper)

    @Provides
    @Singleton
    fun provideSessionRepository(
        api: CineOptApi,
        wrapper: ApiCallWrapper
    ): SessionRepository = SessionRepository(api, wrapper)

    @Provides
    @Singleton
    fun provideUserRepository(
        api: CineOptApi,
        wrapper: ApiCallWrapper
    ): UserRepository = UserRepository(api, wrapper)

    // Phase 2
    @Provides
    @Singleton
    fun provideMovieStatusRepository(
        api: CineOptApi,
        wrapper: ApiCallWrapper
    ): MovieStatusRepository = MovieStatusRepository(api, wrapper)
}
