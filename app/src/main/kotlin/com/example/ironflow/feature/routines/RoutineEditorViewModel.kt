package com.example.ironflow.feature.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ironflow.core.data.ExerciseNameResolver
import com.example.ironflow.core.data.RoutineRepository
import com.example.ironflow.core.data.RoutineShareRepository
import com.example.ironflow.core.datastore.UserPreferencesRepository
import com.example.ironflow.core.model.DayProgression
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.domain.progression.LoadProgression
import com.example.ironflow.domain.progression.ProgressionStep
import com.example.ironflow.domain.progression.SetGroupKey
import com.example.ironflow.domain.sharecode.ShareCodeCodec
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
  private val shareRepository: RoutineShareRepository,
  preferencesRepository: UserPreferencesRepository,
) : ViewModel() {
  @AssistedFactory
  interface Factory {
    fun create(routineId: Long): RoutineEditorViewModel
  }

  /** Dias abertos na tela. `null` até o usuário mexer: aí só o primeiro dia aparece aberto. */
  private val expandedDayIds = MutableStateFlow<Set<Long>?>(null)

  private val mutableShareCode = MutableStateFlow<String?>(null)

  /** Código de compartilhamento da divisão, enquanto o diálogo de compartilhar está aberto. */
  val shareCode: StateFlow<String?> = mutableShareCode.asStateFlow()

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
                val progress =
                  if (preferences.progressionEnabled) {
                    LoadProgression.status(preferences.progressionPlan, day.completedWorkouts, day.progression)
                  } else {
                    null
                  }
                val weightStepDue = progress?.isDue == true && progress.nextStep == ProgressionStep.WEIGHT
                DayUi(
                  id = day.id,
                  name = day.name,
                  exercises =
                    day.exercises.map {
                      RoutineExerciseUi(
                        id = it.id,
                        name = nameResolver.nameOf(it.exercise),
                        target = it.target,
                        suggestedWeights =
                          if (weightStepDue) {
                            it.target.groups.map { group ->
                              if (group.isWarmup) null else group.weightGrams?.let(LoadProgression::suggestedWeight)
                            }
                          } else {
                            emptyList()
                          },
                      )
                    },
                  isExpanded = day.id in expanded,
                  progress = progress,
                )
              },
            weightUnit = preferences.weightUnit,
            repRangeEnabled = preferences.repRangeEnabled,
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

  /**
   * Aplica o passo de progressão pendente do dia em todos os exercícios dele. No passo de carga,
   * [weights] traz a carga que o usuário confirmou para cada grupo de séries (nulo = sem carga).
   */
  fun applyProgression(dayId: Long, weights: Map<SetGroupKey, Int?> = emptyMap()) {
    val day = currentDays.firstOrNull { it.id == dayId } ?: return
    val status = day.progress?.takeIf { day.isProgressionDue } ?: return
    val targets =
      LoadProgression.applyToTargets(status, day.exercises.associate { it.id to it.target }, weights)
    val repSteps =
      LoadProgression.stateAfterApplying(status.nextStep, DayProgression(repSteps = status.repSteps), 0).repSteps
    viewModelScope.launch { routineRepository.applyProgressionStep(dayId, targets, repSteps) }
  }

  /** Gera o código da divisão (CLAUDE.md §7) e abre o diálogo de compartilhar. */
  fun share() {
    viewModelScope.launch { mutableShareCode.value = shareRepository.sharedPlan(routineId)?.let(ShareCodeCodec::encode) }
  }

  fun dismissShare() {
    mutableShareCode.value = null
  }

  /** Pula o passo pendente: a contagem recomeça e o mesmo passo volta depois. */
  fun skipProgression(dayId: Long) {
    viewModelScope.launch { routineRepository.skipProgressionStep(dayId) }
  }

  private fun expandedIdsOnScreen(): Set<Long> =
    currentDays.filter { it.isExpanded }.mapTo(mutableSetOf()) { it.id }
}
