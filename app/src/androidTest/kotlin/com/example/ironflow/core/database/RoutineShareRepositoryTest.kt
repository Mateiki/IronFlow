package com.example.ironflow.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironflow.core.data.DefaultRoutineRepository
import com.example.ironflow.core.data.DefaultRoutineShareRepository
import com.example.ironflow.core.data.ExerciseNameResolver
import com.example.ironflow.core.database.entity.ExerciseEntity
import com.example.ironflow.core.database.seed.BuiltinExercises
import com.example.ironflow.core.model.DayProgression
import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.MuscleGroup
import com.example.ironflow.core.model.SetGroup
import com.example.ironflow.domain.sharecode.ShareCodeCodec
import com.example.ironflow.domain.sharecode.ShareCodeResult
import com.example.ironflow.domain.sharecode.SharedDay
import com.example.ironflow.domain.sharecode.SharedExercise
import com.example.ironflow.domain.sharecode.SharedExerciseRef
import com.example.ironflow.domain.sharecode.SharedPlan
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Exportar e importar divisões pelo código, sobre um banco Room real (em memória). */
@RunWith(AndroidJUnit4::class)
class RoutineShareRepositoryTest {
  private lateinit var database: IronFlowDatabase
  private lateinit var routines: DefaultRoutineRepository
  private lateinit var sharing: DefaultRoutineShareRepository
  private val now = 1_000L

  @Before
  fun setUp() {
    database =
      Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), IronFlowDatabase::class.java)
        .build()
    routines = DefaultRoutineRepository(database) { now }
    sharing =
      DefaultRoutineShareRepository(
        database,
        routines,
        ExerciseNameResolver { it.customName ?: it.builtinKey.orEmpty() },
      ) { now }
    // Catálogo pré-carregado, como o seed faz na abertura do app.
    runBlocking {
      database
        .exerciseDao()
        .upsertBuiltins(
          BuiltinExercises.all.map { ExerciseEntity(builtinKey = it.key, name = null, muscleGroup = it.muscleGroup.name, equipment = it.equipment.name) }
        )
    }
  }

  @After fun tearDown() = database.close()

  private suspend fun builtinId(key: String): Long =
    database.exerciseDao().getBuiltins().single { it.builtinKey == key }.id

  private suspend fun custom(name: String, group: MuscleGroup = MuscleGroup.CHEST): Long =
    database.exerciseDao().insert(ExerciseEntity(builtinKey = null, name = name, muscleGroup = group.name, equipment = "CABLE"))

  private fun decode(code: String): SharedPlan = (ShareCodeCodec.decode(code) as ShareCodeResult.Success).plan

  @Test
  fun exportThenImport_makesACopyWithoutRestOrProgression() = runTest {
    val bench = builtinId("bench_press_barbell")
    val fly = custom("Crucifixo na polia")
    val id = routines.createRoutine("Push Pull Legs", "A")
    val dayA = routines.observeRoutine(id).first()!!.days.single().id
    val dayB = routines.addDay(id, "B")
    val benchEntry = routines.addExercise(dayA, bench)!!
    routines.addExercise(dayA, fly)
    routines.addExercise(dayB, fly)
    val target = ExerciseTarget(listOf(SetGroup(1, 12, 12, 30_000, isWarmup = true), SetGroup(3, 8, 8, 60_000)), restSeconds = 90)
    routines.updateTarget(benchEntry, target)
    routines.applyProgressionStep(dayA, emptyMap(), repSteps = 2)

    val code = ShareCodeCodec.encode(sharing.sharedPlan(id)!!)
    val importedId = sharing.import(decode(code))!!

    assertNotEquals(id, importedId)
    val imported = routines.observeRoutine(importedId).first()!!
    assertEquals("Push Pull Legs", imported.name)
    assertEquals(listOf("A", "B"), imported.days.map { it.name })
    assertEquals(listOf(bench, fly), imported.days[0].exercises.map { it.exercise.id })
    assertEquals(listOf(fly), imported.days[1].exercises.map { it.exercise.id })
    // Mesmos grupos de séries; descanso e progressão ficam com quem enviou.
    assertEquals(target.copy(restSeconds = null), imported.days[0].exercises[0].target)
    assertEquals(DayProgression(), imported.days[0].progression)
    // O personalizado de mesmo nome foi reaproveitado, e a divisão original não mudou.
    assertEquals(1, database.exerciseDao().getActiveCustom().size)
    val original = routines.observeRoutine(id).first()!!
    assertEquals(90, original.days[0].exercises[0].target.restSeconds)
    assertEquals(2, original.days[0].progression.repSteps)
  }

  @Test
  fun import_matchesCustomByNameIgnoringAccentsAndCase_andCreatesMissingOnesOnce() = runTest {
    val scott = custom("Rosca Scott", MuscleGroup.BICEPS)
    val rowing = SharedExerciseRef.Custom("Remada cavalinho", MuscleGroup.BACK, Equipment.BARBELL)
    val plan =
      SharedPlan(
        "Costas e bíceps",
        listOf(
          SharedDay(
            "A",
            listOf(
              SharedExercise(SharedExerciseRef.Custom("rosca SCÓTT", MuscleGroup.BICEPS, Equipment.BARBELL), listOf(SetGroup())),
              SharedExercise(rowing, listOf(SetGroup(4, 10, 10, 40_000))),
            ),
          ),
          SharedDay("B", listOf(SharedExercise(rowing, listOf(SetGroup())))),
        ),
      )

    val preview = sharing.preview(plan)!!
    assertEquals(listOf("Remada cavalinho"), preview.newExercises.map { it.customName })
    assertEquals(scott, preview.days[0].exercises[0].exercise.id)

    val imported = routines.observeRoutine(sharing.import(plan)!!).first()!!
    val rowingIds = listOf(imported.days[0].exercises[1].exercise.id, imported.days[1].exercises[0].exercise.id)
    assertEquals(scott, imported.days[0].exercises[0].exercise.id)
    assertEquals(1, rowingIds.toSet().size)
    val created = database.exerciseDao().getById(rowingIds.first())!!
    assertEquals("Remada cavalinho", created.name)
    assertEquals("BACK", created.muscleGroup)
    assertEquals(2, database.exerciseDao().getActiveCustom().size)
  }

  @Test
  fun builtinFromANewerCatalog_isRefused_andNothingIsWritten() = runTest {
    val plan = SharedPlan("Futuro", listOf(SharedDay("A", listOf(SharedExercise(SharedExerciseRef.Builtin(9_999), listOf(SetGroup()))))))
    assertNull(sharing.preview(plan))
    assertNull(sharing.import(plan))
    assertTrue(routines.observeRoutineSummaries().first().isEmpty())
  }

  @Test
  fun importingTwice_createsTwoSplits() = runTest {
    val plan = SharedPlan("Full body", listOf(SharedDay("A", listOf(SharedExercise(SharedExerciseRef.Builtin(1), listOf(SetGroup()))))))
    val first = sharing.import(plan)
    val second = sharing.import(plan)
    assertNotEquals(first, second)
    assertEquals(2, routines.observeRoutineSummaries().first().size)
  }

  @Test
  fun sharedPlan_ofAMissingSplit_isNull() = runTest {
    assertNull(sharing.sharedPlan(42))
  }
}
