package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.PlaybackRepeatMode
import com.example.data.model.SortOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) {
    DARK("Gelap (Emerald)"),
    LIGHT("Terang (Alabaster)"),
    SYSTEM("Ikuti Sistem")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val sortOrder: SortOrder = SortOrder.TITLE_ASC,
    val showVisualizer: Boolean = true,
    val compactMode: Boolean = false,
    val autoPlayNext: Boolean = true,
    val shuffleEnabled: Boolean = false,
    val repeatMode: PlaybackRepeatMode = PlaybackRepeatMode.ALL,
    val playerVolume: Float = 0.9f,
    val lastTrackId: Long = -1L,
    val isCatalogSeeded: Boolean = false
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sholawat_prefs")

class AppPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val SHOW_VISUALIZER = booleanPreferencesKey("show_visualizer")
        val COMPACT_MODE = booleanPreferencesKey("compact_mode")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val PLAYER_VOLUME = floatPreferencesKey("player_volume")
        val LAST_TRACK_ID = longPreferencesKey("last_track_id")
        val CATALOG_SEEDED = booleanPreferencesKey("catalog_seeded")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.DARK,
            sortOrder = prefs[Keys.SORT_ORDER]?.let { name ->
                SortOrder.entries.firstOrNull { it.name == name }
            } ?: SortOrder.TITLE_ASC,
            showVisualizer = prefs[Keys.SHOW_VISUALIZER] ?: true,
            compactMode = prefs[Keys.COMPACT_MODE] ?: false,
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            repeatMode = prefs[Keys.REPEAT_MODE]?.let { name ->
                PlaybackRepeatMode.entries.firstOrNull { it.name == name }
            } ?: PlaybackRepeatMode.ALL,
            playerVolume = prefs[Keys.PLAYER_VOLUME] ?: 0.9f,
            lastTrackId = prefs[Keys.LAST_TRACK_ID] ?: -1L,
            isCatalogSeeded = prefs[Keys.CATALOG_SEEDED] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.dataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun setShowVisualizer(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_VISUALIZER] = enabled }
    }

    suspend fun setCompactMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COMPACT_MODE] = enabled }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setRepeatMode(mode: PlaybackRepeatMode) {
        context.dataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
    }

    suspend fun setPlayerVolume(volume: Float) {
        context.dataStore.edit { it[Keys.PLAYER_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setLastTrackId(id: Long) {
        context.dataStore.edit { it[Keys.LAST_TRACK_ID] = id }
    }

    suspend fun markCatalogSeeded() {
        context.dataStore.edit { it[Keys.CATALOG_SEEDED] = true }
    }
}
