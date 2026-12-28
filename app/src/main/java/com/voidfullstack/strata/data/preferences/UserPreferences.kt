package com.voidfullstack.strata.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.strataDataStore: DataStore<Preferences> by preferencesDataStore(name = "strata_prefs")

enum class BoardViewMode { BOARD, LIST }
enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class UserSettings(
    val selectedProjectId: Long = -1L,
    val boardViewMode: BoardViewMode = BoardViewMode.BOARD,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dailyDigestEnabled: Boolean = false,
    val digestHour: Int = 9,
    val digestMinute: Int = 0
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val SELECTED_PROJECT_ID = longPreferencesKey("selected_project_id")
        val BOARD_VIEW_MODE = stringPreferencesKey("board_view_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DAILY_DIGEST_ENABLED = booleanPreferencesKey("daily_digest_enabled")
        val DIGEST_HOUR = intPreferencesKey("digest_hour")
        val DIGEST_MINUTE = intPreferencesKey("digest_minute")
    }

    val settingsFlow: Flow<UserSettings> = context.strataDataStore.data.map { prefs ->
        UserSettings(
            selectedProjectId = prefs[Keys.SELECTED_PROJECT_ID] ?: -1L,
            boardViewMode = runCatching {
                BoardViewMode.valueOf(prefs[Keys.BOARD_VIEW_MODE] ?: BoardViewMode.BOARD.name)
            }.getOrDefault(BoardViewMode.BOARD),
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            dailyDigestEnabled = prefs[Keys.DAILY_DIGEST_ENABLED] ?: false,
            digestHour = prefs[Keys.DIGEST_HOUR] ?: 9,
            digestMinute = prefs[Keys.DIGEST_MINUTE] ?: 0
        )
    }

    suspend fun setSelectedProjectId(projectId: Long) {
        context.strataDataStore.edit { it[Keys.SELECTED_PROJECT_ID] = projectId }
    }

    suspend fun setBoardViewMode(mode: BoardViewMode) {
        context.strataDataStore.edit { it[Keys.BOARD_VIEW_MODE] = mode.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.strataDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDailyDigest(enabled: Boolean, hour: Int = 9, minute: Int = 0) {
        context.strataDataStore.edit {
            it[Keys.DAILY_DIGEST_ENABLED] = enabled
            it[Keys.DIGEST_HOUR] = hour
            it[Keys.DIGEST_MINUTE] = minute
        }
    }
}
