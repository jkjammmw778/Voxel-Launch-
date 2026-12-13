package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "launcher_prefs")

data class UserPreferencesState(
    val activeInstanceId: Long = 1L,
    val activeAccountId: Long = 1L,
    val darkTheme: Boolean = true,
    val showSnapshots: Boolean = false,
    val defaultRamMb: Int = 2048
)

class LauncherPreferences(private val context: Context) {
    private object Keys {
        val ACTIVE_INSTANCE_ID = longPreferencesKey("active_instance_id")
        val ACTIVE_ACCOUNT_ID = longPreferencesKey("active_account_id")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SHOW_SNAPSHOTS = booleanPreferencesKey("show_snapshots")
        val DEFAULT_RAM_MB = intPreferencesKey("default_ram_mb")
    }

    val preferencesFlow: Flow<UserPreferencesState> = context.dataStore.data.map { prefs ->
        UserPreferencesState(
            activeInstanceId = prefs[Keys.ACTIVE_INSTANCE_ID] ?: 1L,
            activeAccountId = prefs[Keys.ACTIVE_ACCOUNT_ID] ?: 1L,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            showSnapshots = prefs[Keys.SHOW_SNAPSHOTS] ?: false,
            defaultRamMb = prefs[Keys.DEFAULT_RAM_MB] ?: 2048
        )
    }

    suspend fun setActiveInstanceId(id: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_INSTANCE_ID] = id }
    }

    suspend fun setActiveAccountId(id: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_ACCOUNT_ID] = id }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setShowSnapshots(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_SNAPSHOTS] = show }
    }

    suspend fun setDefaultRamMb(ramMb: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_RAM_MB] = ramMb }
    }
}
