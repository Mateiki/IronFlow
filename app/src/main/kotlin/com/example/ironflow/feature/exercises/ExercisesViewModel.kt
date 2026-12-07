package com.example.ironflow.feature.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ironflow.core.data.ExerciseNameResolver
import com.example.ironflow.core.data.ExerciseRepository
import com.example.ironflow.core.data.RoutineRepository
import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.MuscleGroup
import com.example.ironflow.core.util.normalizedForSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.Collator
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ExercisesViewModel
@Inject
constructor(
  private val exerciseRepository: ExerciseRepository,
  private val routineRepository: RoutineRepository,
  private val nameResolver: ExerciseNameResolver,
) : ViewModel() {
  private val query = MutableStateFlow("")
  private val muscleFilter = MutableStateFlow<MuscleGroup?>(null)

  val uiState: StateFlow<ExercisesUiState> =
    combine(exerciseRepository.observeExercises(), query, muscleFilter) { exercises, query, filter ->
        val collator = Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }
        val items =
          exercises.map {
            ExerciseItem(
              id = it.id,
              name = nameResolver.nameOf(it),
              muscleGroup = it.muscleGroup,
              equipment = it.equipment,
              isCustom = it.isCustom,
            )
          }
        val normalizedQuery = query.normalizedForSearch()
        ExercisesUiState.Success(
          exercises =
            items
              .filter { filter == null || it.muscleGroup == filter }
              .filter { normalizedQuery.isEmpty() || it.name.normalizedForSearch().contains(normalizedQuery) }
              .sortedWith { a, b -> collator.compare(a.name, b.name) },
          muscleGroups = items.map { it.muscleGroup }.distinct().sorted(),
          muscleFilter = filter,
          query = query,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExercisesUiState.Loading)

  fun onQueryChange(value: String) {
    query.value = value
  }

  /** Filtra por grupo muscular; nulo mostra todos. */
  fun onMuscleFilterChange(group: MuscleGroup?) {
    muscleFilter.value = group
  }

  /** Cria um exercício personalizado e chama [onCreated] com o ID. */
  fun createExercise(
    name: String,
    muscleGroup: MuscleGroup,
    equipment: Equipment,
    onCreated: (Long) -> Unit = {},
  ) {
    if (name.isBlank()) return
    viewModelScope.launch {
      onCreated(exerciseRepository.createCustomExercise(name, muscleGroup, equipment))
    }
  }

  fun updateExercise(id: Long, name: String, muscleGroup: MuscleGroup, equipment: Equipment) {
    if (name.isBlank()) return
    viewModelScope.launch { exerciseRepository.updateCustomExercise(id, name, muscleGroup, equipment) }
  }

  fun archiveExercise(id: Long) {
    viewModelScope.launch { exerciseRepository.archiveExercise(id) }
  }

  private var addToDayJob: Job? = null

  /**
   * Adiciona o exercício ao dia da rotina e chama [onDone] (mesmo se o dia já não existir).
   * Toques repetidos enquanto a primeira inclusão roda são ignorados.
   */
  fun addToDay(dayId: Long, exerciseId: Long, onDone: () -> Unit) {
    if (addToDayJob?.isActive == true) return
    addToDayJob = viewModelScope.launch {
      routineRepository.addExercise(dayId, exerciseId)
      onDone()
    }
  }
}
