package com.example.ironflow.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.ironflow.core.model.ThemeMode
import com.example.ironflow.core.model.UserPreferences
import com.example.ironflow.core.util.WeightUnit
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface UserPreferencesRepository {
  val preferences: Flow<UserPreferences>

  suspend fun setWeightUnit(unit: WeightUnit)

  suspend fun setThemeMode(mode: ThemeMode)
}

class DefaultUserPreferencesRepository
@Inject
constructor(private val dataStore: DataStore<Preferences>) : UserPreferencesRepository {
  override val preferences: Flow<UserPreferences> =
    dataStore.data.map { prefs ->
      UserPreferences(
        weightUnit =
          prefs[WeightUnitKey]?.let { stored -> WeightUnit.entries.firstOrNull { it.name == stored } }
            ?: WeightUnit.defaultFor(Locale.getDefault()),
        themeMode =
          prefs[ThemeModeKey]?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
            ?: ThemeMode.SYSTEM,
      )
    }

  override suspend fun setWeightUnit(unit: WeightUnit) {
    dataStore.edit { it[WeightUnitKey] = unit.name }
  }

  override suspend fun setThemeMode(mode: ThemeMode) {
    dataStore.edit { it[ThemeModeKey] = mode.name }
  }

  private companion object {
    val WeightUnitKey = stringPreferencesKey("weight_unit")
    val ThemeModeKey = stringPreferencesKey("theme_mode")
  }
}
