package com.example.ironflow.core.database.seed

import androidx.annotation.StringRes
import com.example.ironflow.R
import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.Equipment.BARBELL
import com.example.ironflow.core.model.Equipment.BODYWEIGHT
import com.example.ironflow.core.model.Equipment.CABLE
import com.example.ironflow.core.model.Equipment.DUMBBELL
import com.example.ironflow.core.model.Equipment.MACHINE
import com.example.ironflow.core.model.MuscleGroup
import com.example.ironflow.core.model.MuscleGroup.BACK
import com.example.ironflow.core.model.MuscleGroup.BICEPS
import com.example.ironflow.core.model.MuscleGroup.CALVES
import com.example.ironflow.core.model.MuscleGroup.CHEST
import com.example.ironflow.core.model.MuscleGroup.CORE
import com.example.ironflow.core.model.MuscleGroup.GLUTES
import com.example.ironflow.core.model.MuscleGroup.HAMSTRINGS
import com.example.ironflow.core.model.MuscleGroup.QUADRICEPS
import com.example.ironflow.core.model.MuscleGroup.SHOULDERS
import com.example.ironflow.core.model.MuscleGroup.TRICEPS

/**
 * Exercício pré-carregado.
 *
 * @property key chave estável gravada no banco (`builtin_key`).
 * @property shareId ID numérico estável usado no código de compartilhamento.
 * @property nameRes nome traduzido.
 */
data class BuiltinExercise(
  val key: String,
  val shareId: Int,
  @param:StringRes val nameRes: Int,
  val muscleGroup: MuscleGroup,
  val equipment: Equipment,
)

/**
 * Catálogo de exercícios pré-carregados (CLAUDE.md §5).
 *
 * Regras: chaves e IDs **nunca** são renomeados nem reutilizados. Exercício novo entra no fim
 * da lista com o próximo ID livre. Ao alterar o catálogo, incremente [VERSION] para que o seed
 * rode de novo nos aparelhos.
 */
object BuiltinExercises {
  const val VERSION = 1

