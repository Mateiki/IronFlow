package com.example.ironflow.feature.routines

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.util.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RoutineEditorScreenTest {
  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private fun string(id: Int, vararg args: Any) = composeTestRule.activity.getString(id, *args)

  /**
   * O texto do nome do dia. O nó mesclado é o cabeçalho inteiro, cujo centro cai nos botões; este
   * fica sobre o nome, onde tocar abre o dia e segurar arrasta.
   */
  private fun dayLabel(name: String) = composeTestRule.onNodeWithText(name, useUnmergedTree = true)

  private fun state(expanded: Boolean) =
    RoutineEditorUiState.Success(
      routineName = "ABC",
      days =
        listOf(
          DayUi(
            id = 7,
            name = "Treino A",
            exercises =
              listOf(
                RoutineExerciseUi(1, "Supino reto", ExerciseTarget()),
                RoutineExerciseUi(2, "Remada curvada", ExerciseTarget()),
              ),
            isExpanded = expanded,
          ),
          DayUi(id = 8, name = "Treino B", exercises = emptyList(), isExpanded = false),
        ),
      weightUnit = WeightUnit.KG,
    )

  /** Abre o menu ⋮ da divisão e entra no modo de edição dos dias. */
  private fun enterEditMode() {
    composeTestRule.onNodeWithContentDescription(string(R.string.action_more)).performClick()
    composeTestRule.onNodeWithText(string(R.string.routine_edit_days)).performClick()
  }

  private fun renameDayButton(name: String) =
    composeTestRule.onNodeWithContentDescription(string(R.string.day_rename_action, name))

  private fun deleteDayButton(name: String) =
    composeTestRule.onNodeWithContentDescription(string(R.string.day_delete_action, name))

  private fun setScreen(
    expanded: Boolean,
    onBack: () -> Unit = {},
    onToggleDay: (Long) -> Unit = {},
    onMoveExercise: (Long, Int) -> Unit = { _, _ -> },
    onMoveDay: (Long, Int) -> Unit = { _, _ -> },
  ) {
    // Abre e fecha os dias como o ViewModel: cada toque gera uma lista nova de dias.
    var uiState by mutableStateOf(state(expanded))
    composeTestRule.setContent {
      IronFlowTheme {
        RoutineEditorScreen(
          uiState = uiState,
          nextDayName = { "C" },
          onBack = onBack,
          onToggleDay = { id ->
            onToggleDay(id)
            uiState =
              uiState.copy(
                days = uiState.days.map { if (it.id == id) it.copy(isExpanded = !it.isExpanded) else it }
              )
          },
          onRenameRoutine = {},
          onDeleteRoutine = {},
          onAddDay = {},
          onRenameDay = { _, _ -> },
          onDeleteDay = {},
          onAddExercise = {},
          onUpdateTarget = { _, _ -> },
          onRemoveExercise = {},
          onMoveExercise = onMoveExercise,
          onMoveDay = onMoveDay,
        )
      }
    }
  }

  @Test
  fun collapsedDay_hidesItsExercises() {
    setScreen(expanded = false)
    composeTestRule.onNodeWithText("Treino A").assertIsDisplayed()
    composeTestRule.onNodeWithText("Supino reto").assertDoesNotExist()
  }

  @Test
  fun expandedDay_showsExercisesAndAddButton() {
    setScreen(expanded = true)
    composeTestRule.onNodeWithText("Supino reto").assertIsDisplayed()
    composeTestRule.onNodeWithText(string(R.string.routine_exercise_add)).assertIsDisplayed()
  }

  @Test
  fun tappingTheDayLabel_togglesTheDay() {
    val toggled = mutableListOf<Long>()
    setScreen(expanded = false, onToggleDay = { toggled += it })

    dayLabel("Treino A").performClick()

    assertEquals(listOf(7L), toggled)
  }

  @Test
  fun dayActions_appearOnlyInEditMode() {
    setScreen(expanded = false)
    renameDayButton("Treino A").assertDoesNotExist()
    deleteDayButton("Treino A").assertDoesNotExist()

    enterEditMode()
    renameDayButton("Treino A").assertIsDisplayed()
    deleteDayButton("Treino B").assertIsDisplayed()

    composeTestRule.onNodeWithText(string(R.string.action_done)).performClick()
    renameDayButton("Treino A").assertDoesNotExist()
    deleteDayButton("Treino B").assertDoesNotExist()
  }

  @Test
  fun backInEditMode_leavesEditModeBeforeLeavingTheScreen() {
    var backs = 0
    setScreen(expanded = false, onBack = { backs++ })

    enterEditMode()
    // O "voltar" só é interceptado depois que a tela recompõe em modo de edição; o runOnUiThread
    // não espera por isso sozinho.
    composeTestRule.waitForIdle()
    composeTestRule.runOnUiThread { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }
    renameDayButton("Treino A").assertDoesNotExist()
    assertEquals(0, backs)

    enterEditMode()
    composeTestRule.onNodeWithContentDescription(string(R.string.action_back)).performClick()
    renameDayButton("Treino A").assertDoesNotExist()
    assertEquals(0, backs)

    composeTestRule.onNodeWithContentDescription(string(R.string.action_back)).performClick()
    assertEquals(1, backs)
  }

  @Test
  fun splitMenu_opensRenameAndDelete() {
    setScreen(expanded = false)

    composeTestRule.onNodeWithContentDescription(string(R.string.action_more)).performClick()
    composeTestRule.onNodeWithText(string(R.string.routine_rename_title)).performClick()
    // O menu fechou; o título agora é o do diálogo.
    composeTestRule.onNodeWithText(string(R.string.routine_rename_title)).assertIsDisplayed()
    composeTestRule.onNodeWithText(string(R.string.action_cancel)).performClick()

    composeTestRule.onNodeWithContentDescription(string(R.string.action_more)).performClick()
    composeTestRule.onNodeWithText(string(R.string.routine_delete)).performClick()
    composeTestRule.onNodeWithText(string(R.string.routine_delete_confirm_title)).assertIsDisplayed()
  }

  @Test
  fun renameAndDeleteButtons_doNotToggleTheDay() {
    val toggled = mutableListOf<Long>()
    setScreen(expanded = false, onToggleDay = { toggled += it })
    enterEditMode()

    renameDayButton("Treino A").performClick()
    composeTestRule.onNodeWithText(string(R.string.day_rename_title)).assertIsDisplayed()
    composeTestRule.onNodeWithText(string(R.string.action_cancel)).performClick()

    deleteDayButton("Treino A").performClick()
    composeTestRule
      .onNodeWithText(string(R.string.day_delete_confirm_title, "Treino A"))
      .assertIsDisplayed()

    assertEquals(emptyList<Long>(), toggled)
  }

  @Test
  fun holdingAndDraggingAnExercise_movesItInTheDay() {
    val moves = mutableListOf<Pair<Long, Int>>()
    setScreen(expanded = true, onMoveExercise = { id, to -> moves += id to to })

    composeTestRule.onNodeWithText("Supino reto").performTouchInput { holdAndDrag(this, height * 3f) }

    composeTestRule.runOnIdle { assertEquals(listOf(1L to 1), moves) }
  }

  @Test
  fun holdingTheHandleBeforeDragging_movesTheExercise() {
    // Regressão: com o dedo parado na alça além do tempo do long press, o "segurar" da linha e o
    // "arrastar" da alça disparavam juntos, um cancelava o outro e o exercício não saía do lugar.
    val moves = mutableListOf<Pair<Long, Int>>()
    setScreen(expanded = true, onMoveExercise = { id, to -> moves += id to to })

    composeTestRule.onNodeWithText("Supino reto").performTouchInput {
      // A alça é o último alvo de 48 dp da linha, que tem 4 dp de margem à direita.
      holdAndDrag(this, height * 3f, start = Offset(right - 28.dp.toPx(), centerY))
    }

    composeTestRule.runOnIdle { assertEquals(listOf(1L to 1), moves) }
  }

  @Test
  fun holdingAndDraggingADayLabel_movesTheDay() {
    val moves = mutableListOf<Pair<Long, Int>>()
    setScreen(expanded = false, onMoveDay = { id, to -> moves += id to to })

    dayLabel("Treino A").performTouchInput { holdAndDrag(this, 200.dp.toPx()) }

    composeTestRule.runOnIdle { assertEquals(listOf(7L to 1), moves) }
  }

  @Test
  fun holdingTheDayHandleBeforeDragging_swapsTheDays() {
    val moves = mutableListOf<Pair<Long, Int>>()
    setScreen(expanded = false, onMoveDay = { id, to -> moves += id to to })

    // O nó com o nome do dia, na árvore mesclada, é o cabeçalho inteiro; a alça é o último alvo
    // de 48 dp dele, a 4 dp da borda.
    composeTestRule.onNodeWithText("Treino A").performTouchInput {
      holdAndDrag(this, 200.dp.toPx(), start = Offset(right - 28.dp.toPx(), centerY))
    }

    composeTestRule.runOnIdle { assertEquals(listOf(7L to 1), moves) }
  }

  @Test
  fun draggingAnOpenDay_foldsItsExercisesUntilDropped() {
    setScreen(expanded = true)

    dayLabel("Treino A").performTouchInput {
      down(center)
      advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
      moveBy(Offset(0f, 8.dp.toPx()))
    }
    composeTestRule.onNodeWithText("Supino reto").assertDoesNotExist()

    dayLabel("Treino A").performTouchInput { up() }
    composeTestRule.onNodeWithText("Supino reto").assertIsDisplayed()
  }

  @Test
  fun draggingADayAfterTogglingIt_savesTheNewPosition() {
    // Regressão: o gesto guarda o callback do primeiro toque no cabeçalho. Abrir e fechar o dia
    // cria listas novas, e ao soltar ele lia a ordem de antes e não salvava nada.
    val moves = mutableListOf<Pair<Long, Int>>()
    setScreen(expanded = false, onMoveDay = { id, to -> moves += id to to })

    dayLabel("Treino A").performClick()
    dayLabel("Treino A").performClick()
    dayLabel("Treino A").performTouchInput { holdAndDrag(this, 200.dp.toPx()) }

    composeTestRule.runOnIdle { assertEquals(listOf(7L to 1), moves) }
  }

  @Test
  @OptIn(ExperimentalTestApi::class)
  fun screenReaderActions_moveExercisesAndDays() {
    val exerciseMoves = mutableListOf<Pair<Long, Int>>()
    val dayMoves = mutableListOf<Pair<Long, Int>>()
    setScreen(
      expanded = true,
      onMoveExercise = { id, to -> exerciseMoves += id to to },
      onMoveDay = { id, to -> dayMoves += id to to },
    )

    composeTestRule
      .onNodeWithText("Remada curvada")
      .performCustomAccessibilityActionWithLabel(string(R.string.routine_exercise_move_up))
    composeTestRule
      .onNodeWithText("Treino B")
      .performCustomAccessibilityActionWithLabel(string(R.string.day_move_up, "Treino B"))

    assertEquals(listOf(2L to 0), exerciseMoves)
    assertEquals(listOf(8L to 0), dayMoves)
  }

  /** Segura em [start] até o long press disparar e arrasta [distance] px para baixo, em passos. */
  private fun holdAndDrag(scope: TouchInjectionScope, distance: Float, start: Offset = scope.center) =
    with(scope) {
      down(start)
      advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
      val steps = 20
      repeat(steps) {
        moveBy(Offset(0f, distance / steps))
        advanceEventTime(16)
      }
      up()
    }
}
