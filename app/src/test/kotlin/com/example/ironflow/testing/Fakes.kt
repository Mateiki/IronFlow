package com.example.ironflow.testing

import com.example.ironflow.core.data.ExerciseNameResolver
import com.example.ironflow.core.data.ExerciseRepository
import com.example.ironflow.core.data.RoutineRepository
import com.example.ironflow.core.data.RoutineShareRepository
import com.example.ironflow.core.data.WorkoutRepository
import com.example.ironflow.core.datastore.UserPreferencesRepository
import com.example.ironflow.core.model.CompletedWorkout
import com.example.ironflow.core.model.DayOption
import com.example.ironflow.core.model.DayProgression
import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.Exercise
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.ImportPreview
import com.example.ironflow.core.model.ImportPreviewDay
import com.example.ironflow.core.model.ImportPreviewExercise
import com.example.ironflow.core.model.MuscleGroup
import com.example.ironflow.core.model.ProgressionMode
import com.example.ironflow.core.model.ProgressionPlan
import com.example.ironflow.core.model.Routine
import com.example.ironflow.core.model.RoutineDay
import com.example.ironflow.core.model.RoutineDayOptions
import com.example.ironflow.core.model.RoutineExercise
import com.example.ironflow.core.model.RoutineSummary
import com.example.ironflow.core.model.ThemeMode
import com.example.ironflow.core.model.UserPreferences
import com.example.ironflow.core.util.TimeProvider
import com.example.ironflow.core.util.WeightUnit
import com.example.ironflow.core.util.WorkoutDates
import com.example.ironflow.domain.sharecode.SharedExerciseRef
import com.example.ironflow.domain.sharecode.SharedPlan
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Nome = nome personalizado ou a própria chave do catálogo (sem string resources). */
val FakeNameResolver = ExerciseNameResolver { it.customName ?: it.builtinKey.orEmpty() }

fun customExercise(id: Long, name: String, group: MuscleGroup = MuscleGroup.CHEST) =
  Exercise(id, builtinKey = null, customName = name, muscleGroup = group, equipment = Equipment.BARBELL)

class FakeExerciseRepository(initial: List<Exercise> = emptyList()) : ExerciseRepository {
  val exercises = MutableStateFlow(initial)
  private var nextId = (initial.maxOfOrNull { it.id } ?: 0) + 1

  override fun observeExercises(): Flow<List<Exercise>> =
    exercises.map { list -> list.filterNot { it.isArchived } }

  override suspend fun createCustomExercise(name: String, muscleGroup: MuscleGroup, equipment: Equipment): Long {
    val id = nextId++
    exercises.update { it + Exercise(id, null, name, muscleGroup, equipment) }
    return id
  }

  override suspend fun updateCustomExercise(id: Long, name: String, muscleGroup: MuscleGroup, equipment: Equipment) {
    exercises.update { list ->
      list.map { if (it.id == id) it.copy(customName = name, muscleGroup = muscleGroup, equipment = equipment) else it }
    }
  }

  override suspend fun archiveExercise(id: Long) {
    exercises.update { list -> list.map { if (it.id == id) it.copy(isArchived = true) else it } }
  }
}

