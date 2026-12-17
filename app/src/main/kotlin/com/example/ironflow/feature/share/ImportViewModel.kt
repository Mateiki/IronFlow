package com.example.ironflow.feature.share

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ironflow.core.data.ExerciseNameResolver
import com.example.ironflow.core.data.RoutineShareRepository
import com.example.ironflow.core.datastore.UserPreferencesRepository
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.ImportPreview
import com.example.ironflow.domain.sharecode.ShareCodeCodec
import com.example.ironflow.domain.sharecode.ShareCodeError
import com.example.ironflow.domain.sharecode.ShareCodeResult
import com.example.ironflow.domain.sharecode.SharedPlan
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Lê o código colado (ou a mensagem inteira), mostra a prévia e cria a divisão nova. */
@HiltViewModel
class ImportViewModel
@Inject
constructor(
  private val savedStateHandle: SavedStateHandle,
  private val shareRepository: RoutineShareRepository,
  private val nameResolver: ExerciseNameResolver,
  preferencesRepository: UserPreferencesRepository,
  sharedTextInbox: SharedTextInbox,
) : ViewModel() {
  // O texto sobrevive à morte do processo; a leitura é refeita a partir dele.
  private val text: StateFlow<String> = savedStateHandle.getStateFlow(KEY_TEXT, "")
  private val reading = MutableStateFlow(Reading(ImportStatus.Empty, plan = null))
  private val importing = MutableStateFlow(false)

  val uiState: StateFlow<ImportUiState> =
    combine(text, reading, preferencesRepository.preferences, importing) { text, reading, preferences, importing ->
        ImportUiState(
          text = text,
          status = reading.status,
          weightUnit = preferences.weightUnit,
          repRangeEnabled = preferences.repRangeEnabled,
          isImporting = importing,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ImportUiState(text = text.value))

  init {
    // Texto que chegou por "Compartilhar → IronFlow".
    viewModelScope.launch {
      sharedTextInbox.pending.filterNotNull().collect { shared ->
        sharedTextInbox.clear()
        onTextChange(shared)
      }
    }
    viewModelScope.launch { text.collectLatest { reading.value = read(it) } }
  }

  fun onTextChange(value: String) {
    savedStateHandle[KEY_TEXT] = value
  }

  /** Cria a divisão e chama [onImported] com o ID dela, para abrir o editor. */
  fun import(onImported: (Long) -> Unit) {
    val plan = reading.value.plan ?: return
    if (importing.value) return
    importing.value = true
    viewModelScope.launch {
      val routineId = shareRepository.import(plan)
      importing.value = false
      if (routineId != null) {
        onImported(routineId)
      } else {
        reading.value = Reading(ImportStatus.Error(ImportError.UNKNOWN_EXERCISE), plan = null)
      }
    }
  }

  private suspend fun read(value: String): Reading {
    if (value.isBlank()) return Reading(ImportStatus.Empty, plan = null)
    val plan =
      when (val result = ShareCodeCodec.decode(value)) {
        is ShareCodeResult.Failure -> return Reading(ImportStatus.Error(result.error.toImportError()), plan = null)
        is ShareCodeResult.Success -> result.plan
      }
    val preview =
      shareRepository.preview(plan) ?: return Reading(ImportStatus.Error(ImportError.UNKNOWN_EXERCISE), plan = null)
    return Reading(preview.toReady(), plan)
  }

  private fun ImportPreview.toReady() =
    ImportStatus.Ready(
      name = name,
      days =
        days.map { day ->
          ImportDayUi(
            name = day.name,
            exercises = day.exercises.map { ImportExerciseUi(nameResolver.nameOf(it.exercise), ExerciseTarget(it.groups)) },
          )
        },
      newExercises = newExercises.map(nameResolver::nameOf),
    )

  /** O que foi lido do texto atual; [plan] só existe quando dá para importar. */
  private data class Reading(val status: ImportStatus, val plan: SharedPlan?)

  private companion object {
    const val KEY_TEXT = "text"
  }
}

private fun ShareCodeError.toImportError(): ImportError =
  when (this) {
    ShareCodeError.NOT_FOUND -> ImportError.NO_CODE
    ShareCodeError.INVALID -> ImportError.INVALID
    ShareCodeError.NEWER_VERSION -> ImportError.NEWER_VERSION
  }
