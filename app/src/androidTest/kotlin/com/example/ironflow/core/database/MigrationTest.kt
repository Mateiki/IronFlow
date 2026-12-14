package com.example.ironflow.core.database

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Migrações do banco: nenhuma pode perder dados do usuário (CLAUDE.md §5). */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
  @get:Rule
  val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), IronFlowDatabase::class.java)

  @Test
  fun migrate1To2_keepsDataAndStartsProgressionAtZero() {
    helper.createDatabase(DB_NAME, 1).use { db ->
      db.execSQL("INSERT INTO routine (id, name, created_at, updated_at) VALUES (1, 'Push Pull Legs', 0, 0)")
      db.execSQL("INSERT INTO routine_day (id, routine_id, name, position) VALUES (10, 1, 'A', 0)")
      db.execSQL("INSERT INTO workout_session (routine_day_id, started_at, finished_at) VALUES (10, 5, 5)")
    }

    helper.runMigrationsAndValidate(DB_NAME, 2, true, Migrations.MIGRATION_1_2).use { db ->
      db.query("SELECT name, progression_rep_steps, progression_baseline FROM routine_day WHERE id = 10").use {
        assertTrue(it.moveToFirst())
        assertEquals("A", it.getString(0))
        assertEquals(0, it.getInt(1))
        assertEquals(0, it.getInt(2))
      }
      db.query("SELECT COUNT(*) FROM workout_session WHERE routine_day_id = 10").use {
        assertTrue(it.moveToFirst())
        assertEquals(1, it.getInt(0))
      }
    }
  }

  @Test
  fun migrate2To3_turnsEachTargetIntoTheFirstSetGroup() {
    helper.createDatabase(DB_NAME, 2).use { db ->
      insertRoutineWithTargets(db)
      db.execSQL("INSERT INTO workout_session (id, routine_day_id, started_at, finished_at) VALUES (50, 10, 5, 5)")
      db.execSQL(
        "INSERT INTO session_exercise (session_id, exercise_id, routine_exercise_id, position) VALUES (50, 1, 100, 0)"
      )
    }

    helper.runMigrationsAndValidate(DB_NAME, 3, true, Migrations.MIGRATION_2_3).use { db ->
      db.query("SELECT id, day_id, exercise_id, position, rest_seconds FROM routine_exercise ORDER BY id").use {
        assertTrue(it.moveToFirst())
        assertEquals(listOf(100L, 10L, 1L, 0L, 120L), (0..4).map(it::getLong))
        assertTrue(it.moveToNext())
        assertEquals(101L, it.getLong(0))
        assertTrue(it.isNull(4))
      }
      db.query(
          "SELECT routine_exercise_id, position, sets, reps_min, reps_max, weight_g, is_warmup " +
            "FROM routine_set_group ORDER BY routine_exercise_id"
        )
        .use {
          assertEquals(2, it.count)
          assertTrue(it.moveToFirst())
          assertEquals(listOf(100L, 0L, 4L, 6L, 8L, 62_500L, 0L), (0..6).map(it::getLong))
          assertTrue(it.moveToNext())
          assertEquals(listOf(101L, 0L, 3L, 10L, 12L), (0..4).map(it::getLong))
          assertTrue(it.isNull(5))
        }
      // A sessão continua apontando para o exercício da rotina recriado.
      db.query("SELECT routine_exercise_id FROM session_exercise").use {
        assertTrue(it.moveToFirst())
        assertEquals(100L, it.getLong(0))
      }
    }
  }

  /**
   * O app abre um banco da versão 2 com as migrações do Hilt e liga as foreign keys depois delas:
   * os grupos de séries sobrevivem e o repositório lê o alvo como antes.
   */
  @Test
  fun appMigrations_keepTargetsFromVersion2() = runTest {
    helper.createDatabase(DB_NAME, 2).use { insertRoutineWithTargets(it) }
    val database =
      Room.databaseBuilder(ApplicationProvider.getApplicationContext(), IronFlowDatabase::class.java, DB_NAME)
        .addMigrations(*Migrations.ALL)
        .build()
    try {
      val routine = database.routineDao().observeRoutine(1).first()
      val exercises = routine?.days?.single()?.exercises.orEmpty().sortedBy { it.routineExercise.id }
      assertEquals(listOf(1, 1), exercises.map { it.groups.size })
      assertEquals(62_500, exercises[0].groups.single().weightGrams)
      assertEquals(120, exercises[0].routineExercise.restSeconds)
    } finally {
      database.close()
    }
  }

  /** O app abre um banco criado na versão 1 com a lista de migrações que ele registra no Hilt. */
  @Test
  fun appMigrations_openAVersion1Database() {
    helper.createDatabase(DB_NAME, 1).close()
    val database =
      Room.databaseBuilder(ApplicationProvider.getApplicationContext(), IronFlowDatabase::class.java, DB_NAME)
        .addMigrations(*Migrations.ALL)
        .build()
    database.openHelper.writableDatabase
    database.close()
  }

  /** Divisão 1, dia 10 e dois exercícios: 4 × 6–8 com 62,5 kg e descanso 120 s; 3 × 10–12 sem carga. */
  private fun insertRoutineWithTargets(db: SupportSQLiteDatabase) {
    db.execSQL(
      "INSERT INTO exercise (id, builtin_key, name, muscle_group, equipment, is_archived) " +
        "VALUES (1, NULL, 'Supino', 'CHEST', 'BARBELL', 0)"
    )
    db.execSQL("INSERT INTO routine (id, name, created_at, updated_at) VALUES (1, 'Push Pull Legs', 0, 0)")
    db.execSQL("INSERT INTO routine_day (id, routine_id, name, position) VALUES (10, 1, 'A', 0)")
    db.execSQL(
      "INSERT INTO routine_exercise (id, day_id, exercise_id, position, target_sets, target_reps_min, " +
        "target_reps_max, target_weight_g, rest_seconds) VALUES (100, 10, 1, 0, 4, 6, 8, 62500, 120)"
    )
    db.execSQL(
      "INSERT INTO routine_exercise (id, day_id, exercise_id, position, target_sets, target_reps_min, " +
        "target_reps_max, target_weight_g, rest_seconds) VALUES (101, 10, 1, 1, 3, 10, 12, NULL, NULL)"
    )
  }

  private companion object {
    const val DB_NAME = "migration-test"
  }
}
