package com.example.ironflow.feature.settings

import com.example.ironflow.core.model.ThemeMode
import com.example.ironflow.core.util.WeightUnit

sealed interface SettingsUiState {
  data object Loading : SettingsUiState

  data class Success(val weightUnit: WeightUnit, val themeMode: ThemeMode) : SettingsUiState
}
