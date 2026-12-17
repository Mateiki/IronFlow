package com.example.ironflow.domain.sharecode

import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.MuscleGroup
import com.example.ironflow.core.model.SetGroup

/** Plano de exemplo dos testes: pré-carregados, um personalizado repetido em dois dias, aquecimento, carga nula e faixa de reps. */
object ShareCodeSamples {
  val crossover = SharedExerciseRef.Custom("Crucifixo na polia alta", MuscleGroup.CHEST, Equipment.CABLE)

  val plan =
    SharedPlan(
      name = "Push Pull Legs",
      days =
        listOf(
          SharedDay(
            "Treino A",
            listOf(
              SharedExercise(
                SharedExerciseRef.Builtin(1),
                listOf(SetGroup(1, 12, 12, 30_000, isWarmup = true), SetGroup(3, 8, 8, 60_000)),
              ),
              SharedExercise(crossover, listOf(SetGroup(3, 10, 12, null))),
            ),
          ),
          SharedDay(
            "Treino B",
            listOf(
              SharedExercise(crossover, listOf(SetGroup(2, 15, 15, 12_500))),
              SharedExercise(SharedExerciseRef.Builtin(45), listOf(SetGroup(4, 6, 8, 102_500))),
            ),
          ),
        ),
    )
}
