package com.example.ironflow.feature.share

import dagger.hilt.android.scopes.ActivityRetainedScoped
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Texto recebido por "Compartilhar → IronFlow" (ex.: a mensagem com o código, no WhatsApp). A
 * MainActivity guarda; a tela de importação abre e consome. Um por activity: cada compartilhamento
 * abre uma activity nova, que não deve mexer na pilha de outra.
 */
@ActivityRetainedScoped
class SharedTextInbox @Inject constructor() {
  private val text = MutableStateFlow<String?>(null)

  /** Texto ainda não lido pela tela de importação. */
  val pending: StateFlow<String?> = text.asStateFlow()

  fun put(value: String) {
    text.value = value
  }

  fun clear() {
    text.value = null
  }
}
