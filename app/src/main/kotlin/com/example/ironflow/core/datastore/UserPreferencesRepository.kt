package com.example.ironflow.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.ironflow.core.model.ProgressionMode
import com.example.ironflow.core.model.ProgressionPlan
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

  suspend fun setProgressionEnabled(enabled: Boolean)

  suspend fun setProgressionMode(mode: ProgressionMode)

  suspend fun setCustomProgression(plan: ProgressionPlan)

  suspend fun setRepRangeEnabled(enabled: Boolean)
}

class DefaultUserPreferencesRepository
@Inject
constructor(private val dataStore: DataStore<Preferences>) : UserPreferencesRepository {
  override val preferences: Flow<UserPreferences> =
    dataStore.data.map { prefs ->
      val customDefault = ProgressionPlan.CUSTOM_DEFAULT
      UserPreferences(
        weightUnit =
          prefs[WeightUnitKey]?.let { stored -> WeightUnit.entries.firstOrNull { it.name == stored } }
            ?: WeightUnit.defaultFor(Locale.getDefault()),
        themeMode =
          prefs[ThemeModeKey]?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
            ?: ThemeMode.SYSTEM,
        progressionEnabled = prefs[ProgressionEnabledKey] ?: false,
        progressionMode =
          prefs[ProgressionModeKey]?.let { stored -> ProgressionMode.entries.firstOrNull { it.name == stored } }
            ?: ProgressionMode.NORMAL,
        // Valores fora do intervalo (gravados por uma versão futura, por exemplo) voltam ao padrão.
        customProgression =
          ProgressionPlan(
            workoutsPerStep =
              prefs[CustomWorkoutsPerStepKey]?.takeIf { it in ProgressionPlan.WORKOUTS_RANGE }
                ?: customDefault.workoutsPerStep,
            repStepsPerCycle =
              prefs[CustomRepStepsPerCycleKey]?.takeIf { it in ProgressionPlan.REP_STEPS_RANGE }
                ?: customDefault.repStepsPerCycle,
          ),
        repRangeEnabled = prefs[RepRangeEnabledKey] ?: false,
      )
    }

  override suspend fun setWeightUnit(unit: WeightUnit) {
    dataStore.edit { it[WeightUnitKey] = unit.name }
  }

  override suspend fun setThemeMode(mode: ThemeMode) {
    dataStore.edit { it[ThemeModeKey] = mode.name }
  }

  override suspend fun setProgressionEnabled(enabled: Boolean) {
    dataStore.edit { it[ProgressionEnabledKey] = enabled }
  }

  override suspend fun setProgressionMode(mode: ProgressionMode) {
    dataStore.edit { it[ProgressionModeKey] = mode.name }
  }

  override suspend fun setCustomProgression(plan: ProgressionPlan) {
    dataStore.edit {
      it[CustomWorkoutsPerStepKey] = plan.workoutsPerStep
      it[CustomRepStepsPerCycleKey] = plan.repStepsPerCycle
    }
  }

  override suspend fun setRepRangeEnabled(enabled: Boolean) {
    dataStore.edit { it[RepRangeEnabledKey] = enabled }
  }

  private companion object {
    val WeightUnitKey = stringPreferencesKey("weight_unit")
    val ThemeModeKey = stringPreferencesKey("theme_mode")
    val ProgressionEnabledKey = booleanPreferencesKey("progression_enabled")
    val ProgressionModeKey = stringPreferencesKey("progression_mode")
    val CustomWorkoutsPerStepKey = intPreferencesKey("progression_custom_workouts_per_step")
    val CustomRepStepsPerCycleKey = intPreferencesKey("progression_custom_rep_steps_per_cycle")
    val RepRangeEnabledKey = booleanPreferencesKey("rep_range_enabled")
  }
}
