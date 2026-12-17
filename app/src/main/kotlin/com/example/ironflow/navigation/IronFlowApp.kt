package com.example.ironflow.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.feature.calendar.CalendarScreen
import com.example.ironflow.feature.exercises.ExercisesMode
import com.example.ironflow.feature.exercises.ExercisesScreen
import com.example.ironflow.feature.routines.RoutineEditorScreen
import com.example.ironflow.feature.routines.RoutinesScreen
import com.example.ironflow.feature.settings.ProgressionHelpScreen
import com.example.ironflow.feature.settings.SettingsScreen
import com.example.ironflow.feature.share.ImportScreen

/** Abas da barra de navegação inferior. */
private enum class TopLevelDestination(
  val key: NavKey,
  @param:StringRes val labelRes: Int,
  @param:DrawableRes val iconRes: Int,
) {
  ROUTINES(RoutinesKey, R.string.nav_routines, R.drawable.ic_list),
  CALENDAR(CalendarKey, R.string.nav_calendar, R.drawable.ic_calendar_month),
  EXERCISES(ExercisesKey, R.string.nav_exercises, R.drawable.ic_fitness_center),
  SETTINGS(SettingsKey, R.string.nav_settings, R.drawable.ic_settings),
}

/**
 * @param hasSharedText chegou um texto por "Compartilhar → IronFlow": abre a importação, que lê o texto.
 */
@Composable
fun IronFlowApp(hasSharedText: Boolean, modifier: Modifier = Modifier) {
  val backStack = rememberNavBackStack(RoutinesKey)
  LaunchedEffect(hasSharedText) {
    if (hasSharedText && backStack.lastOrNull() != ImportCodeKey) backStack.add(ImportCodeKey)
  }
  val currentTopLevel = TopLevelDestination.entries.firstOrNull { it.key == backStack.lastOrNull() }

  Scaffold(
    modifier = modifier,
    // Cada tela cuida das próprias margens do sistema; aqui só entra a barra inferior.
    contentWindowInsets = WindowInsets(0),
    bottomBar = {
      if (currentTopLevel != null) {
        // Barra no tom dos painéis, separada do conteúdo por um filete; a aba ativa é teal sólido.
        Column {
          HorizontalDivider(color = IronFlowTheme.surfaces.cardBorder)
          NavigationBar(containerColor = IronFlowTheme.surfaces.card) {
            val itemColors =
              NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary,
              )
            TopLevelDestination.entries.forEach { destination ->
              NavigationBarItem(
                selected = destination == currentTopLevel,
                onClick = { backStack.navigateTopLevel(destination.key) },
                icon = { Icon(painterResource(destination.iconRes), contentDescription = null) },
                label = { Text(stringResource(destination.labelRes)) },
                colors = itemColors,
              )
            }
          }
        }
      }
    },
  ) { innerPadding ->
    NavDisplay(
      backStack = backStack,
      modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
      onBack = { backStack.removeLastOrNull() },
      // Cada entrada da pilha tem seu próprio estado salvo e ViewModel (CLAUDE.md §4).
      entryDecorators =
        listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
      entryProvider =
        entryProvider {
          entry<RoutinesKey> {
            RoutinesScreen(
              onOpenRoutine = { id -> backStack.add(RoutineEditorKey(id)) },
              onImportCode = { backStack.add(ImportCodeKey) },
            )
          }
          entry<RoutineEditorKey> { key ->
            RoutineEditorScreen(
              routineId = key.routineId,
              onBack = { backStack.removeLastOrNull() },
              onAddExercise = { dayId -> backStack.add(ExercisePickerKey(dayId)) },
            )
          }
          entry<ExercisesKey> { ExercisesScreen(mode = ExercisesMode.Library) }
          entry<ExercisePickerKey> { key ->
            ExercisesScreen(
              mode = ExercisesMode.Picker(key.dayId),
              onBack = { backStack.removeLastOrNull() },
              onPicked = { backStack.removeLastOrNull() },
            )
          }
          entry<CalendarKey> { CalendarScreen() }
          entry<SettingsKey> { SettingsScreen(onOpenProgressionHelp = { backStack.add(ProgressionHelpKey) }) }
          entry<ProgressionHelpKey> { ProgressionHelpScreen(onBack = { backStack.removeLastOrNull() }) }
          entry<ImportCodeKey> {
            ImportScreen(
              onBack = { backStack.removeLastOrNull() },
              // A divisão importada abre no lugar da importação: voltar leva para a lista.
              onImported = { id ->
                backStack.removeLastOrNull()
                backStack.add(RoutineEditorKey(id))
              },
            )
          }
        },
    )
  }
}

/**
 * Troca de aba mantendo a pilha rasa: Rotinas fica sempre na base e no máximo uma outra aba por
 * cima. Assim o "voltar" de qualquer aba leva para Rotinas e depois sai do app.
 */
private fun NavBackStack<NavKey>.navigateTopLevel(key: NavKey) {
  if (lastOrNull() == key) return
  while (size > 1) removeAt(lastIndex)
  if (key != RoutinesKey) add(key)
}
