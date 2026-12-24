@file:OptIn(ExperimentalSerializationApi::class)

package com.example.ironflow.domain.sharecode

import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.MuscleGroup
import com.example.ironflow.core.model.SetGroup
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareCodeCodecTest {
  private fun decodedPlan(text: String): SharedPlan {
    val result = ShareCodeCodec.decode(text)
    assertTrue("esperava sucesso, veio $result", result is ShareCodeResult.Success)
    return (result as ShareCodeResult.Success).plan
  }

  private fun assertError(expected: ShareCodeError, text: String) =
    assertEquals(ShareCodeResult.Failure(expected), ShareCodeCodec.decode(text))

  private fun v1Code(plan: PlanV1): String = "IF1-" + ShareCodeCodec.pack(ProtoBuf.encodeToByteArray(PlanV1.serializer(), plan))

  private fun planWithGroup(group: SetGroupV1) =
    PlanV1(name = "X", days = listOf(DayV1("A", listOf(DayExerciseV1(builtinId = 1, groups = listOf(group))))))

  @Test
  fun roundTrip_keepsDaysExercisesAndGroups() {
    assertEquals(ShareCodeSamples.plan, decodedPlan(ShareCodeCodec.encode(ShareCodeSamples.plan)))
  }

  @Test
  fun encode_hasVersionPrefixAndUrlSafeCharactersOnly() {
    val code = ShareCodeCodec.encode(ShareCodeSamples.plan)
    assertTrue(code, code.startsWith("IF1-"))
    assertTrue(code, code.removePrefix("IF1-").all { it.isLetterOrDigit() || it == '-' || it == '_' })
  }

  @Test
  fun encode_sendsACustomExerciseUsedInTwoDaysOnce() {
    val wire = ShareCodeSamples.plan.toWire()
    assertEquals(listOf(CustomExerciseV1("Crucifixo na polia alta", muscleGroup = 1, equipment = 4)), wire.customExercises)
    assertEquals(1, wire.days[0].exercises[1].customIndex)
    assertEquals(1, wire.days[1].exercises[0].customIndex)
  }

  /**
   * Código gerado pela versão 1 em 2026-12-17. Nunca altere: se este teste falhar, o app deixou de
   * ler códigos que já estão nas conversas (CLAUDE.md §7).
   */
  @Test
  fun decode_v1SampleCode_staysReadable() {
    val sample =
      "IF1-4-ILKC3OUAgozclR8ElNLxYy4eIIKUrNzMtXcBSS4WCU4uFgFOCR4FHY8IpRg1GKi4NZgEOCQ-HBFWYhLgFGKTYgn0uCR0gTrstJiB" +
        "cozsnBJMAvwa9wJVGIj0MXqI1FgA2o7ckCNilZLnHnotLkzLTMinyFvESFgvyczESFxJySRAFGCRYAb-mKLw"
    assertEquals(ShareCodeSamples.plan, decodedPlan(sample))
  }

  @Test
  fun decode_findsTheCodeInsideTheWholeMessage() {
    val code = ShareCodeCodec.encode(ShareCodeSamples.plan)
    val message = "Divisão do IronFlow: Push Pull Legs\nPara importar, copie esta mensagem.\n\n$code\n"
    assertEquals(ShareCodeSamples.plan, decodedPlan(message))
    assertEquals(ShareCodeSamples.plan, decodedPlan("($code)."))
  }

  @Test
  fun decode_textWithoutCode_isNotFound() {
    assertError(ShareCodeError.NOT_FOUND, "")
    assertError(ShareCodeError.NOT_FOUND, "bora treinar")
    // "IF" colado em outra palavra não é o começo de um código.
    assertError(ShareCodeError.NOT_FOUND, "GIF1-abc")
  }

  @Test
  fun decode_newerVersion_asksToUpdate() {
    assertError(ShareCodeError.NEWER_VERSION, "IF2-AAAA")
    assertError(ShareCodeError.NEWER_VERSION, "IF999999999-")
  }

  @Test
  fun decode_alteredOrTruncatedCode_isInvalid() {
    val code = ShareCodeCodec.encode(ShareCodeSamples.plan)
    val middle = code.length / 2
    val altered = code.substring(0, middle) + (if (code[middle] == 'A') 'B' else 'A') + code.substring(middle + 1)
    assertError(ShareCodeError.INVALID, altered)
    assertError(ShareCodeError.INVALID, code.dropLast(5))
    assertError(ShareCodeError.INVALID, code.take(10))
  }

  @Test
  fun decode_garbage_neverThrows() {
    listOf("IF1-", "IF1-A", "IF1-AAAA", "IF1-____________", "IF0-AAAA", "IF1-" + "A".repeat(70_000))
      .forEach { assertError(ShareCodeError.INVALID, it) }
    // Base64, CRC e Deflate certos, mas a mensagem vem vazia (divisão sem nome).
    assertError(ShareCodeError.INVALID, "IF1-" + ShareCodeCodec.pack(ByteArray(0)))
  }

  @Test
  fun decode_ignoresFieldsFromNewerApps() {
    val future =
      PlanV1Future(
        name = "Full body",
        days = listOf(DayV1("A", listOf(DayExerciseV1(builtinId = 7, groups = listOf(SetGroupV1(3, 8, 8)))))),
        progressionHint = 42,
      )
    val code = "IF1-" + ShareCodeCodec.pack(ProtoBuf.encodeToByteArray(PlanV1Future.serializer(), future))
    val plan = decodedPlan(code)
    assertEquals("Full body", plan.name)
    assertEquals(SharedExerciseRef.Builtin(7), plan.days.single().exercises.single().exercise)
  }

  @Test
  fun decode_keepsNamesInUtf8() {
    val plan =
      SharedPlan(
        "Força — São Paulo 💪",
        listOf(
          SharedDay(
            "Dia ç",
            listOf(
              SharedExercise(
                SharedExerciseRef.Custom("Agachamento búlgaro", MuscleGroup.QUADRICEPS, Equipment.DUMBBELL),
                listOf(SetGroup()),
              )
            ),
          )
        ),
      )
    assertEquals(plan, decodedPlan(ShareCodeCodec.encode(plan)))
  }

  @Test
  fun decode_allowsAnEmptySplit() {
    val plan = SharedPlan("Vazia", emptyList())
    assertEquals(plan, decodedPlan(ShareCodeCodec.encode(plan)))
  }

  @Test
  fun decode_contentOutsideTheFormat_isInvalid() {
    // Nome da divisão vazio.
    assertError(ShareCodeError.INVALID, v1Code(PlanV1(name = " ")))
    // Exercício com as duas referências, ou com nenhuma.
    assertError(
      ShareCodeError.INVALID,
      v1Code(
        PlanV1(
          name = "X",
          days = listOf(DayV1("A", listOf(DayExerciseV1(builtinId = 1, customIndex = 1, groups = listOf(SetGroupV1(3, 8, 8)))))),
          customExercises = listOf(CustomExerciseV1("Y")),
        )
      ),
    )
    assertError(
      ShareCodeError.INVALID,
      v1Code(PlanV1(name = "X", days = listOf(DayV1("A", listOf(DayExerciseV1(groups = listOf(SetGroupV1(3, 8, 8)))))))),
    )
    // Personalizado que não existe na lista.
    assertError(
      ShareCodeError.INVALID,
      v1Code(PlanV1(name = "X", days = listOf(DayV1("A", listOf(DayExerciseV1(customIndex = 2, groups = listOf(SetGroupV1(3, 8, 8)))))))),
    )
    // Exercício sem grupos de séries.
    assertError(ShareCodeError.INVALID, v1Code(PlanV1(name = "X", days = listOf(DayV1("A", listOf(DayExerciseV1(builtinId = 1)))))))
    // Grupos fora dos intervalos do app.
    assertError(ShareCodeError.INVALID, v1Code(planWithGroup(SetGroupV1(sets = 0, repsMin = 8, repsMax = 8))))
    assertError(ShareCodeError.INVALID, v1Code(planWithGroup(SetGroupV1(sets = 3, repsMin = 12, repsMax = 8))))
    assertError(ShareCodeError.INVALID, v1Code(planWithGroup(SetGroupV1(3, 8, 8, weightGrams = -1))))
    assertError(ShareCodeError.INVALID, v1Code(planWithGroup(SetGroupV1(3, 8, 8, weightGrams = 1_000_001))))
  }

  @Test
  fun decode_beyondTheLimits_isInvalid() {
    val day = DayV1("A", listOf(DayExerciseV1(builtinId = 1, groups = listOf(SetGroupV1(3, 8, 8)))))
    assertError(ShareCodeError.INVALID, v1Code(PlanV1(name = "X", days = List(ShareCodeCodec.MAX_DAYS + 1) { day })))
    assertError(ShareCodeError.INVALID, v1Code(PlanV1(name = "X".repeat(ShareCodeCodec.MAX_NAME_CHARS + 1))))
    assertEquals(
      ShareCodeCodec.MAX_DAYS,
      decodedPlan(v1Code(PlanV1(name = "X", days = List(ShareCodeCodec.MAX_DAYS) { day }))).days.size,
    )
  }

  @Test
  fun decode_unknownMuscleGroupOrEquipment_becomesOther() {
    val plan =
      decodedPlan(
        v1Code(
          PlanV1(
            name = "X",
            days = listOf(DayV1("A", listOf(DayExerciseV1(customIndex = 1, groups = listOf(SetGroupV1(3, 8, 8)))))),
            customExercises = listOf(CustomExerciseV1("Novo", muscleGroup = 99, equipment = 0)),
          )
        )
      )
    assertEquals(
      SharedExerciseRef.Custom("Novo", MuscleGroup.OTHER, Equipment.OTHER),
      plan.days.single().exercises.single().exercise,
    )
  }

  @Test
  fun wireIds_areFixedAndUnique() {
    assertEquals(MuscleGroup.entries.size, MuscleGroup.entries.map { it.wireId() }.toSet().size)
    assertEquals(Equipment.entries.size, Equipment.entries.map { it.wireId() }.toSet().size)
    // Números já publicados: nunca mudam.
    assertEquals(1, MuscleGroup.CHEST.wireId())
    assertEquals(13, MuscleGroup.OTHER.wireId())
    assertEquals(1, Equipment.BARBELL.wireId())
    assertEquals(8, Equipment.OTHER.wireId())
    MuscleGroup.entries.forEach { assertEquals(it, muscleGroupOfWireId(it.wireId())) }
    Equipment.entries.forEach { assertEquals(it, equipmentOfWireId(it.wireId())) }
  }
}

/** Versão 1 com um campo que só um app futuro conhece. */
@Serializable
private data class PlanV1Future(
  @ProtoNumber(1) val name: String = "",
  @ProtoNumber(2) val days: List<DayV1> = emptyList(),
  @ProtoNumber(3) val customExercises: List<CustomExerciseV1> = emptyList(),
  @ProtoNumber(15) val progressionHint: Int = 0,
)
