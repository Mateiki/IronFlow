package com.example.ironflow.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Exercício da biblioteca. Pré-carregados têm `builtin_key` (o nome vem do catálogo); os
 * personalizados têm `name`. Exercícios nunca são apagados, só arquivados.
 */
@Entity(tableName = "exercise", indices = [Index(value = ["builtin_key"], unique = true)])
data class ExerciseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  @ColumnInfo(name = "builtin_key") val builtinKey: String?,
  val name: String?,
  @ColumnInfo(name = "muscle_group") val muscleGroup: String,
  val equipment: String,
  @ColumnInfo(name = "is_archived", defaultValue = "0") val isArchived: Boolean = false,
)
