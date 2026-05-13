package com.cineopt.di

import android.content.Context
import com.cineopt.BuildConfig
import com.cineopt.data.local.TokenDataStore
import com.cineopt.data.remote.api.CineOptApi
import com.cineopt.data.repository.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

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
            // Додаємо Firebase ID токен до кожного запиту.
            // ВІДОМЕ ОБМЕЖЕННЯ: цей interceptor використовує runBlocking,
            // що теоретично може заблокувати OkHttp-потік. На практиці
            // getIdToken(false) майже миттєвий бо повертає кеш. Якщо
            // токен прострочився — Firebase зробить внутрішній HTTP
            // запит, що в принципі може дати таймаут. Якщо побачимо
            // проблеми в продакшні — переробимо на Authenticator або
            // synchronous DataStore-only read.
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
    ): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL + "/")
        .client(okHttpClient)
        .addConverterFactory(
            json.asConverterFactory("application/json".toMediaType())
        )
        .build()

    @Provides
    @Singleton
    fun provideCineOptApi(retrofit: Retrofit): CineOptApi =
        retrofit.create(CineOptApi::class.java)

    // Repositories
    @Provides
    @Singleton
    fun provideAuthRepository(
        tokenDataStore: TokenDataStore
    ): AuthRepository = AuthRepository(tokenDataStore)

    @Provides
    @Singleton
    fun provideMovieRepository(api: CineOptApi): MovieRepository =
        MovieRepository(api)

    @Provides
    @Singleton
    fun provideRatingRepository(api: CineOptApi): RatingRepository =
        RatingRepository(api)

    @Provides
    @Singleton
    fun provideRecommendationRepository(api: CineOptApi): RecommendationRepository =
        RecommendationRepository(api)

    @Provides
    @Singleton
    fun provideSessionRepository(api: CineOptApi): SessionRepository =
        SessionRepository(api)

    @Provides
    @Singleton
    fun provideUserRepository(api: CineOptApi): UserRepository =
        UserRepository(api)

    // Phase 2
    @Provides
    @Singleton
    fun provideMovieStatusRepository(api: CineOptApi): MovieStatusRepository =
        MovieStatusRepository(api)
}
