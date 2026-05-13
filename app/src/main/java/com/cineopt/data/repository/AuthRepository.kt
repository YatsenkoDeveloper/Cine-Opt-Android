package com.cineopt.data.repository

import com.cineopt.data.local.TokenDataStore
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

sealed class AuthState {
    object Loading         : AuthState()
    data class Authenticated(val user: FirebaseUser) : AuthState()
    object Unauthenticated : AuthState()
}

@Singleton
class AuthRepository @Inject constructor(
    private val tokenDataStore: TokenDataStore
) {
    private val auth = FirebaseAuth.getInstance()

    val currentUser: FirebaseUser? get() = auth.currentUser

    val isAuthenticated: Boolean get() = auth.currentUser != null

    // Вхід через Google
    suspend fun signInWithGoogle(idToken: String): Result<FirebaseUser> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val user = result.user ?: throw Exception("Firebase user is null")

            // Отримуємо свіжий ID токен і зберігаємо локально
            refreshAndSaveToken()

            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Оновлення токена (Firebase токени живуть 1 годину)
    suspend fun refreshAndSaveToken() {
        try {
            val user = auth.currentUser ?: return
            // forceRefresh = false — використовує кешований якщо не прострочений
            val tokenResult = user.getIdToken(false).await()
            tokenResult.token?.let { token ->
                tokenDataStore.saveToken(token)
            }
        } catch (e: Exception) {
            // Якщо не вдалось оновити — примусово оновлюємо
            try {
                val tokenResult = auth.currentUser?.getIdToken(true)?.await()
                tokenResult?.token?.let { tokenDataStore.saveToken(it) }
            } catch (_: Exception) {}
        }
    }

    suspend fun signOut() {
        auth.signOut()
        tokenDataStore.clearAll()
    }

    suspend fun getValidToken(): String? {
        return try {
            val result = auth.currentUser?.getIdToken(false)?.await()
            result?.token?.also { tokenDataStore.saveToken(it) }
        } catch (e: Exception) {
            null
        }
    }
}
