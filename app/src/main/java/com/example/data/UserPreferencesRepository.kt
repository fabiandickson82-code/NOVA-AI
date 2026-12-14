package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "nova_workspace_prefs")

data class UserPreferences(
    val voiceLocale: String = "en-US",
    val customSearchUrl: String = "",
    val includeMemoryInChat: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val VOICE_LOCALE = stringPreferencesKey("voice_locale")
        val CUSTOM_SEARCH_URL = stringPreferencesKey("custom_search_url")
        val INCLUDE_MEMORY = booleanPreferencesKey("include_memory_in_chat")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            voiceLocale = prefs[Keys.VOICE_LOCALE] ?: "en-US",
            customSearchUrl = prefs[Keys.CUSTOM_SEARCH_URL] ?: "",
            includeMemoryInChat = prefs[Keys.INCLUDE_MEMORY] ?: true
        )
    }

    suspend fun setVoiceLocale(locale: String) {
        context.dataStore.edit { it[Keys.VOICE_LOCALE] = locale }
    }

    suspend fun setCustomSearchUrl(url: String) {
        context.dataStore.edit { it[Keys.CUSTOM_SEARCH_URL] = url.trim() }
    }

    suspend fun setIncludeMemoryInChat(enabled: Boolean) {
        context.dataStore.edit { it[Keys.INCLUDE_MEMORY] = enabled }
    }
}
