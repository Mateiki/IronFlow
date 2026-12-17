package com.example.ironflow.core.data

import androidx.room.withTransaction
import com.example.ironflow.core.database.IronFlowDatabase
import com.example.ironflow.core.database.entity.ExerciseEntity
import com.example.ironflow.core.database.entity.RoutineDayEntity
import com.example.ironflow.core.database.entity.RoutineEntity
import com.example.ironflow.core.database.entity.RoutineExerciseEntity
import com.example.ironflow.core.database.seed.BuiltinExercises
import com.example.ironflow.core.model.Exercise
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.ImportPreview
import com.example.ironflow.core.model.ImportPreviewDay
import com.example.ironflow.core.model.ImportPreviewExercise
import com.example.ironflow.core.util.TimeProvider
import com.example.ironflow.core.util.normalizedForSearch
import com.example.ironflow.domain.sharecode.SharedDay
import com.example.ironflow.domain.sharecode.SharedExercise
import com.example.ironflow.domain.sharecode.SharedExerciseRef
import com.example.ironflow.domain.sharecode.SharedPlan
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Exporta e importa divisões pelo código de compartilhamento (CLAUDE.md §7). O texto do código fica
 * com `ShareCodeCodec`, no domínio; aqui o plano vira linhas do banco e vice-versa.
 */
interface RoutineShareRepository {
  /** A divisão como ela vai no código; nulo se ela não existe. */
  suspend fun sharedPlan(routineId: Long): SharedPlan?

  /**
   * Associa os exercícios do plano aos deste aparelho, sem gravar nada. Nulo se o plano usa um
   * pré-carregado que este app ainda não tem (código de uma versão mais nova).
   */
  suspend fun preview(plan: SharedPlan): ImportPreview?

  /**
   * Cria uma divisão nova com o plano e devolve o ID. Nunca altera uma divisão existente; o
   * histórico, a progressão e o descanso começam do zero. Nulo nos mesmos casos de [preview].
   */
  suspend fun import(plan: SharedPlan): Long?
}

class DefaultRoutineShareRepository
@Inject
constructor(
  private val database: IronFlowDatabase,
  private val routineRepository: RoutineRepository,
  private val nameResolver: ExerciseNameResolver,
  private val timeProvider: TimeProvider,
) : RoutineShareRepository {
  private val exerciseDao = database.exerciseDao()
  private val routineDao = database.routineDao()

  override suspend fun sharedPlan(routineId: Long): SharedPlan? {
    val routine = routineRepository.observeRoutine(routineId).first() ?: return null
    return SharedPlan(
      name = routine.name,
      days =
        routine.days.map { day ->
          SharedDay(day.name, day.exercises.map { SharedExercise(it.exercise.toSharedRef(), it.target.groups) })
        },
    )
  }

  override suspend fun preview(plan: SharedPlan): ImportPreview? {
    val matches = matchExercises(plan) ?: return null
    return ImportPreview(
      name = plan.name,
      days =
        plan.days.map { day ->
          ImportPreviewDay(
            name = day.name,
            exercises =
              day.exercises.map { exercise ->
                when (val match = matches.getValue(exercise.exercise)) {
                  is Match.Existing -> ImportPreviewExercise(match.entity.toModel(), exercise.groups, isNew = false)
                  is Match.New ->
                    ImportPreviewExercise(
                      Exercise(0, null, match.custom.name, match.custom.muscleGroup, match.custom.equipment),
                      exercise.groups,
                      isNew = true,
                    )
                }
              },
          )
        },
    )
  }

  override suspend fun import(plan: SharedPlan): Long? =
    database.withTransaction {
      val matches = matchExercises(plan) ?: return@withTransaction null
      // Personalizado novo usado em vários dias é criado uma vez só.
      val createdIds = mutableMapOf<String, Long>()
      val now = timeProvider.nowMillis()
      val routineId = routineDao.insertRoutine(RoutineEntity(name = plan.name.trim(), createdAt = now, updatedAt = now))
      plan.days.forEachIndexed { dayPosition, day ->
        val dayId = routineDao.insertDay(RoutineDayEntity(routineId = routineId, name = day.name.trim(), position = dayPosition))
        day.exercises.forEachIndexed { position, exercise ->
          val exerciseId =
            when (val match = matches.getValue(exercise.exercise)) {
              is Match.Existing -> match.entity.id
              is Match.New ->
                createdIds.getOrPut(match.custom.name.normalizedForSearch()) {
                  exerciseDao.insert(
                    ExerciseEntity(
                      builtinKey = null,
                      name = match.custom.name.trim(),
                      muscleGroup = match.custom.muscleGroup.name,
                      equipment = match.custom.equipment.name,
                    )
                  )
                }
            }
          val routineExerciseId =
            routineDao.insertRoutineExercise(
              RoutineExerciseEntity(dayId = dayId, exerciseId = exerciseId, position = position, restSeconds = null)
            )
          routineDao.insertSetGroups(ExerciseTarget(exercise.groups).toGroupEntities(routineExerciseId))
        }
      }
      routineId
    }

  /** Exercício deste aparelho para cada referência do plano; nulo se algum pré-carregado não existe aqui. */
  private suspend fun matchExercises(plan: SharedPlan): Map<SharedExerciseRef, Match>? {
    val builtinsByKey = exerciseDao.getBuiltins().associateBy { it.builtinKey }
    // Mesmo nome sem acento e sem caixa ("Rosca Scott" = "rosca scott"); entre iguais, o mais antigo.
    val customsByName =
      exerciseDao
        .getActiveCustom()
        .sortedBy { it.id }
        .distinctBy { it.name.orEmpty().normalizedForSearch() }
        .associateBy { it.name.orEmpty().normalizedForSearch() }
    val refs = plan.days.flatMap { day -> day.exercises.map { it.exercise } }.distinct()
    return refs.associateWith { ref ->
      when (ref) {
        is SharedExerciseRef.Builtin -> {
          val key = BuiltinExercises.byShareId(ref.shareId)?.key ?: return null
          Match.Existing(builtinsByKey[key] ?: return null)
        }
        is SharedExerciseRef.Custom ->
          customsByName[ref.name.normalizedForSearch()]?.let(Match::Existing) ?: Match.New(ref)
      }
    }
  }

  private fun Exercise.toSharedRef(): SharedExerciseRef {
    val builtin = builtinKey?.let(BuiltinExercises::byKey)
    // Pré-carregado fora do catálogo não deveria existir; vai como personalizado para não sumir do plano.
    return if (builtin != null) {
      SharedExerciseRef.Builtin(builtin.shareId)
    } else {
      SharedExerciseRef.Custom(nameResolver.nameOf(this), muscleGroup, equipment)
    }
  }

  private sealed interface Match {
    data class Existing(val entity: ExerciseEntity) : Match

    data class New(val custom: SharedExerciseRef.Custom) : Match
  }
}
