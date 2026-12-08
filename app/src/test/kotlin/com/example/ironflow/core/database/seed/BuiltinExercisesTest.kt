package com.example.ironflow.core.database.seed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Invariantes do catálogo: chaves e IDs são permanentes (CLAUDE.md §5 e §7). */
class BuiltinExercisesTest {
  private val all = BuiltinExercises.all

  @Test
  fun keysAreUniqueAndSnakeCase() {
    assertEquals(all.size, all.map { it.key }.toSet().size)
    all.forEach { assertTrue("chave inválida: ${it.key}", it.key.matches(Regex("[a-z0-9]+(_[a-z0-9]+)*"))) }
  }

  @Test
  fun shareIdsAreUniqueAndPositive() {
    assertEquals(all.size, all.map { it.shareId }.toSet().size)
    assertTrue(all.all { it.shareId > 0 })
  }

  @Test
  fun nameResourcesAreUnique() {
    assertEquals(all.size, all.map { it.nameRes }.toSet().size)
  }

  @Test
  fun firstIdsNeverChange() {
    // Códigos de compartilhamento já enviados dependem destes IDs.
    assertEquals(1, BuiltinExercises.byKey("bench_press_barbell")?.shareId)
    assertEquals(35, BuiltinExercises.byKey("squat_barbell")?.shareId)
    assertEquals(52, BuiltinExercises.byKey("cable_crunch")?.shareId)
  }
}
