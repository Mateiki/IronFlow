package com.example.ironflow.feature.routines

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.RoutineSummary
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RoutinesScreenTest {
  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private fun string(id: Int) = composeTestRule.activity.getString(id)

  @Test
  fun emptyState_isShown() {
    composeTestRule.setContent {
      IronFlowTheme { RoutinesScreen(RoutinesUiState.Success(emptyList()), onOpenRoutine = {}, onCreateRoutine = {}, onImportCode = {}) }
    }
    composeTestRule.onNodeWithText(string(R.string.routines_empty_title)).assertExists()
  }

  @Test
  fun createRoutine_sendsTrimmedName() {
    var created: String? = null
    composeTestRule.setContent {
      IronFlowTheme { RoutinesScreen(RoutinesUiState.Success(emptyList()), onOpenRoutine = {}, onCreateRoutine = { created = it }, onImportCode = {}) }
    }

    // O texto do FAB estendido não é mesclado no nó do botão.
    composeTestRule.onNodeWithText(string(R.string.routines_new), useUnmergedTree = true).performClick()
    composeTestRule.onNodeWithText(string(R.string.routine_name_label)).performTextReplacement("  Treino ABC ")
    composeTestRule.onNodeWithText(string(R.string.action_create)).performClick()

    assertEquals("Treino ABC", created)
  }

  @Test
  fun routineCard_opensRoutine() {
    var opened: Long? = null
    composeTestRule.setContent {
      IronFlowTheme {
        RoutinesScreen(
          RoutinesUiState.Success(listOf(RoutineSummary(42, "Full body", dayCount = 1, exerciseCount = 6))),
          onOpenRoutine = { opened = it },
          onCreateRoutine = {},
          onImportCode = {},
        )
      }
    }
    composeTestRule.onNodeWithText("Full body").performClick()
    assertEquals(42L, opened)
  }

  @Test
  fun importCode_fromTheEmptyStateAndFromTheMenu() {
    var imports = 0
    composeTestRule.setContent {
      IronFlowTheme {
        RoutinesScreen(RoutinesUiState.Success(emptyList()), onOpenRoutine = {}, onCreateRoutine = {}, onImportCode = { imports++ })
      }
    }
    composeTestRule.onNodeWithText(string(R.string.import_code)).performClick()
    assertEquals(1, imports)

    composeTestRule.onNodeWithContentDescription(string(R.string.action_more)).performClick()
    // O botão do estado vazio tem o mesmo texto: o item do menu é o que está no popup.
    composeTestRule.onNode(hasText(string(R.string.import_code)) and hasAnyAncestor(isPopup())).performClick()
    assertEquals(2, imports)
  }
}
