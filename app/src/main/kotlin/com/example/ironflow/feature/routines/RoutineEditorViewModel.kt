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
import kotlinx.coroutines.flow.update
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

  /** Dias abertos na tela. `null` até o usuário mexer: aí só o primeiro dia aparece aberto. */
  private val expandedDayIds = MutableStateFlow<Set<Long>?>(null)

  val uiState: StateFlow<RoutineEditorUiState> =
    combine(
        routineRepository.observeRoutine(routineId),
        preferencesRepository.preferences,
        expandedDayIds,
      ) { routine, preferences, expandedIds ->
        if (routine == null) {
          RoutineEditorUiState.NotFound
        } else {
          val expanded = expandedIds ?: setOfNotNull(routine.days.firstOrNull()?.id)
          RoutineEditorUiState.Success(
            routineName = routine.name,
            days =
              routine.days.map { day ->
                DayUi(
                  id = day.id,
                  name = day.name,
                  exercises =
                    day.exercises.map {
                      RoutineExerciseUi(it.id, nameResolver.nameOf(it.exercise), it.target)
                    },
                  isExpanded = day.id in expanded,
                )
              },
            weightUnit = preferences.weightUnit,
          )
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RoutineEditorUiState.Loading)

  private val currentDays: List<DayUi>
    get() = (uiState.value as? RoutineEditorUiState.Success)?.days.orEmpty()

  /** Nome sugerido para o próximo dia (A, B, C…). */
  val nextDayName: String
    get() = suggestedDayName(currentDays.size)

  /** Abre ou fecha a lista de exercícios do dia. */
  fun toggleDay(dayId: Long) {
    expandedDayIds.update { current ->
      val ids = current ?: expandedIdsOnScreen()
      if (dayId in ids) ids - dayId else ids + dayId
    }
  }

  fun renameRoutine(name: String) {
    if (name.isBlank()) return
    viewModelScope.launch { routineRepository.renameRoutine(routineId, name) }
  }

  /** Apaga a divisão. O estado vira [RoutineEditorUiState.NotFound] e a tela volta. */
  fun deleteRoutine() {
    viewModelScope.launch { routineRepository.deleteRoutine(routineId) }
  }

  /** Cria o dia já aberto, para o usuário adicionar exercícios em seguida. */
  fun addDay(name: String) {
    if (name.isBlank()) return
    viewModelScope.launch {
      val dayId = routineRepository.addDay(routineId, name)
      expandedDayIds.update { current -> (current ?: expandedIdsOnScreen()) + dayId }
    }
  }

  fun renameDay(dayId: Long, name: String) {
    if (name.isBlank()) return
    viewModelScope.launch { routineRepository.renameDay(dayId, name) }
  }

  fun deleteDay(dayId: Long) {
    expandedDayIds.update { current -> (current ?: expandedIdsOnScreen()) - dayId }
    viewModelScope.launch { routineRepository.deleteDay(dayId) }
  }

  fun updateTarget(routineExerciseId: Long, target: ExerciseTarget) {
    viewModelScope.launch { routineRepository.updateTarget(routineExerciseId, target) }
  }

  fun removeExercise(routineExerciseId: Long) {
    viewModelScope.launch { routineRepository.removeExercise(routineExerciseId) }
  }

  fun moveExercise(routineExerciseId: Long, toIndex: Int) {
    viewModelScope.launch { routineRepository.moveExercise(routineExerciseId, toIndex) }
  }

  fun moveDay(dayId: Long, toIndex: Int) {
    viewModelScope.launch { routineRepository.moveDay(dayId, toIndex) }
  }

  private fun expandedIdsOnScreen(): Set<Long> =
    currentDays.filter { it.isExpanded }.mapTo(mutableSetOf()) { it.id }
}
