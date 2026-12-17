package com.example.ironflow.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ironflow.core.data.RoutineRepository
import com.example.ironflow.core.datastore.UserPreferencesRepository
import com.example.ironflow.core.model.ProgressionMode
import com.example.ironflow.core.model.ProgressionPlan
import com.example.ironflow.core.model.ThemeMode
import com.example.ironflow.core.util.WeightUnit
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel
@Inject
constructor(
  private val preferencesRepository: UserPreferencesRepository,
  private val routineRepository: RoutineRepository,
) : ViewModel() {
  val uiState: StateFlow<SettingsUiState> =
    preferencesRepository.preferences
      .map<_, SettingsUiState> {
        SettingsUiState.Success(
          weightUnit = it.weightUnit,
          themeMode = it.themeMode,
          progressionEnabled = it.progressionEnabled,
          progressionMode = it.progressionMode,
          customProgression = it.customProgression,
          repRangeEnabled = it.repRangeEnabled,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState.Loading)

  fun setWeightUnit(unit: WeightUnit) {
    viewModelScope.launch { preferencesRepository.setWeightUnit(unit) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
  }

  /**
   * Ao ligar, a contagem de todos os dias recomeça: treinos registrados antes não viram sugestões
   * de uma vez só.
   */
  fun setProgressionEnabled(enabled: Boolean) {
    viewModelScope.launch {
      val wasEnabled = preferencesRepository.preferences.first().progressionEnabled
      if (enabled && !wasEnabled) routineRepository.restartProgressionCounts()
      preferencesRepository.setProgressionEnabled(enabled)
    }
  }

  fun setProgressionMode(mode: ProgressionMode) {
    viewModelScope.launch { preferencesRepository.setProgressionMode(mode) }
  }

  /** Muda o ritmo da progressão customizada; valores fora do intervalo são ignorados. */
  fun setCustomProgression(workoutsPerStep: Int, repStepsPerCycle: Int) {
    if (workoutsPerStep !in ProgressionPlan.WORKOUTS_RANGE) return
    if (repStepsPerCycle !in ProgressionPlan.REP_STEPS_RANGE) return
    viewModelScope.launch {
      preferencesRepository.setCustomProgression(ProgressionPlan(workoutsPerStep, repStepsPerCycle))
    }
  }

  fun setRepRangeEnabled(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setRepRangeEnabled(enabled) }
  }
}
