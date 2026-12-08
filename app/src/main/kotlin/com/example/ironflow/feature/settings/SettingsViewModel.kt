package com.example.ironflow.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ironflow.core.datastore.UserPreferencesRepository
import com.example.ironflow.core.model.ThemeMode
import com.example.ironflow.core.util.WeightUnit
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel
@Inject
constructor(private val preferencesRepository: UserPreferencesRepository) : ViewModel() {
  val uiState: StateFlow<SettingsUiState> =
    preferencesRepository.preferences
      .map<_, SettingsUiState> { SettingsUiState.Success(it.weightUnit, it.themeMode) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState.Loading)

  fun setWeightUnit(unit: WeightUnit) {
    viewModelScope.launch { preferencesRepository.setWeightUnit(unit) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
  }
}
