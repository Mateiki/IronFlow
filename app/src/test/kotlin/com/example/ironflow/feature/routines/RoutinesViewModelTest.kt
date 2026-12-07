package com.example.ironflow.feature.routines

import com.example.ironflow.testing.FakeRoutineRepository
import com.example.ironflow.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoutinesViewModelTest {
  @get:Rule val mainDispatcherRule = MainDispatcherRule()

  private val repository = FakeRoutineRepository()
  // lazy: o viewModelScope precisa ser criado depois do MainDispatcherRule.
  private val viewModel by lazy { RoutinesViewModel(repository) }

  @Test
  fun uiState_startsLoading() {
    assertEquals(RoutinesUiState.Loading, viewModel.uiState.value)
  }

  @Test
  fun createRoutine_addsRoutineWithDayAAndReportsId() = runTest {
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
    var createdId: Long? = null

    viewModel.createRoutine("  ABC  ") { createdId = it }

    val routine = repository.routines.value.single()
    assertEquals(routine.id, createdId)
    assertEquals("ABC", routine.name)
    assertEquals(listOf("A"), routine.days.map { it.name })
    val state = viewModel.uiState.value as RoutinesUiState.Success
    assertEquals(listOf("ABC"), state.routines.map { it.name })
    assertEquals(1, state.routines.single().dayCount)
  }

  @Test
  fun createRoutine_ignoresBlankName() {
    var createdId: Long? = null
    viewModel.createRoutine("   ") { createdId = it }
    assertNull(createdId)
    assertEquals(emptyList<Any>(), repository.routines.value)
  }
}
