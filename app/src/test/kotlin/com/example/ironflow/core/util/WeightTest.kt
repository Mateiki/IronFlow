package com.example.ironflow.core.util

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeightTest {
  private val ptBr = Locale.forLanguageTag("pt-BR")

  @Test
  fun format_kg_usesLocaleDecimalSeparator() {
    assertEquals("62,5", Weight.format(62_500, WeightUnit.KG, ptBr))
    assertEquals("62.5", Weight.format(62_500, WeightUnit.KG, Locale.US))
  }

  @Test
  fun format_kg_dropsTrailingZerosAndKeepsTwoDecimals() {
    assertEquals("60", Weight.format(60_000, WeightUnit.KG, ptBr))
    assertEquals("61,25", Weight.format(61_250, WeightUnit.KG, ptBr))
    assertEquals("1000", Weight.format(1_000_000, WeightUnit.KG, ptBr))
  }

  @Test
  fun lb_roundTripsThroughGrams() {
    val grams = Weight.toGrams(135.0, WeightUnit.LB)
    assertEquals(61_235, grams)
    assertEquals("135", Weight.format(grams, WeightUnit.LB, Locale.US))
    assertEquals("132.5", Weight.format(Weight.toGrams(132.5, WeightUnit.LB), WeightUnit.LB, Locale.US))
  }

  @Test
  fun parse_acceptsCommaAndDot() {
    assertEquals(62_500, Weight.parse("62,5", WeightUnit.KG))
    assertEquals(62_500, Weight.parse(" 62.5 ", WeightUnit.KG))
    assertEquals(0, Weight.parse("0", WeightUnit.KG))
    assertEquals(45_359, Weight.parse("100", WeightUnit.LB))
  }

  @Test
  fun parse_rejectsInvalidInput() {
    assertNull(Weight.parse("", WeightUnit.KG))
    assertNull(Weight.parse("abc", WeightUnit.KG))
    assertNull(Weight.parse("-5", WeightUnit.KG))
    assertNull(Weight.parse("1,2,3", WeightUnit.KG))
    assertNull(Weight.parse("1.000,5", WeightUnit.KG))
    assertNull(Weight.parse("NaN", WeightUnit.KG))
    assertNull(Weight.parse("1000.5", WeightUnit.KG))
  }

  @Test
  fun defaultUnit_isPoundsOnlyInTheUs() {
    assertEquals(WeightUnit.LB, WeightUnit.defaultFor(Locale.US))
    assertEquals(WeightUnit.KG, WeightUnit.defaultFor(ptBr))
    assertEquals(WeightUnit.KG, WeightUnit.defaultFor(Locale.UK))
  }
}
