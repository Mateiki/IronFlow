package com.example.ironflow.feature.settings

import com.example.ironflow.core.model.ProgressionMode
import com.example.ironflow.core.model.ProgressionPlan
import com.example.ironflow.core.model.ThemeMode
import com.example.ironflow.core.util.WeightUnit

sealed interface SettingsUiState {
  data object Loading : SettingsUiState

  data class Success(
    val weightUnit: WeightUnit,
    val themeMode: ThemeMode,
    val progressionEnabled: Boolean = false,
    val progressionMode: ProgressionMode = ProgressionMode.NORMAL,
    val customProgression: ProgressionPlan = ProgressionPlan.CUSTOM_DEFAULT,
    val repRangeEnabled: Boolean = false,
  ) : SettingsUiState {
    /** Ritmo do modo escolhido, para descrever em números. */
    val progressionPlan: ProgressionPlan
      get() = progressionMode.planOrNull() ?: customProgression
  }
}
