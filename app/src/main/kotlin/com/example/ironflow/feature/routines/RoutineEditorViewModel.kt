package com.example.ironflow.feature.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ironflow.core.data.ExerciseNameResolver
import com.example.ironflow.core.data.RoutineRepository
import com.example.ironflow.core.datastore.UserPreferencesRepository
import com.example.ironflow.core.model.ExerciseTarget
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = RoutineEditorViewModel.Factory::class)
class RoutineEditorViewModel
@AssistedInject
constructor(
  @Assisted private val routineId: Long,
  private val routineRepository: RoutineRepository,
  private val nameResolver: ExerciseNameResolver,
  preferencesRepository: UserPreferencesRepository,
) : ViewModel() {
  @AssistedFactory
  interface Factory {
    fun create(routineId: Long): RoutineEditorViewModel
  }

  private val selectedDayId = MutableStateFlow<Long?>(null)

  val uiState: StateFlow<RoutineEditorUiState> =
    combine(
        routineRepository.observeRoutine(routineId),
        preferencesRepository.preferences,
        selectedDayId,
      ) { routine, preferences, selectedId ->
        if (routine == null) {
          RoutineEditorUiState.NotFound
        } else {
          val days =
            routine.days.map { day ->
              DayUi(
                id = day.id,
                name = day.name,
                exercises =
                  day.exercises.map {
                    RoutineExerciseUi(it.id, nameResolver.nameOf(it.exercise), it.target)
                  },
              )
            }
          RoutineEditorUiState.Success(
            routineName = routine.name,
            days = days,
            selectedDayIndex = days.indexOfFirst { it.id == selectedId }.coerceAtLeast(0),
            weightUnit = preferences.weightUnit,
          )
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RoutineEditorUiState.Loading)

  /** Nome sugerido para o próximo dia (A, B, C…). */
  val nextDayName: String
    get() = suggestedDayName((uiState.value as? RoutineEditorUiState.Success)?.days?.size ?: 0)

  fun selectDay(dayId: Long) {
    selectedDayId.value = dayId
  }

  fun renameRoutine(name: String) {
    if (name.isBlank()) return
    viewModelScope.launch { routineRepository.renameRoutine(routineId, name) }
  }

  /** Apaga a rotina. O estado vira [RoutineEditorUiState.NotFound] e a tela volta. */
  fun deleteRoutine() {
    viewModelScope.launch { routineRepository.deleteRoutine(routineId) }
  }

  fun addDay(name: String) {
    if (name.isBlank()) return
    viewModelScope.launch { selectedDayId.value = routineRepository.addDay(routineId, name) }
  }

  fun renameDay(dayId: Long, name: String) {
    if (name.isBlank()) return
    viewModelScope.launch { routineRepository.renameDay(dayId, name) }
  }

  /** Apaga o dia e seleciona o vizinho anterior (ou o primeiro). */
  fun deleteDay(dayId: Long) {
    val days = (uiState.value as? RoutineEditorUiState.Success)?.days.orEmpty()
    val index = days.indexOfFirst { it.id == dayId }
    selectedDayId.value = days.getOrNull(index - 1)?.id ?: days.getOrNull(index + 1)?.id
    viewModelScope.launch { routineRepository.deleteDay(dayId) }
  }

  fun updateTarget(routineExerciseId: Long, target: ExerciseTarget) {
    viewModelScope.launch { routineRepository.updateTarget(routineExerciseId, target) }
  }

  fun removeExercise(routineExerciseId: Long) {
    viewModelScope.launch { routineRepository.removeExercise(routineExerciseId) }
  }

  fun moveExercise(routineExerciseId: Long, offset: Int) {
    viewModelScope.launch { routineRepository.moveExercise(routineExerciseId, offset) }
  }
}
