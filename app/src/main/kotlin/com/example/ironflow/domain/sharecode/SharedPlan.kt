package com.example.ironflow.domain.sharecode

import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.MuscleGroup
import com.example.ironflow.core.model.SetGroup

/**
 * Divisão como ela viaja no código de compartilhamento (CLAUDE.md §7). Leva o que define o treino
 * (dias, exercícios e grupos de séries com carga) e deixa de fora o que é de quem enviou: histórico,
 * contagem da progressão de carga e descanso.
 */
data class SharedPlan(val name: String, val days: List<SharedDay>)

data class SharedDay(val name: String, val exercises: List<SharedExercise>)

/** Exercício de um dia, com os grupos de séries do alvo em ordem (aquecimento incluído). */
data class SharedExercise(val exercise: SharedExerciseRef, val groups: List<SetGroup>)

sealed interface SharedExerciseRef {
  /** Pré-carregado, pelo ID numérico estável do catálogo (`BuiltinExercise.shareId`). */
  data class Builtin(val shareId: Int) : SharedExerciseRef

  /** Personalizado: não existe no outro aparelho, então vai com nome, grupo muscular e equipamento. */
  data class Custom(val name: String, val muscleGroup: MuscleGroup, val equipment: Equipment) :
    SharedExerciseRef
}
