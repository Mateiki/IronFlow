package com.example.ironflow.core.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Fonte de tempo injetável, para testes determinísticos. */
fun interface TimeProvider {
  /** Epoch millis (UTC). */
  fun nowMillis(): Long

  /** Fuso usado para transformar instantes em datas do calendário. */
  fun zone(): ZoneId = ZoneId.systemDefault()
}

object SystemTimeProvider : TimeProvider {
  override fun nowMillis(): Long = System.currentTimeMillis()
}

/** Data de hoje no fuso do aparelho. */
fun TimeProvider.today(): LocalDate = WorkoutDates.toDate(nowMillis(), zone())

/**
 * Conversão entre datas do calendário e o epoch millis guardado no banco (CLAUDE.md §5). Um treino
 * realizado guarda o meio-dia da data: trocar de fuso (até 12 h) não muda o dia em que ele aparece.
 */
object WorkoutDates {
  fun toMillis(date: LocalDate, zone: ZoneId): Long =
    date.atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli()

  fun startOfDayMillis(date: LocalDate, zone: ZoneId): Long =
    date.atStartOfDay(zone).toInstant().toEpochMilli()

  fun toDate(millis: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
}
