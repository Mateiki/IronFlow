package com.example.ironflow.core.util

/** Fonte de tempo injetável, para testes determinísticos. */
fun interface TimeProvider {
  /** Epoch millis (UTC). */
  fun nowMillis(): Long
}

object SystemTimeProvider : TimeProvider {
  override fun nowMillis(): Long = System.currentTimeMillis()
}
