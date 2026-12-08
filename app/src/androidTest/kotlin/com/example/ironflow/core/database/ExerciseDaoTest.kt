package com.example.ironflow.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironflow.core.database.dao.ExerciseDao
import com.example.ironflow.core.database.entity.ExerciseEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseDaoTest {
  private lateinit var database: IronFlowDatabase
  private lateinit var dao: ExerciseDao

  @Before
  fun setUp() {
    database =
      Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), IronFlowDatabase::class.java)
        .build()
    dao = database.exerciseDao()
  }

  @After fun tearDown() = database.close()

  private fun builtin(key: String, group: String = "CHEST", equipment: String = "BARBELL") =
    ExerciseEntity(builtinKey = key, name = null, muscleGroup = group, equipment = equipment)

  @Test
  fun upsertBuiltins_insertsNewAndUpdatesExistingWithoutDuplicates() = runTest {
    dao.upsertBuiltins(listOf(builtin("bench"), builtin("squat", group = "QUADRICEPS")))
    val custom = dao.insert(ExerciseEntity(builtinKey = null, name = "Rosca 21", muscleGroup = "BICEPS", equipment = "BARBELL"))
    val benchId = dao.getBuiltins().single { it.builtinKey == "bench" }.id
    dao.setArchived(benchId, archived = true)

    // Nova versão do catálogo: muda o equipamento do supino e adiciona um exercício.
    dao.upsertBuiltins(listOf(builtin("bench", equipment = "DUMBBELL"), builtin("squat", group = "QUADRICEPS"), builtin("row", group = "BACK")))

    val builtins = dao.getBuiltins().associateBy { it.builtinKey }
    assertEquals(setOf("bench", "squat", "row"), builtins.keys)
    assertEquals(benchId, builtins.getValue("bench").id)
    assertEquals("DUMBBELL", builtins.getValue("bench").equipment)
    // O seed nunca desfaz o arquivamento nem mexe nos personalizados.
    assertEquals(true, builtins.getValue("bench").isArchived)
    assertEquals("Rosca 21", dao.getById(custom)?.name)
    assertEquals(setOf("squat", "row", null), dao.observeActive().first().map { it.builtinKey }.toSet())
  }
}
