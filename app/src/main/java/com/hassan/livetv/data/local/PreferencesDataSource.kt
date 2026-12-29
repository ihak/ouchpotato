package com.hassan.livetv.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "livetv_prefs")

class PreferencesDataSource(private val context: Context) {

    companion object {
        private val KEY_FAVORITES = stringSetPreferencesKey("favorite_channel_ids")
        private val KEY_LAST_CHANNEL_ID = stringPreferencesKey("last_channel_id")
        private val KEY_LAST_WATCHED_AT = longPreferencesKey("last_watched_at")
        private val KEY_LAST_CATEGORY = stringPreferencesKey("last_category")
        private val KEY_AUTO_PLAY = booleanPreferencesKey("auto_play_last_channel")
        private val KEY_AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
    }

    val favoriteIds: Flow<Set<String>> = context.dataStore.data
        .map { it[KEY_FAVORITES] ?: emptySet() }

    val lastChannelId: Flow<String?> = context.dataStore.data
        .map { it[KEY_LAST_CHANNEL_ID] }

    val lastWatchedAt: Flow<Long?> = context.dataStore.data
        .map { it[KEY_LAST_WATCHED_AT] }

    val lastCategory: Flow<String?> = context.dataStore.data
        .map { it[KEY_LAST_CATEGORY] }

    val autoPlayLastChannel: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_AUTO_PLAY] ?: false }

    val autoReconnect: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_AUTO_RECONNECT] ?: true }

    suspend fun addFavorite(channelId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FAVORITES] = (prefs[KEY_FAVORITES] ?: emptySet()) + channelId
        }
    }

    suspend fun removeFavorite(channelId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FAVORITES] = (prefs[KEY_FAVORITES] ?: emptySet()) - channelId
        }
    }

    suspend fun setLastChannel(channelId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_CHANNEL_ID] = channelId
            prefs[KEY_LAST_WATCHED_AT] = System.currentTimeMillis()
        }
    }

    suspend fun setLastCategory(category: String) {
        context.dataStore.edit { it[KEY_LAST_CATEGORY] = category }
    }

    suspend fun setAutoPlay(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_PLAY] = enabled }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_RECONNECT] = enabled }
    }
}