/** Repositório de rotinas em memória, com a mesma semântica do DefaultRoutineRepository. */
class FakeRoutineRepository(private val exerciseLookup: (Long) -> Exercise = { customExercise(it, "Ex $it") }) :
  RoutineRepository {
  val routines = MutableStateFlow<List<Routine>>(emptyList())
  private var nextId = 1L

  override fun observeRoutineSummaries(): Flow<List<RoutineSummary>> =
    routines.map { list ->
      list.map { r -> RoutineSummary(r.id, r.name, r.days.size, r.days.sumOf { it.exercises.size }) }
    }

  override fun observeRoutine(id: Long): Flow<Routine?> = routines.map { list -> list.firstOrNull { it.id == id } }

  override suspend fun createRoutine(name: String, firstDayName: String): Long {
    val id = nextId++
    routines.update { it + Routine(id, name, listOf(RoutineDay(nextId++, firstDayName, emptyList()))) }
    return id
  }

  override suspend fun renameRoutine(id: Long, name: String) = updateRoutine(id) { it.copy(name = name) }

  override suspend fun deleteRoutine(id: Long) = routines.update { list -> list.filterNot { it.id == id } }

  override suspend fun addDay(routineId: Long, name: String): Long {
    val id = nextId++
    updateRoutine(routineId) { it.copy(days = it.days + RoutineDay(id, name, emptyList())) }
    return id
  }

  override suspend fun renameDay(dayId: Long, name: String) = updateDay(dayId) { it.copy(name = name) }

  override suspend fun deleteDay(dayId: Long) =
    routines.update { list -> list.map { r -> r.copy(days = r.days.filterNot { it.id == dayId }) } }

  override suspend fun addExercise(dayId: Long, exerciseId: Long): Long? {
    if (routines.value.none { r -> r.days.any { it.id == dayId } }) return null
    val id = nextId++
    updateDay(dayId) { it.copy(exercises = it.exercises + RoutineExercise(id, exerciseLookup(exerciseId), ExerciseTarget())) }
    return id
  }

  override suspend fun updateTarget(routineExerciseId: Long, target: ExerciseTarget) =
    updateExercises { list -> list.map { if (it.id == routineExerciseId) it.copy(target = target) else it } }

  override suspend fun removeExercise(routineExerciseId: Long) =
    updateExercises { list -> list.filterNot { it.id == routineExerciseId } }

  override suspend fun moveExercise(routineExerciseId: Long, toIndex: Int) =
    updateExercises { list -> list.moveItem({ it.id == routineExerciseId }, toIndex) }

  override suspend fun moveDay(dayId: Long, toIndex: Int) =
    routines.update { list -> list.map { r -> r.copy(days = r.days.moveItem({ it.id == dayId }, toIndex)) } }

  override fun observeDayOptions(): Flow<List<RoutineDayOptions>> =
    routines.map { list ->
      list.map { r -> RoutineDayOptions(r.id, r.name, r.days.map { DayOption(it.id, it.name) }) }
    }

  override suspend fun applyProgressionStep(dayId: Long, targets: Map<Long, ExerciseTarget>, repSteps: Int) {
    updateExercises { list -> list.map { item -> targets[item.id]?.let { item.copy(target = it) } ?: item } }
    updateDay(dayId) { it.copy(progression = DayProgression(repSteps, baseline = it.completedWorkouts)) }
  }

  override suspend fun skipProgressionStep(dayId: Long) =
    updateDay(dayId) { it.copy(progression = it.progression.copy(baseline = it.completedWorkouts)) }

  var restartProgressionCountsCalls = 0
    private set

  override suspend fun restartProgressionCounts() {
    restartProgressionCountsCalls++
    routines.update { list ->
      list.map { r -> r.copy(days = r.days.map { it.copy(progression = it.progression.copy(baseline = it.completedWorkouts)) }) }
    }
  }

  /** Simula treinos registrados no calendário para o dia. */
  fun setCompletedWorkouts(dayId: Long, count: Int) = updateDay(dayId) { it.copy(completedWorkouts = count) }

  private fun <T> List<T>.moveItem(predicate: (T) -> Boolean, toIndex: Int): List<T> {
    val from = indexOfFirst(predicate)
    return if (from < 0) this else toMutableList().apply { add(toIndex.coerceIn(indices), removeAt(from)) }
  }

  private fun updateRoutine(id: Long, transform: (Routine) -> Routine) =
    routines.update { list -> list.map { if (it.id == id) transform(it) else it } }

  private fun updateDay(dayId: Long, transform: (RoutineDay) -> RoutineDay) =
    routines.update { list -> list.map { r -> r.copy(days = r.days.map { if (it.id == dayId) transform(it) else it }) } }

  private fun updateExercises(transform: (List<RoutineExercise>) -> List<RoutineExercise>) =
    routines.update { list ->
      list.map { r -> r.copy(days = r.days.map { d -> d.copy(exercises = transform(d.exercises)) }) }
    }
}