  val all: List<BuiltinExercise> =
    listOf(
      // Peito
      BuiltinExercise("bench_press_barbell", 1, R.string.exercise_bench_press_barbell, CHEST, BARBELL),
      BuiltinExercise("incline_bench_press_barbell", 2, R.string.exercise_incline_bench_press_barbell, CHEST, BARBELL),
      BuiltinExercise("bench_press_dumbbell", 3, R.string.exercise_bench_press_dumbbell, CHEST, DUMBBELL),
      BuiltinExercise("incline_bench_press_dumbbell", 4, R.string.exercise_incline_bench_press_dumbbell, CHEST, DUMBBELL),
      BuiltinExercise("chest_fly_dumbbell", 5, R.string.exercise_chest_fly_dumbbell, CHEST, DUMBBELL),
      BuiltinExercise("chest_fly_machine", 6, R.string.exercise_chest_fly_machine, CHEST, MACHINE),
      BuiltinExercise("cable_crossover", 7, R.string.exercise_cable_crossover, CHEST, CABLE),
      BuiltinExercise("push_up", 8, R.string.exercise_push_up, CHEST, BODYWEIGHT),
      BuiltinExercise("dip", 9, R.string.exercise_dip, CHEST, BODYWEIGHT),
      BuiltinExercise("chest_press_machine", 10, R.string.exercise_chest_press_machine, CHEST, MACHINE),
      // Costas
      BuiltinExercise("deadlift_barbell", 11, R.string.exercise_deadlift_barbell, BACK, BARBELL),
      BuiltinExercise("pull_up", 12, R.string.exercise_pull_up, BACK, BODYWEIGHT),
      BuiltinExercise("lat_pulldown", 13, R.string.exercise_lat_pulldown, BACK, CABLE),
      BuiltinExercise("bent_over_row_barbell", 14, R.string.exercise_bent_over_row_barbell, BACK, BARBELL),
      BuiltinExercise("one_arm_row_dumbbell", 15, R.string.exercise_one_arm_row_dumbbell, BACK, DUMBBELL),
      BuiltinExercise("seated_cable_row", 16, R.string.exercise_seated_cable_row, BACK, CABLE),
      BuiltinExercise("t_bar_row", 17, R.string.exercise_t_bar_row, BACK, MACHINE),
      BuiltinExercise("back_extension", 18, R.string.exercise_back_extension, BACK, BODYWEIGHT),
      BuiltinExercise("shrug_dumbbell", 19, R.string.exercise_shrug_dumbbell, BACK, DUMBBELL),
      // Ombros
      BuiltinExercise("overhead_press_barbell", 20, R.string.exercise_overhead_press_barbell, SHOULDERS, BARBELL),
      BuiltinExercise("shoulder_press_dumbbell", 21, R.string.exercise_shoulder_press_dumbbell, SHOULDERS, DUMBBELL),
      BuiltinExercise("lateral_raise_dumbbell", 22, R.string.exercise_lateral_raise_dumbbell, SHOULDERS, DUMBBELL),
      BuiltinExercise("front_raise_dumbbell", 23, R.string.exercise_front_raise_dumbbell, SHOULDERS, DUMBBELL),
      BuiltinExercise("rear_delt_fly_machine", 24, R.string.exercise_rear_delt_fly_machine, SHOULDERS, MACHINE),
      BuiltinExercise("face_pull", 25, R.string.exercise_face_pull, SHOULDERS, CABLE),
      // Bíceps
      BuiltinExercise("biceps_curl_barbell", 26, R.string.exercise_biceps_curl_barbell, BICEPS, BARBELL),
      BuiltinExercise("biceps_curl_dumbbell", 27, R.string.exercise_biceps_curl_dumbbell, BICEPS, DUMBBELL),
      BuiltinExercise("hammer_curl_dumbbell", 28, R.string.exercise_hammer_curl_dumbbell, BICEPS, DUMBBELL),
      BuiltinExercise("preacher_curl", 29, R.string.exercise_preacher_curl, BICEPS, BARBELL),
      BuiltinExercise("cable_curl", 30, R.string.exercise_cable_curl, BICEPS, CABLE),
      // Tríceps
      BuiltinExercise("triceps_pushdown", 31, R.string.exercise_triceps_pushdown, TRICEPS, CABLE),
      BuiltinExercise("overhead_triceps_extension_dumbbell", 32, R.string.exercise_overhead_triceps_extension_dumbbell, TRICEPS, DUMBBELL),
      BuiltinExercise("skull_crusher", 33, R.string.exercise_skull_crusher, TRICEPS, BARBELL),
      BuiltinExercise("close_grip_bench_press", 34, R.string.exercise_close_grip_bench_press, TRICEPS, BARBELL),
      // Pernas
      BuiltinExercise("squat_barbell", 35, R.string.exercise_squat_barbell, QUADRICEPS, BARBELL),
      BuiltinExercise("front_squat_barbell", 36, R.string.exercise_front_squat_barbell, QUADRICEPS, BARBELL),
      BuiltinExercise("leg_press", 37, R.string.exercise_leg_press, QUADRICEPS, MACHINE),
      BuiltinExercise("leg_extension", 38, R.string.exercise_leg_extension, QUADRICEPS, MACHINE),
      BuiltinExercise("lunge_dumbbell", 39, R.string.exercise_lunge_dumbbell, QUADRICEPS, DUMBBELL),
      BuiltinExercise("bulgarian_split_squat", 40, R.string.exercise_bulgarian_split_squat, QUADRICEPS, DUMBBELL),
      BuiltinExercise("hack_squat", 41, R.string.exercise_hack_squat, QUADRICEPS, MACHINE),
      BuiltinExercise("romanian_deadlift_barbell", 42, R.string.exercise_romanian_deadlift_barbell, HAMSTRINGS, BARBELL),
      BuiltinExercise("lying_leg_curl", 43, R.string.exercise_lying_leg_curl, HAMSTRINGS, MACHINE),
      BuiltinExercise("seated_leg_curl", 44, R.string.exercise_seated_leg_curl, HAMSTRINGS, MACHINE),
      BuiltinExercise("hip_thrust_barbell", 45, R.string.exercise_hip_thrust_barbell, GLUTES, BARBELL),
      BuiltinExercise("hip_abduction_machine", 46, R.string.exercise_hip_abduction_machine, GLUTES, MACHINE),
      BuiltinExercise("standing_calf_raise", 47, R.string.exercise_standing_calf_raise, CALVES, MACHINE),
      BuiltinExercise("seated_calf_raise", 48, R.string.exercise_seated_calf_raise, CALVES, MACHINE),
      // Core
      BuiltinExercise("plank", 49, R.string.exercise_plank, CORE, BODYWEIGHT),
      BuiltinExercise("crunch", 50, R.string.exercise_crunch, CORE, BODYWEIGHT),
      BuiltinExercise("hanging_leg_raise", 51, R.string.exercise_hanging_leg_raise, CORE, BODYWEIGHT),
      BuiltinExercise("cable_crunch", 52, R.string.exercise_cable_crunch, CORE, CABLE),
    )

  private val byKey: Map<String, BuiltinExercise> = all.associateBy { it.key }
  private val byShareId: Map<Int, BuiltinExercise> = all.associateBy { it.shareId }

  fun byKey(key: String): BuiltinExercise? = byKey[key]

  /** Exercício pelo ID do código de compartilhamento; nulo se o código vem de um catálogo mais novo. */
  fun byShareId(shareId: Int): BuiltinExercise? = byShareId[shareId]
}
