@file:OptIn(ExperimentalSerializationApi::class)

package com.example.ironflow.domain.sharecode

import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.SetGroup
import com.example.ironflow.core.util.Weight
import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.io.encoding.Base64
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf

/** Resultado da leitura de um código. */
sealed interface ShareCodeResult {
  data class Success(val plan: SharedPlan) : ShareCodeResult

  data class Failure(val error: ShareCodeError) : ShareCodeResult
}

enum class ShareCodeError {
  /** O texto não tem nada no formato `IF<versão>-…`. */
  NOT_FOUND,

  /** Código cortado, alterado ou montado à mão: Base64, CRC, Deflate ou conteúdo inválido. */
  INVALID,

  /** Versão do formato mais nova que a deste app. */
  NEWER_VERSION,
}

/**
 * Código de compartilhamento de divisões (CLAUDE.md §7):
 * ```
 * IF1-<Base64URL sem padding de ( Deflate(ProtoBuf(plano)) + CRC-32 )>
 * ```
 * O Deflate é cru (sem cabeçalho zlib) e o CRC-32 cobre os bytes comprimidos, em 4 bytes big-endian.
 * O formato da versão 1 está em `ShareCodeWire.kt`.
 *
 * Compatibilidade para sempre: códigos enviados vivem nas conversas, então [decode] aceita todas as
 * versões já publicadas, cada uma com códigos de exemplo fixos nos testes. Kotlin puro: roda na JVM.
 */
object ShareCodeCodec {
  /** Versão que [encode] gera. */
  const val VERSION = 1

  // Limites contra texto absurdo colado por engano ou código montado de propósito. Bem acima de
  // qualquer divisão real, para nunca recusar um código gerado pelo próprio app.
  internal const val MAX_PAYLOAD_CHARS = 65_536
  internal const val MAX_INFLATED_BYTES = 262_144
  internal const val MAX_DAYS = 100
  internal const val MAX_EXERCISES_PER_DAY = 200
  internal const val MAX_CUSTOM_EXERCISES = 1_000
  internal const val MAX_NAME_CHARS = 500

  private const val CRC_BYTES = 4

  /** Acha o código no meio de uma mensagem ("Divisão do IronFlow: … IF1-…"). */
  private val CodePattern = Regex("""(?<![A-Za-z0-9])IF(\d{1,9})-([A-Za-z0-9_-]*)""")
  private val Base64Url = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

  fun encode(plan: SharedPlan): String = "IF$VERSION-" + pack(ProtoBuf.encodeToByteArray(PlanV1.serializer(), plan.toWire()))

  /** Lê o primeiro código de [text], que pode ser o código sozinho ou a mensagem inteira. Nunca lança. */
  fun decode(text: String): ShareCodeResult {
    val match = CodePattern.find(text) ?: return ShareCodeResult.Failure(ShareCodeError.NOT_FOUND)
    val version = match.groupValues[1].toInt()
    if (version > VERSION) return ShareCodeResult.Failure(ShareCodeError.NEWER_VERSION)
    val plan =
      if (version == 1) {
        try {
          unpack(match.groupValues[2])?.let { ProtoBuf.decodeFromByteArray(PlanV1.serializer(), it).toPlanOrNull() }
        } catch (_: Exception) {
          // Qualquer falha de leitura (Base64, Deflate, ProtoBuf, valores fora do intervalo) é um
          // código inválido: o import mostra o erro e o app segue (CLAUDE.md §7).
          null
        }
      } else {
        null
      }
    return plan?.let(ShareCodeResult::Success) ?: ShareCodeResult.Failure(ShareCodeError.INVALID)
  }

  /** Base64URL( Deflate(bytes) + CRC-32 ). Separado para os testes montarem códigos de versões e casos limite. */
  internal fun pack(bytes: ByteArray): String {
    val deflated = deflate(bytes)
    val crc = crc32(deflated)
    val trailer = ByteArray(CRC_BYTES) { index -> (crc ushr (8 * (CRC_BYTES - 1 - index))).toByte() }
    return Base64Url.encode(deflated + trailer)
  }

  /** Inverso de [pack]; nulo se o CRC não bate ou o conteúdo passa dos limites. */
  private fun unpack(payloadText: String): ByteArray? {
    if (payloadText.length > MAX_PAYLOAD_CHARS) return null
    val payload = Base64Url.decode(payloadText)
    if (payload.size <= CRC_BYTES) return null
    val deflated = payload.copyOfRange(0, payload.size - CRC_BYTES)
    val expected =
      payload.copyOfRange(payload.size - CRC_BYTES, payload.size).fold(0L) { acc, byte ->
        (acc shl 8) or (byte.toLong() and 0xFF)
      }
    if (crc32(deflated) != expected) return null
    return inflate(deflated)
  }

