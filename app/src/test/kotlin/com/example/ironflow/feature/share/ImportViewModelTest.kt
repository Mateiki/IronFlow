package com.example.ironflow.feature.share

import androidx.lifecycle.SavedStateHandle
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.SetGroup
import com.example.ironflow.domain.sharecode.ShareCodeCodec
import com.example.ironflow.domain.sharecode.ShareCodeSamples
import com.example.ironflow.testing.FakeNameResolver
import com.example.ironflow.testing.FakeRoutineShareRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ImportViewModelTest {
  @get:Rule val mainDispatcherRule = MainDispatcherRule()

  private val repository = FakeRoutineShareRepository()
  private val inbox = SharedTextInbox()
  private val savedState = SavedStateHandle()
  private val code = ShareCodeCodec.encode(ShareCodeSamples.plan)

  private fun TestScope.createViewModel(): ImportViewModel {
    val viewModel = ImportViewModel(savedState, repository, FakeNameResolver, FakeUserPreferencesRepository(), inbox)
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
    return viewModel
  }

  private val ImportViewModel.status
    get() = uiState.value.status

  @Test
  fun startsEmpty_andImportDoesNothing() = runTest {
    val viewModel = createViewModel()
    assertEquals(ImportStatus.Empty, viewModel.status)
    assertFalse(viewModel.uiState.value.canImport)

    var imported: Long? = null
    viewModel.import { imported = it }
    assertNull(imported)
    assertTrue(repository.imported.isEmpty())
  }

  @Test
  fun validCode_showsThePreviewWithNamesTargetsAndNewExercises() = runTest {
    val viewModel = createViewModel()
    viewModel.onTextChange("Divisão do IronFlow: Push Pull Legs\n\n$code")

    val ready = viewModel.status as ImportStatus.Ready
    assertEquals("Push Pull Legs", ready.name)
    assertEquals(listOf("Treino A", "Treino B"), ready.days.map { it.name })
    assertEquals(listOf("builtin_1", "Crucifixo na polia alta"), ready.days[0].exercises.map { it.name })
    assertEquals(
      ExerciseTarget(listOf(SetGroup(1, 12, 12, 30_000, isWarmup = true), SetGroup(3, 8, 8, 60_000))),
      ready.days[0].exercises[0].target,
    )
    // Usado em dois dias, entra na biblioteca uma vez.
    assertEquals(listOf("Crucifixo na polia alta"), ready.newExercises)
    assertTrue(viewModel.uiState.value.canImport)
  }

  @Test
  fun customExerciseThatAlreadyExists_isNotListedAsNew() = runTest {
    repository.existingCustomNames = setOf("Crucifixo na polia alta")
    val viewModel = createViewModel()
    viewModel.onTextChange(code)
    assertEquals(emptyList<String>(), (viewModel.status as ImportStatus.Ready).newExercises)
  }

  @Test
  fun badTexts_showTheMatchingError() = runTest {
    val viewModel = createViewModel()
    viewModel.onTextChange("bora treinar")
    assertEquals(ImportStatus.Error(ImportError.NO_CODE), viewModel.status)
    viewModel.onTextChange(code.dropLast(4))
    assertEquals(ImportStatus.Error(ImportError.INVALID), viewModel.status)
    viewModel.onTextChange("IF2-AAAA")
    assertEquals(ImportStatus.Error(ImportError.NEWER_VERSION), viewModel.status)
    assertFalse(viewModel.uiState.value.canImport)
    viewModel.onTextChange("  ")
    assertEquals(ImportStatus.Empty, viewModel.status)
  }

  @Test
  fun builtinThisAppDoesNotHave_asksToUpdate() = runTest {
    repository.unknownBuiltinIds = setOf(45)
    val viewModel = createViewModel()
    viewModel.onTextChange(code)
    assertEquals(ImportStatus.Error(ImportError.UNKNOWN_EXERCISE), viewModel.status)
  }

  @Test
  fun import_createsTheSplitAndReturnsItsId() = runTest {
    val viewModel = createViewModel()
    viewModel.onTextChange(code)

    var imported: Long? = null
    viewModel.import { imported = it }

    assertEquals(100L, imported)
    assertEquals(listOf(ShareCodeSamples.plan), repository.imported)
    assertFalse(viewModel.uiState.value.isImporting)
  }

  @Test
  fun sharedText_fillsTheFieldOnce() = runTest {
    inbox.put("Olha esse treino: $code")
    val viewModel = createViewModel()

    assertEquals("Olha esse treino: $code", viewModel.uiState.value.text)
    assertTrue(viewModel.status is ImportStatus.Ready)
    assertNull(inbox.pending.value)
  }

  @Test
  fun text_isKeptInTheSavedState() = runTest {
    val viewModel = createViewModel()
    viewModel.onTextChange(code)
    assertEquals(code, savedState.get<String>("text"))
  }
}
