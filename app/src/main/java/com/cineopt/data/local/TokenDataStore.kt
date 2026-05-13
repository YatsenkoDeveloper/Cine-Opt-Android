package com.cineopt.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "auth_prefs")

@Singleton
class TokenDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val KEY_ID_TOKEN   = stringPreferencesKey("id_token")
        private val KEY_USER_ID    = stringPreferencesKey("user_id")
        private val KEY_SHARE_CODE = stringPreferencesKey("share_code")
    }

    val idTokenFlow: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[KEY_ID_TOKEN] }

    val userIdFlow: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[KEY_USER_ID] }

    suspend fun saveToken(idToken: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ID_TOKEN] = idToken
        }
    }

    suspend fun saveUserId(userId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_USER_ID] = userId
        }
    }

    suspend fun saveShareCode(shareCode: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHARE_CODE] = shareCode
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { prefs -> prefs.clear() }
    }

    // Блокуючий виклик для OkHttp interceptor
    // (виконується в IO потоці interceptor-а, тому runBlocking тут безпечний)
    fun getTokenBlocking(): String? = runBlocking {
        context.dataStore.data.first()[KEY_ID_TOKEN]
    }

    suspend fun getToken(): String? =
        context.dataStore.data.first()[KEY_ID_TOKEN]

    suspend fun getShareCode(): String? =
        context.dataStore.data.first()[KEY_SHARE_CODE]
}
