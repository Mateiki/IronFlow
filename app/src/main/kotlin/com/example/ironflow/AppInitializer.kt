package com.example.ironflow

import android.util.Log
import com.example.ironflow.core.database.seed.BuiltinExerciseSeeder
import com.example.ironflow.core.di.ApplicationScope
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Trabalho de inicialização que roda em segundo plano na abertura do app. */
class AppInitializer
@Inject
constructor(
  private val seeder: BuiltinExerciseSeeder,
  @param:ApplicationScope private val applicationScope: CoroutineScope,
) {
  fun start() {
    applicationScope.launch {
      try {
        seeder.seedIfNeeded()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        // Sem o catálogo o app ainda funciona com exercícios personalizados; tenta de novo na
        // próxima abertura.
        Log.e(TAG, "Falha ao gravar o catálogo de exercícios", e)
      }
    }
  }

  private companion object {
    const val TAG = "AppInitializer"
  }
}