class FakeUserPreferencesRepository(
  initial: UserPreferences = UserPreferences(WeightUnit.KG, ThemeMode.SYSTEM)
) : UserPreferencesRepository {
  override val preferences = MutableStateFlow(initial)

  override suspend fun setWeightUnit(unit: WeightUnit) = preferences.update { it.copy(weightUnit = unit) }

  override suspend fun setThemeMode(mode: ThemeMode) = preferences.update { it.copy(themeMode = mode) }

  override suspend fun setProgressionEnabled(enabled: Boolean) =
    preferences.update { it.copy(progressionEnabled = enabled) }

  override suspend fun setProgressionMode(mode: ProgressionMode) =
    preferences.update { it.copy(progressionMode = mode) }

  override suspend fun setCustomProgression(plan: ProgressionPlan) =
    preferences.update { it.copy(customProgression = plan) }

  override suspend fun setRepRangeEnabled(enabled: Boolean) =
    preferences.update { it.copy(repRangeEnabled = enabled) }
}

/** Relógio fixo em UTC, para datas determinísticas. */
class FakeTimeProvider(var now: LocalDate) : TimeProvider {
  override fun nowMillis(): Long = WorkoutDates.toMillis(now, ZoneOffset.UTC)

  override fun zone(): ZoneId = ZoneOffset.UTC
}

/** Treinos realizados em memória; os nomes vêm das divisões do [routines]. */
class FakeWorkoutRepository(private val routines: FakeRoutineRepository) : WorkoutRepository {
  private data class Entry(val id: Long, val dayId: Long, val date: LocalDate)

  private val entries = MutableStateFlow<List<Entry>>(emptyList())
  private var nextId = 1L

  override fun observeWorkouts(from: LocalDate, toInclusive: LocalDate): Flow<List<CompletedWorkout>> =
    combine(entries, routines.routines) { list, routineList ->
      list.filter { it.date in from..toInclusive }.sortedWith(compareBy({ it.date }, { it.id })).map { it.toModel(routineList) }
    }

  override fun observeLatestWorkout(): Flow<CompletedWorkout?> =
    combine(entries, routines.routines) { list, routineList ->
      list.maxWithOrNull(compareBy({ it.date }, { it.id }))?.toModel(routineList)
    }

  override suspend fun logWorkout(dayId: Long, date: LocalDate): Long {
    val id = nextId++
    entries.update { it + Entry(id, dayId, date) }
    return id
  }

  override suspend fun deleteWorkout(id: Long) = entries.update { list -> list.filterNot { it.id == id } }

  private fun Entry.toModel(routineList: List<Routine>): CompletedWorkout {
    val routine = routineList.firstOrNull { r -> r.days.any { it.id == dayId } }
    val day = routine?.days?.firstOrNull { it.id == dayId }
    return CompletedWorkout(id, date, routine?.id, routine?.name, day?.id, day?.name)
  }
}

/**
 * Compartilhamento sem banco. Pré-carregado vira um exercício com a chave "builtin_<id>"; personalizado
 * é sempre novo, a menos que [existingCustomNames] tenha o nome. [unknownBuiltinIds] simula um código
 * de catálogo mais novo.
 */
class FakeRoutineShareRepository(
  val plans: MutableMap<Long, SharedPlan> = mutableMapOf(),
  var existingCustomNames: Set<String> = emptySet(),
  var unknownBuiltinIds: Set<Int> = emptySet(),
) : RoutineShareRepository {
  val imported = mutableListOf<SharedPlan>()
  private var nextId = 100L

  override suspend fun sharedPlan(routineId: Long): SharedPlan? = plans[routineId]

  override suspend fun preview(plan: SharedPlan): ImportPreview? {
    val days =
      plan.days.map { day ->
        ImportPreviewDay(
          day.name,
          day.exercises.map { exercise ->
            when (val ref = exercise.exercise) {
              is SharedExerciseRef.Builtin -> {
                if (ref.shareId in unknownBuiltinIds) return null
                val builtin = Exercise(ref.shareId.toLong(), "builtin_${ref.shareId}", null, MuscleGroup.CHEST, Equipment.BARBELL)
                ImportPreviewExercise(builtin, exercise.groups, isNew = false)
              }
              is SharedExerciseRef.Custom ->
                ImportPreviewExercise(
                  Exercise(0, null, ref.name, ref.muscleGroup, ref.equipment),
                  exercise.groups,
                  isNew = ref.name !in existingCustomNames,
                )
            }
          },
        )
      }
    return ImportPreview(plan.name, days)
  }

  override suspend fun import(plan: SharedPlan): Long? {
    preview(plan) ?: return null
    imported += plan
    return nextId++
  }
}
