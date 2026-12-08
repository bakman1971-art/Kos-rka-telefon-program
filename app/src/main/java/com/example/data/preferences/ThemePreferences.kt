package com.example.data.preferences

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kosarka_prefs")

class ThemePreferences(private val context: Context) {
  private val themeModeKey = stringPreferencesKey("theme_mode")

  val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
    ThemeMode.fromKey(prefs[themeModeKey])
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { prefs ->
      prefs[themeModeKey] = mode.key
    }
    applyThemeMode(mode)
  }

  companion object {
    fun applyThemeMode(mode: ThemeMode) {
      val nightMode = when (mode) {
        ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
        ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
      }
      AppCompatDelegate.setDefaultNightMode(nightMode)
    }
  }
}
