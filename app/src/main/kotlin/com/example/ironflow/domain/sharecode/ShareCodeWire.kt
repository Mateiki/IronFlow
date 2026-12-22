@file:OptIn(ExperimentalSerializationApi::class)

package com.example.ironflow.domain.sharecode

import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.MuscleGroup
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Formato da versão 1 do código (CLAUDE.md §7). Códigos enviados vivem para sempre nas conversas:
// números de campo nunca mudam nem são reaproveitados. Campo novo entra com número novo e valor
// padrão (os decodificadores antigos ignoram o que não conhecem). Mudança incompatível = IF2.
// Todo campo tem valor padrão: o ProtoBuf omite o que for igual ao padrão, e a validação de
// ShareCodeCodec recusa o que faltar.

@Serializable
internal data class PlanV1(
  @ProtoNumber(1) val name: String = "",
  @ProtoNumber(2) val days: List<DayV1> = emptyList(),
  /** Personalizados usados no plano, uma vez cada; os dias apontam para eles por posição. */
  @ProtoNumber(3) val customExercises: List<CustomExerciseV1> = emptyList(),
)

@Serializable
internal data class DayV1(
  @ProtoNumber(1) val name: String = "",
  @ProtoNumber(2) val exercises: List<DayExerciseV1> = emptyList(),
)

/** Exatamente um de [builtinId] (ID do catálogo) ou [customIndex] (posição em `customExercises`, a partir de 1). */
@Serializable
internal data class DayExerciseV1(
  @ProtoNumber(1) val builtinId: Int = 0,
  @ProtoNumber(2) val customIndex: Int = 0,
  @ProtoNumber(3) val groups: List<SetGroupV1> = emptyList(),
)

/** [weightGrams] nulo = sem carga definida. */
@Serializable
internal data class SetGroupV1(
  @ProtoNumber(1) val sets: Int = 0,
  @ProtoNumber(2) val repsMin: Int = 0,
  @ProtoNumber(3) val repsMax: Int = 0,
  @ProtoNumber(4) val weightGrams: Int? = null,
  @ProtoNumber(5) val warmup: Boolean = false,
)

@Serializable
internal data class CustomExerciseV1(
  @ProtoNumber(1) val name: String = "",
  @ProtoNumber(2) val muscleGroup: Int = 0,
  @ProtoNumber(3) val equipment: Int = 0,
)

// IDs fixos no código, independentes da ordem das constantes. Nunca mude um número existente;
// constante nova ganha o próximo número livre. ID desconhecido (de um app mais novo) vira OTHER.

internal fun MuscleGroup.wireId(): Int =
  when (this) {
    MuscleGroup.CHEST -> 1
    MuscleGroup.BACK -> 2
    MuscleGroup.SHOULDERS -> 3
    MuscleGroup.BICEPS -> 4
    MuscleGroup.TRICEPS -> 5
    MuscleGroup.FOREARMS -> 6
    MuscleGroup.QUADRICEPS -> 7
    MuscleGroup.HAMSTRINGS -> 8
    MuscleGroup.GLUTES -> 9
    MuscleGroup.CALVES -> 10
    MuscleGroup.CORE -> 11
    MuscleGroup.FULL_BODY -> 12
    MuscleGroup.OTHER -> 13
  }

internal fun muscleGroupOfWireId(id: Int): MuscleGroup =
  MuscleGroup.entries.firstOrNull { it.wireId() == id } ?: MuscleGroup.OTHER

internal fun Equipment.wireId(): Int =
  when (this) {
    Equipment.BARBELL -> 1
    Equipment.DUMBBELL -> 2
    Equipment.MACHINE -> 3
    Equipment.CABLE -> 4
    Equipment.BODYWEIGHT -> 5
    Equipment.KETTLEBELL -> 6
    Equipment.BAND -> 7
    Equipment.OTHER -> 8
  }

internal fun equipmentOfWireId(id: Int): Equipment = Equipment.entries.firstOrNull { it.wireId() == id } ?: Equipment.OTHER
