package com.example.ironflow.core.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TextNormalizationTest {
  @Test
  fun removesAccentsAndCase() {
    assertEquals("triceps frances", "  Tríceps Francês ".normalizedForSearch())
    assertEquals("panturrilha em pe", "Panturrilha em pé".normalizedForSearch())
  }
}
