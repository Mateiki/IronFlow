package com.example.ironflow.feature.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.ThemeMode
import com.example.ironflow.core.util.WeightUnit
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {
  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private fun string(id: Int) = composeTestRule.activity.getString(id)

  private fun setScreen(donation: DonationOptions?) {
    composeTestRule.setContent {
      IronFlowTheme {
        SettingsScreen(
          uiState = SettingsUiState.Success(WeightUnit.KG, ThemeMode.SYSTEM),
          versionName = "1.0",
          onWeightUnitChange = {},
          onThemeModeChange = {},
          onProgressionEnabledChange = {},
          onProgressionModeChange = {},
          onCustomProgressionChange = {},
          onRepRangeEnabledChange = {},
          onOpenProgressionHelp = {},
          onOpenLanguageSettings = null,
          donation = donation,
        )
      }
    }
  }

  private fun openDonation() =
    composeTestRule.onNodeWithText(string(R.string.donation_action)).performScrollTo().performClick()

  @Test
  fun donation_isHiddenUntilConfigured() {
    setScreen(donation = null)
    composeTestRule.onNodeWithText(string(R.string.donation_action)).assertDoesNotExist()
  }

  @Test
  fun donation_showsThePixKeyToCopy_andTheLink() {
    setScreen(DonationOptions(pixKey = "3f2c9a1e-chave", url = "https://example.com/doar"))
    openDonation()

    composeTestRule.onNodeWithText(string(R.string.donation_body)).assertIsDisplayed()
    composeTestRule.onNodeWithText("3f2c9a1e-chave").assertIsDisplayed()
    composeTestRule.onNodeWithText(string(R.string.donation_open_page)).assertIsDisplayed()
    composeTestRule.onNodeWithText(string(R.string.donation_pix_copy)).performClick()
    composeTestRule.onNodeWithText(string(R.string.donation_pix_copied)).assertIsDisplayed()

    composeTestRule.onNodeWithText(string(R.string.action_close)).performClick()
    composeTestRule.onNodeWithText(string(R.string.donation_body)).assertDoesNotExist()
  }

  @Test
  fun donation_withOnlyTheLink_hasNoPixKey() {
    setScreen(DonationOptions(pixKey = null, url = "https://example.com/doar"))
    openDonation()

    composeTestRule.onNodeWithText(string(R.string.donation_open_page)).assertIsDisplayed()
    composeTestRule.onNodeWithText(string(R.string.donation_pix_copy)).assertDoesNotExist()
  }

  @Test
  fun donation_withOnlyPix_hasNoLink() {
    setScreen(DonationOptions(pixKey = "3f2c9a1e-chave", url = null))
    openDonation()

    composeTestRule.onNodeWithText(string(R.string.donation_pix_copy)).assertIsDisplayed()
    composeTestRule.onNodeWithText(string(R.string.donation_open_page)).assertDoesNotExist()
  }
}
