package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nimbaPrefs: DataStore<Preferences> by preferencesDataStore(name = "nimba_stockpro_prefs")

class PreferencesStore(private val context: Context) {
    private val keyAutoLogoutMinutes = intPreferencesKey("auto_logout_minutes")
    private val keyLastBoutique = stringPreferencesKey("last_boutique_filter")

    val autoLogoutMinutes: Flow<Int> = context.nimbaPrefs.data.map { prefs ->
        prefs[keyAutoLogoutMinutes] ?: 15
    }

    val lastBoutiqueFilter: Flow<String> = context.nimbaPrefs.data.map { prefs ->
        prefs[keyLastBoutique] ?: BoutiqueFilter.ALL.code
    }

    suspend fun setAutoLogoutMinutes(minutes: Int) {
        context.nimbaPrefs.edit { it[keyAutoLogoutMinutes] = minutes }
    }

    suspend fun setLastBoutiqueFilter(code: String) {
        context.nimbaPrefs.edit { it[keyLastBoutique] = code }
    }
}
