package com.example.ironflow.feature.settings

import com.example.ironflow.core.model.ProgressionMode
import com.example.ironflow.core.model.ProgressionPlan
import com.example.ironflow.testing.FakeRoutineRepository
import com.example.ironflow.testing.FakeUserPreferencesRepository
import com.example.ironflow.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
  @get:Rule val mainDispatcherRule = MainDispatcherRule()

  private val preferences = FakeUserPreferencesRepository()
  private val routines = FakeRoutineRepository()

  private fun TestScope.createViewModel(): SettingsViewModel {
    val viewModel = SettingsViewModel(preferences, routines)
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
    return viewModel
  }

  private val SettingsViewModel.success
    get() = uiState.value as SettingsUiState.Success

  @Test
  fun progressionStartsOffInNormal() = runTest {
    val viewModel = createViewModel()
    assertFalse(viewModel.success.progressionEnabled)
    assertEquals(ProgressionMode.NORMAL, viewModel.success.progressionMode)
  }

  @Test
  fun turningOn_restartsTheCountOnce() = runTest {
    val viewModel = createViewModel()

    viewModel.setProgressionEnabled(true)
    assertTrue(viewModel.success.progressionEnabled)
    assertEquals(1, routines.restartProgressionCountsCalls)

    // Já ligada: nada recomeça. Desligar também não mexe na contagem.
    viewModel.setProgressionEnabled(true)
    viewModel.setProgressionEnabled(false)
    assertEquals(1, routines.restartProgressionCountsCalls)
    assertFalse(viewModel.success.progressionEnabled)
  }

  @Test
  fun modeChange_isSaved() = runTest {
    val viewModel = createViewModel()
    viewModel.setProgressionMode(ProgressionMode.INTENSE)
    assertEquals(ProgressionMode.INTENSE, viewModel.success.progressionMode)
  }

  @Test
  fun customPlan_isSavedAndDrivesTheCustomMode() = runTest {
    val viewModel = createViewModel()
    assertEquals(ProgressionPlan.NORMAL, viewModel.success.customProgression)

    viewModel.setProgressionMode(ProgressionMode.CUSTOM)
    viewModel.setCustomProgression(workoutsPerStep = 4, repStepsPerCycle = 3)

    assertEquals(ProgressionPlan(4, 3), viewModel.success.customProgression)
    assertEquals(ProgressionPlan(4, 3), viewModel.success.progressionPlan)
    // Fora do intervalo: ignorado.
    viewModel.setCustomProgression(workoutsPerStep = 0, repStepsPerCycle = 3)
    assertEquals(ProgressionPlan(4, 3), viewModel.success.customProgression)
  }

  @Test
  fun fixedModes_ignoreTheCustomPlan() = runTest {
    val viewModel = createViewModel()
    viewModel.setCustomProgression(workoutsPerStep = 6, repStepsPerCycle = 1)
    assertEquals(ProgressionPlan.NORMAL, viewModel.success.progressionPlan)
    viewModel.setProgressionMode(ProgressionMode.INTENSE)
    assertEquals(ProgressionPlan.INTENSE, viewModel.success.progressionPlan)
  }

  @Test
  fun repRange_startsOffAndIsSaved() = runTest {
    val viewModel = createViewModel()
    assertFalse(viewModel.success.repRangeEnabled)
    viewModel.setRepRangeEnabled(true)
    assertTrue(viewModel.success.repRangeEnabled)
  }
}
