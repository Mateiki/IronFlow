package com.example.ironflow.feature.routines

import org.junit.Assert.assertEquals
import org.junit.Test

class DayNamesTest {
  @Test
  fun lettersThenNumbers() {
    assertEquals("A", suggestedDayName(0))
    assertEquals("C", suggestedDayName(2))
    assertEquals("Z", suggestedDayName(25))
    assertEquals("27", suggestedDayName(26))
  }
}
