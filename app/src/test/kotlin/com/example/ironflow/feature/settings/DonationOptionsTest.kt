package com.example.ironflow.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DonationOptionsTest {
  @Test
  fun nothingFilled_hidesTheOption() {
    assertNull(DonationOptions.of("", ""))
    assertNull(DonationOptions.of("   ", " "))
  }

  @Test
  fun pixOnly_linkOnly_andBoth() {
    assertEquals(DonationOptions("chave", null), DonationOptions.of(" chave ", ""))
    assertEquals(DonationOptions(null, "https://ko-fi.com/x"), DonationOptions.of("", " https://ko-fi.com/x "))
    assertEquals(DonationOptions("chave", "https://ko-fi.com/x"), DonationOptions.of("chave", "https://ko-fi.com/x"))
  }

  @Test
  fun linksThatAreNotHttps_areIgnored() {
    assertNull(DonationOptions.of("", "http://ko-fi.com/x"))
    assertNull(DonationOptions.of("", "ko-fi.com/x"))
    assertNull(DonationOptions.of("", "https://"))
    assertEquals(DonationOptions("chave", null), DonationOptions.of("chave", "javascript:alert(1)"))
  }

  @Test
  fun config_isEitherEmptyOrValid() {
    // O que estiver em DonationConfig precisa passar pela mesma regra (um link http sumiria sem aviso).
    val url = DonationConfig.URL.trim()
    if (url.isNotEmpty()) assertEquals(url, DonationOptions.of("", url)?.url)
  }
}
