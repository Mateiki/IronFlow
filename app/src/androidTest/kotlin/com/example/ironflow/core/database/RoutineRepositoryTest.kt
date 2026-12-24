package com.example.ironflow.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironflow.core.data.DefaultRoutineRepository
import com.example.ironflow.core.database.entity.ExerciseEntity
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.SetGroup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Repositório de rotinas sobre um banco Room real (em memória). */
@RunWith(AndroidJUnit4::class)
class RoutineRepositoryTest {
  private lateinit var database: IronFlowDatabase
  private lateinit var repository: DefaultRoutineRepository
  private var now = 1_000L

  @Before
  fun setUp() {
    database =
      Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), IronFlowDatabase::class.java)
        .build()
    repository = DefaultRoutineRepository(database) { now }
  }

  @After fun tearDown() = database.close()

  private suspend fun exercise(name: String): Long =
    database.exerciseDao().insert(ExerciseEntity(builtinKey = null, name = name, muscleGroup = "CHEST", equipment = "BARBELL"))

  @Test
  fun createRoutine_withFirstDayAndSummaryCounts() = runTest {
    val id = repository.createRoutine(" ABC ", firstDayName = "A")
    val dayB = repository.addDay(id, "B")
    repository.addExercise(dayB, exercise("Supino"))
    repository.addExercise(dayB, exercise("Crucifixo"))

    val routine = repository.observeRoutine(id).first()
    assertEquals("ABC", routine?.name)
    assertEquals(listOf("A", "B"), routine?.days?.map { it.name })
    assertEquals(listOf("Supino", "Crucifixo"), routine?.days?.get(1)?.exercises?.map { it.exercise.customName })
    assertEquals(ExerciseTarget(), routine?.days?.get(1)?.exercises?.first()?.target)

    val summary = repository.observeRoutineSummaries().first().single()
    assertEquals(2, summary.dayCount)
    assertEquals(2, summary.exerciseCount)
  }

  @Test
  fun moveAndUpdateTarget() = runTest {
    val id = repository.createRoutine("Treino", "A")
    val day = repository.observeRoutine(id).first()?.days?.single()?.id ?: error("sem dia")
    val first = requireNotNull(repository.addExercise(day, exercise("Supino")))
    repository.addExercise(day, exercise("Remada"))
    repository.addExercise(day, exercise("Agachamento"))

    repository.moveExercise(first, 1)
    repository.moveExercise(first, 9) // além do fim: vai para o último lugar
    val target = ExerciseTarget(sets = 5, repsMin = 5, repsMax = 5, weightGrams = 100_000, restSeconds = 180)
    repository.updateTarget(first, target)

    val exercises = repository.observeRoutine(id).first()?.days?.single()?.exercises.orEmpty()
    assertEquals(listOf("Remada", "Agachamento", "Supino"), exercises.map { it.exercise.customName })
    assertEquals(target, exercises.last().target)
  }

  @Test
  fun setGroups_keepTheirOrderAndCanBeReplaced() = runTest {
    val id = repository.createRoutine("Treino", "A")
    val day = repository.observeRoutine(id).first()?.days?.single()?.id ?: error("sem dia")
    val supino = requireNotNull(repository.addExercise(day, exercise("Supino")))
    val warmup = SetGroup(sets = 1, repsMin = 12, repsMax = 12, weightGrams = 30_000, isWarmup = true)
    val working = SetGroup(sets = 3, repsMin = 8, repsMax = 8, weightGrams = 60_000)
    val drop = SetGroup(sets = 1, repsMin = 15, repsMax = 20, weightGrams = 40_000)

    repository.updateTarget(supino, ExerciseTarget(listOf(warmup, working, drop), restSeconds = 90))
    assertEquals(ExerciseTarget(listOf(warmup, working, drop), restSeconds = 90), targetOf(id))

    // Salvar de novo troca todos os grupos: nada sobra do alvo anterior.
    repository.updateTarget(supino, ExerciseTarget(listOf(working)))
    assertEquals(ExerciseTarget(listOf(working)), targetOf(id))

    // Remover o exercício apaga os grupos dele em cascata.
    repository.removeExercise(supino)
    database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM routine_set_group").use {
      it.moveToFirst()
      assertEquals(0, it.getInt(0))
    }
  }

  private suspend fun targetOf(routineId: Long): ExerciseTarget? =
    repository.observeRoutine(routineId).first()?.days?.single()?.exercises?.single()?.target

  @Test
  fun moveDay_reordersTheSplit() = runTest {
    val id = repository.createRoutine("Treino", "A")
    repository.addDay(id, "B")
    val dayC = repository.addDay(id, "C")

    repository.moveDay(dayC, 0)
    assertEquals(listOf("C", "A", "B"), repository.observeRoutine(id).first()?.days?.map { it.name })

    repository.moveDay(dayC, -3) // antes do começo: continua em primeiro
    repository.moveDay(dayC, 1)
    assertEquals(listOf("A", "C", "B"), repository.observeRoutine(id).first()?.days?.map { it.name })
  }

  @Test
  fun deleteRoutine_cascadesToDaysAndExercises() = runTest {
    val id = repository.createRoutine("Treino", "A")
    val day = repository.observeRoutine(id).first()?.days?.single()?.id ?: error("sem dia")
    repository.addExercise(day, exercise("Supino"))

    repository.deleteRoutine(id)

    assertNull(repository.observeRoutine(id).first())
    assertTrue(repository.observeRoutineSummaries().first().isEmpty())
    assertNull(repository.addExercise(day, exercise("Remada")))
  }

  @Test
  fun changesTouchUpdatedAtSoRecentRoutinesComeFirst() = runTest {
    val older = repository.createRoutine("Antiga", "A")
    now = 2_000L
    repository.createRoutine("Nova", "A")
    now = 3_000L
    repository.renameRoutine(older, "Antiga editada")

    assertEquals(listOf("Antiga editada", "Nova"), repository.observeRoutineSummaries().first().map { it.name })
  }
}