  private fun crc32(bytes: ByteArray): Long = CRC32().apply { update(bytes) }.value

  private fun deflate(bytes: ByteArray): ByteArray {
    val deflater = Deflater(Deflater.BEST_COMPRESSION, /* nowrap= */ true)
    try {
      deflater.setInput(bytes)
      deflater.finish()
      val out = ByteArrayOutputStream()
      val buffer = ByteArray(BUFFER_SIZE)
      while (!deflater.finished()) {
        out.write(buffer, 0, deflater.deflate(buffer))
      }
      return out.toByteArray()
    } finally {
      deflater.end()
    }
  }

  private fun inflate(bytes: ByteArray): ByteArray? {
    val inflater = Inflater(/* nowrap= */ true)
    try {
      // Com nowrap, o zlib pede um byte extra no fim da entrada.
      inflater.setInput(bytes + 0.toByte())
      val out = ByteArrayOutputStream()
      val buffer = ByteArray(BUFFER_SIZE)
      while (!inflater.finished()) {
        val count = inflater.inflate(buffer)
        // Sem saída e sem fim do stream: o Deflate foi cortado.
        if (count == 0 && (inflater.needsInput() || inflater.needsDictionary())) return null
        out.write(buffer, 0, count)
        if (out.size() > MAX_INFLATED_BYTES) return null
      }
      return out.toByteArray()
    } finally {
      inflater.end()
    }
  }

  private const val BUFFER_SIZE = 1024
}

/** Plano → formato da versão 1. Cada personalizado entra uma vez, mesmo se aparece em vários dias. */
internal fun SharedPlan.toWire(): PlanV1 {
  val customIndexes = LinkedHashMap<SharedExerciseRef.Custom, Int>()
  val wireDays =
    days.map { day ->
      DayV1(
        name = day.name,
        exercises =
          day.exercises.map { exercise ->
            val groups = exercise.groups.map { SetGroupV1(it.sets, it.repsMin, it.repsMax, it.weightGrams, it.isWarmup) }
            when (val ref = exercise.exercise) {
              is SharedExerciseRef.Builtin -> DayExerciseV1(builtinId = ref.shareId, groups = groups)
              is SharedExerciseRef.Custom ->
                DayExerciseV1(customIndex = customIndexes.getOrPut(ref) { customIndexes.size + 1 }, groups = groups)
            }
          },
      )
    }
  return PlanV1(
    name = name,
    days = wireDays,
    customExercises =
      customIndexes.keys.map { CustomExerciseV1(it.name, it.muscleGroup.wireId(), it.equipment.wireId()) },
  )
}

/**
 * Formato da versão 1 → plano, com validação. Nulo se algo estiver fora do formato ou dos limites;
 * um grupo de séries com valores inválidos lança IllegalArgumentException (vira [ShareCodeError.INVALID]).
 */
internal fun PlanV1.toPlanOrNull(): SharedPlan? {
  if (!name.isValidName(allowBlank = false)) return null
  if (days.size > ShareCodeCodec.MAX_DAYS || customExercises.size > ShareCodeCodec.MAX_CUSTOM_EXERCISES) return null
  val customs =
    customExercises.map { custom ->
      if (!custom.name.isValidName(allowBlank = false)) return null
      SharedExerciseRef.Custom(
        name = custom.name.trim(),
        muscleGroup = muscleGroupOfWireId(custom.muscleGroup),
        equipment = equipmentOfWireId(custom.equipment),
      )
    }
  val planDays =
    days.map { day ->
      if (!day.name.isValidName(allowBlank = true)) return null
      if (day.exercises.size > ShareCodeCodec.MAX_EXERCISES_PER_DAY) return null
      SharedDay(
        name = day.name.trim(),
        exercises =
          day.exercises.map { exercise ->
            val ref =
              when {
                exercise.builtinId > 0 && exercise.customIndex == 0 -> SharedExerciseRef.Builtin(exercise.builtinId)
                exercise.builtinId == 0 && exercise.customIndex in 1..customs.size -> customs[exercise.customIndex - 1]
                else -> return null
              }
            if (exercise.groups.size !in 1..ExerciseTarget.MAX_GROUPS) return null
            SharedExercise(
              exercise = ref,
              groups =
                exercise.groups.map { group ->
                  if (group.weightGrams != null && group.weightGrams !in 0..Weight.MAX_GRAMS) return null
                  SetGroup(group.sets, group.repsMin, group.repsMax, group.weightGrams, group.warmup)
                },
            )
          },
      )
    }
  return SharedPlan(name = name.trim(), days = planDays)
}

private fun String.isValidName(allowBlank: Boolean): Boolean =
  length <= ShareCodeCodec.MAX_NAME_CHARS && (allowBlank || isNotBlank())
