package com.example.ironflow.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migrações do banco, sempre explícitas e testadas com MigrationTestHelper (CLAUDE.md §5). Nunca
 * apague nem reescreva uma migração publicada: crie a próxima.
 */
object Migrations {
  /** 1 → 2: estado da progressão de carga em cada dia da divisão. Os dias existentes começam do zero. */
  val MIGRATION_1_2 =
    object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE routine_day ADD COLUMN progression_rep_steps INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE routine_day ADD COLUMN progression_baseline INTEGER NOT NULL DEFAULT 0")
      }
    }

  /**
   * 2 → 3: grupos de séries. O alvo de cada exercício (séries, faixa, carga) vira o primeiro grupo
   * em `routine_set_group`, e `routine_exercise` é recriada sem as colunas `target_*` (o SQLite do
   * minSdk 24 não tem DROP COLUMN).
   *
   * O Room roda as migrações antes de ligar `foreign_keys` (no onOpen), como nas AutoMigrations
   * dele: o DROP da tabela antiga não apaga os grupos em cascata. A checagem no fim garante que
   * nenhuma referência ficou quebrada.
   */
  val MIGRATION_2_3 =
    object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS `routine_set_group` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`routine_exercise_id` INTEGER NOT NULL, `position` INTEGER NOT NULL, `sets` INTEGER NOT NULL, " +
            "`reps_min` INTEGER NOT NULL, `reps_max` INTEGER NOT NULL, `weight_g` INTEGER, " +
            "`is_warmup` INTEGER NOT NULL, FOREIGN KEY(`routine_exercise_id`) REFERENCES " +
            "`routine_exercise`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_routine_set_group_routine_exercise_id` " +
            "ON `routine_set_group` (`routine_exercise_id`)"
        )
        db.execSQL(
          "INSERT INTO `routine_set_group` (`routine_exercise_id`, `position`, `sets`, `reps_min`, " +
            "`reps_max`, `weight_g`, `is_warmup`) SELECT `id`, 0, `target_sets`, `target_reps_min`, " +
            "`target_reps_max`, `target_weight_g`, 0 FROM `routine_exercise`"
        )

        db.execSQL(
          "CREATE TABLE IF NOT EXISTS `_new_routine_exercise` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`day_id` INTEGER NOT NULL, `exercise_id` INTEGER NOT NULL, `position` INTEGER NOT NULL, " +
            "`rest_seconds` INTEGER, FOREIGN KEY(`day_id`) REFERENCES `routine_day`(`id`) ON UPDATE NO ACTION " +
            "ON DELETE CASCADE , FOREIGN KEY(`exercise_id`) REFERENCES `exercise`(`id`) ON UPDATE NO ACTION " +
            "ON DELETE RESTRICT )"
        )
        db.execSQL(
          "INSERT INTO `_new_routine_exercise` (`id`, `day_id`, `exercise_id`, `position`, `rest_seconds`) " +
            "SELECT `id`, `day_id`, `exercise_id`, `position`, `rest_seconds` FROM `routine_exercise`"
        )
        db.execSQL("DROP TABLE `routine_exercise`")
        db.execSQL("ALTER TABLE `_new_routine_exercise` RENAME TO `routine_exercise`")
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_routine_exercise_day_id` ON `routine_exercise` (`day_id`)"
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_routine_exercise_exercise_id` ON `routine_exercise` (`exercise_id`)"
        )
        db.checkForeignKeys("routine_exercise")
        db.checkForeignKeys("routine_set_group")
      }
    }

  val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)

  /** Falha a migração (e o Room desfaz a transação) se alguma linha de [table] aponta para o nada. */
  private fun SupportSQLiteDatabase.checkForeignKeys(table: String) {
    query("PRAGMA foreign_key_check(`$table`)").use { cursor ->
      check(cursor.count == 0) { "Migração deixou referências quebradas em $table" }
    }
  }
}
