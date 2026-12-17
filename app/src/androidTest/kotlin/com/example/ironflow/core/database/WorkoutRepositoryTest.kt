package com.example.ironflow.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironflow.core.data.DefaultRoutineRepository
import com.example.ironflow.core.data.DefaultWorkoutRepository
import com.example.ironflow.core.database.entity.ExerciseEntity
import com.example.ironflow.core.model.DayProgression
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.util.TimeProvider
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Treinos realizados e contagem da progressão sobre um banco Room real (em memória). */
@RunWith(AndroidJUnit4::class)
class WorkoutRepositoryTest {
  private lateinit var database: IronFlowDatabase
  private lateinit var routines: DefaultRoutineRepository
  private lateinit var workouts: DefaultWorkoutRepository

  // Fuso UTC−12: o registro ao meio-dia local cai em outro dia UTC, mas a data volta igual.
  private val time =
    object : TimeProvider {
      override fun nowMillis() = 1_000L

      override fun zone(): ZoneId = ZoneOffset.ofHours(-12)
    }

  private val dec12 = LocalDate.of(2026, 12, 12)

  @Before
  fun setUp() {
    database =
      Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), IronFlowDatabase::class.java)
        .build()
    routines = DefaultRoutineRepository(database) { 1_000L }
    workouts = DefaultWorkoutRepository(database.workoutDao(), time)
  }

  @After fun tearDown() = database.close()

  private suspend fun dayIds(routineId: Long) =
    routines.observeRoutine(routineId).first()?.days?.map { it.id } ?: error("sem divisão")

  private suspend fun day(routineId: Long, dayId: Long) =
    routines.observeRoutine(routineId).first()?.days?.single { it.id == dayId } ?: error("sem dia")

  @Test
  fun loggedWorkouts_showOnTheirDateAndCountForTheDay() = runTest {
    val id = routines.createRoutine("Push Pull Legs", "A")
    val (dayA) = dayIds(id)

    workouts.logWorkout(dayA, dec12.minusDays(1))
    workouts.logWorkout(dayA, dec12)

    val dec = workouts.observeWorkouts(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)).first()
    assertEquals(listOf(dec12.minusDays(1), dec12), dec.map { it.date })
    assertEquals(listOf("A", "A"), dec.map { it.dayName })
    assertEquals("Push Pull Legs", dec.first().routineName)
    // O intervalo inclui o último dia e nada além dele.
    assertEquals(1, workouts.observeWorkouts(dec12, dec12).first().size)
    assertEquals(dec12, workouts.observeLatestWorkout().first()?.date)
    assertEquals(2, day(id, dayA).completedWorkouts)
  }

  @Test
  fun applyProgression_updatesTargetsAndRestartsTheCount() = runTest {
    val id = routines.createRoutine("ABC", "A")
    val (dayA) = dayIds(id)
    val exercise =
      database.exerciseDao().insert(ExerciseEntity(builtinKey = null, name = "Supino", muscleGroup = "CHEST", equipment = "BARBELL"))
    val routineExercise = routines.addExercise(dayA, exercise) ?: error("sem exercício")
    repeat(4) { workouts.logWorkout(dayA, dec12.minusDays(it.toLong())) }

    val raised = ExerciseTarget(sets = 3, repsMin = 10, repsMax = 14, weightGrams = 60_000)
    routines.applyProgressionStep(dayA, mapOf(routineExercise to raised), repSteps = 1)

    val after = day(id, dayA)
    assertEquals(raised, after.exercises.single().target)
    assertEquals(DayProgression(repSteps = 1, baseline = 4), after.progression)

    // Pular mantém o passo do ciclo e só recomeça a contagem.
    workouts.logWorkout(dayA, dec12)
    routines.skipProgressionStep(dayA)
    assertEquals(DayProgression(repSteps = 1, baseline = 5), day(id, dayA).progression)
  }

  @Test
  fun restartProgressionCounts_startsEveryDayFromItsCurrentTotal() = runTest {
    val id = routines.createRoutine("AB", "A")
    val dayB = routines.addDay(id, "B")
    val (dayA) = dayIds(id)
    repeat(3) { workouts.logWorkout(dayA, dec12.minusDays(it.toLong())) }

    routines.restartProgressionCounts()

    assertEquals(3, day(id, dayA).progression.baseline)
    assertEquals(0, day(id, dayB).progression.baseline)
  }

  @Test
  fun deletingTheDay_keepsTheWorkoutWithoutADay() = runTest {
    val id = routines.createRoutine("AB", "A")
    val dayB = routines.addDay(id, "B")
    workouts.logWorkout(dayB, dec12)

    routines.deleteDay(dayB)

    val logged = workouts.observeWorkouts(dec12, dec12).first().single()
    assertNull(logged.dayName)
    // O mais recente só considera dias que ainda existem.
    assertNull(workouts.observeLatestWorkout().first())
  }

  @Test
  fun deletingAnAlreadyCountedWorkout_keepsNewWorkoutsCounting() = runTest {
    val id = routines.createRoutine("A", "A")
    val (dayA) = dayIds(id)
    val logged = (0L until 4L).map { workouts.logWorkout(dayA, dec12.minusDays(it)) }
    routines.skipProgressionStep(dayA) // baseline = 4

    // Dois treinos já contados eram engano: o baseline desce para 2.
    workouts.deleteWorkout(logged[0])
    workouts.deleteWorkout(logged[1])
    assertEquals(2, day(id, dayA).progression.baseline)

    // Um treino novo já conta para o próximo passo.
    workouts.logWorkout(dayA, dec12)
    val after = day(id, dayA)
    assertEquals(1, after.completedWorkouts - after.progression.baseline)
  }

  @Test
  fun deleteWorkout_lowersTheCount() = runTest {
    val id = routines.createRoutine("A", "A")
    val (dayA) = dayIds(id)
    val logged = workouts.logWorkout(dayA, dec12)

    workouts.deleteWorkout(logged)

    assertEquals(0, day(id, dayA).completedWorkouts)
  }
}
