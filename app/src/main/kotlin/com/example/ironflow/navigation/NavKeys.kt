package com.example.ironflow.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// Destinos do app. Argumentos levam só IDs, nunca objetos inteiros (CLAUDE.md §4).

@Serializable data object RoutinesKey : NavKey

@Serializable data class RoutineEditorKey(val routineId: Long) : NavKey

@Serializable data object ExercisesKey : NavKey

/** Biblioteca de exercícios em modo de escolha, para adicionar ao dia [dayId] da rotina. */
@Serializable data class ExercisePickerKey(val dayId: Long) : NavKey

@Serializable data object SettingsKey : NavKey

@Serializable data object CalendarKey : NavKey

/** Explicação da progressão de carga, aberta pelo "?" nos Ajustes. */
@Serializable data object ProgressionHelpKey : NavKey

/** Importar uma divisão por código de compartilhamento. O texto colado fica no ViewModel da tela. */
@Serializable data object ImportCodeKey : NavKey
