package com.example.ironflow.feature.settings

/**
 * Onde receber doações (CLAUDE.md §1, decisão 54). Vazio esconde "Apoiar o IronFlow" nos Ajustes.
 *
 * - [PIX_KEY]: use uma chave aleatória, não CPF, telefone ou e-mail: ela fica visível para todos.
 * - [URL]: página de doação (Ko-fi, Buy Me a Coffee, Livepix…). Só links `https://` são aceitos.
 */
internal object DonationConfig {
  const val PIX_KEY = "1aee5e39-c228-4bcd-9fd6-e64705756431"
  const val URL = "https://ko-fi.com/ironflow"
}

/**
 * Meios de doação disponíveis. A doação é voluntária e não libera nenhum recurso: assim ela é uma
 * contribuição direta ao criador, que a política do Google Play dispensa do faturamento do Play.
 */
data class DonationOptions(val pixKey: String?, val url: String?) {
  init {
    require(pixKey != null || url != null) { "Informe a chave PIX, o link ou os dois." }
  }

  companion object {
    /** Null quando nada está preenchido. Espaços são ignorados e links que não são https, descartados. */
    fun of(pixKey: String, url: String): DonationOptions? {
      val key = pixKey.trim().takeIf { it.isNotEmpty() }
      val link = url.trim().takeIf { it.startsWith("https://") && it.length > "https://".length }
      return if (key == null && link == null) null else DonationOptions(key, link)
    }
  }
}
