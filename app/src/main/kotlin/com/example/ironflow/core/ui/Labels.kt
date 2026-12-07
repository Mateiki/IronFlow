package com.example.ironflow.core.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.example.ironflow.R
import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.MuscleGroup
import com.example.ironflow.core.util.Weight
import com.example.ironflow.core.util.WeightUnit
import java.util.Locale

@StringRes
fun MuscleGroup.labelRes(): Int =
  when (this) {
    MuscleGroup.CHEST -> R.string.muscle_chest
    MuscleGroup.BACK -> R.string.muscle_back
    MuscleGroup.SHOULDERS -> R.string.muscle_shoulders
    MuscleGroup.BICEPS -> R.string.muscle_biceps
    MuscleGroup.TRICEPS -> R.string.muscle_triceps
    MuscleGroup.FOREARMS -> R.string.muscle_forearms
    MuscleGroup.QUADRICEPS -> R.string.muscle_quadriceps
    MuscleGroup.HAMSTRINGS -> R.string.muscle_hamstrings
    MuscleGroup.GLUTES -> R.string.muscle_glutes
    MuscleGroup.CALVES -> R.string.muscle_calves
    MuscleGroup.CORE -> R.string.muscle_core
    MuscleGroup.FULL_BODY -> R.string.muscle_full_body
    MuscleGroup.OTHER -> R.string.muscle_other
  }

@StringRes
fun Equipment.labelRes(): Int =
  when (this) {
    Equipment.BARBELL -> R.string.equipment_barbell
    Equipment.DUMBBELL -> R.string.equipment_dumbbell
    Equipment.MACHINE -> R.string.equipment_machine
    Equipment.CABLE -> R.string.equipment_cable
    Equipment.BODYWEIGHT -> R.string.equipment_bodyweight
    Equipment.KETTLEBELL -> R.string.equipment_kettlebell
    Equipment.BAND -> R.string.equipment_band
    Equipment.OTHER -> R.string.equipment_other
  }

@StringRes
fun WeightUnit.symbolRes(): Int =
  when (this) {
    WeightUnit.KG -> R.string.unit_kg
    WeightUnit.LB -> R.string.unit_lb
  }

/** Locale atual da UI, que acompanha a troca de idioma do app. */
@Composable
@ReadOnlyComposable
fun currentLocale(): Locale = LocalLocale.current.platformLocale

/** "62,5 kg" no locale atual. */
@Composable
fun formatWeight(grams: Int, unit: WeightUnit): String =
  stringResource(R.string.target_weight, Weight.format(grams, unit, currentLocale()), stringResource(unit.symbolRes()))

/** Resumo do alvo: "3 × 8–12 · 60 kg · descanso 90 s". */
@Composable
fun formatTarget(target: ExerciseTarget, unit: WeightUnit): String {
  val parts = buildList {
    add(
      if (target.repsMin == target.repsMax) {
        stringResource(R.string.target_sets_reps_fixed, target.sets, target.repsMin)
      } else {
        stringResource(R.string.target_sets_reps, target.sets, target.repsMin, target.repsMax)
      }
    )
    target.weightGrams?.let { add(formatWeight(it, unit)) }
    target.restSeconds?.let { add(stringResource(R.string.target_rest, it)) }
  }
  return parts.joinToString(stringResource(R.string.target_separator))
}
