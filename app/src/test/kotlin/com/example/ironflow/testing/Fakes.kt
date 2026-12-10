package com.example.ironflow.testing

import com.example.ironflow.core.data.ExerciseNameResolver
import com.example.ironflow.core.data.ExerciseRepository
import com.example.ironflow.core.data.RoutineRepository
import com.example.ironflow.core.datastore.UserPreferencesRepository
import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.Exercise
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.MuscleGroup
import com.example.ironflow.core.model.Routine
import com.example.ironflow.core.model.RoutineDay
import com.example.ironflow.core.model.RoutineExercise
import com.example.ironflow.core.model.RoutineSummary
import com.example.ironflow.core.model.ThemeMode
import com.example.ironflow.core.model.UserPreferences
import com.example.ironflow.core.util.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
}
