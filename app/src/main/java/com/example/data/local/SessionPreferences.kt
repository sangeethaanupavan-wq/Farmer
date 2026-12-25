package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "farmdirect_session")

class SessionPreferences(private val context: Context) {
    companion object {
        private val KEY_USER_ID = longPreferencesKey("active_user_id")
        private val KEY_FARMER_LANG = stringPreferencesKey("farmer_language")
        private val KEY_LAST_MARKET_SYNC = longPreferencesKey("last_market_sync_millis")
    }

    val activeUserIdFlow: Flow<Long?> = context.dataStore.data.map { prefs ->
        val id = prefs[KEY_USER_ID] ?: -1L
        if (id > 0L) id else null
    }

    val farmerLanguageFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_FARMER_LANG] ?: "en"
    }

    val lastMarketSyncFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_MARKET_SYNC] ?: 0L
    }

    suspend fun setActiveUser(userId: Long?) {
        context.dataStore.edit { prefs ->
            if (userId != null && userId > 0L) {
                prefs[KEY_USER_ID] = userId
            } else {
                prefs.remove(KEY_USER_ID)
            }
        }
    }

    suspend fun setFarmerLanguage(lang: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FARMER_LANG] = if (lang == "kn") "kn" else "en"
        }
    }

    suspend fun setLastMarketSync(millis: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_MARKET_SYNC] = millis
        }
    }
}
