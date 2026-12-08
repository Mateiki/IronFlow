package com.example.ironflow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ironflow.core.datastore.UserPreferencesRepository
import com.example.ironflow.core.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MainActivityViewModel @Inject constructor(preferencesRepository: UserPreferencesRepository) :
  ViewModel() {
  val themeMode: StateFlow<ThemeMode> =
    preferencesRepository.preferences
      .map { it.themeMode }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)
}
