package com.example.ironflow.feature.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.ThemeMode
import com.example.ironflow.core.util.WeightUnit

@Composable
fun SettingsScreen(modifier: Modifier = Modifier, viewModel: SettingsViewModel = hiltViewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  SettingsScreen(
    uiState = uiState,
    onWeightUnitChange = viewModel::setWeightUnit,
    onThemeModeChange = viewModel::setThemeMode,
    // Seletor de idioma por app do sistema (Android 13+), alimentado pelo generateLocaleConfig.
    onOpenLanguageSettings =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        {
          val intent =
            Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null))
          try {
            context.startActivity(intent)
          } catch (_: ActivityNotFoundException) {
            // Alguns fabricantes não expõem essa tela; nada a fazer.
          }
        }
      } else {
        null
      },
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  uiState: SettingsUiState,
  onWeightUnitChange: (WeightUnit) -> Unit,
  onThemeModeChange: (ThemeMode) -> Unit,
  onOpenLanguageSettings: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier,
    topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) }) },
  ) { innerPadding ->
    val state = uiState as? SettingsUiState.Success ?: return@Scaffold
    Column(Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState())) {
      SectionTitle(stringResource(R.string.settings_weight_unit))
      Column(Modifier.selectableGroup()) {
        RadioRow(stringResource(R.string.settings_unit_kg), state.weightUnit == WeightUnit.KG) {
          onWeightUnitChange(WeightUnit.KG)
        }
        RadioRow(stringResource(R.string.settings_unit_lb), state.weightUnit == WeightUnit.LB) {
          onWeightUnitChange(WeightUnit.LB)
        }
      }
      HorizontalDivider(Modifier.padding(vertical = 8.dp))
      SectionTitle(stringResource(R.string.settings_theme))
      Column(Modifier.selectableGroup()) {
        RadioRow(stringResource(R.string.settings_theme_system), state.themeMode == ThemeMode.SYSTEM) {
          onThemeModeChange(ThemeMode.SYSTEM)
        }
        RadioRow(stringResource(R.string.settings_theme_light), state.themeMode == ThemeMode.LIGHT) {
          onThemeModeChange(ThemeMode.LIGHT)
        }
        RadioRow(stringResource(R.string.settings_theme_dark), state.themeMode == ThemeMode.DARK) {
          onThemeModeChange(ThemeMode.DARK)
        }
      }
      if (onOpenLanguageSettings != null) {
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        ListItem(
          modifier = Modifier.clickable(onClick = onOpenLanguageSettings),
          headlineContent = { Text(stringResource(R.string.settings_language)) },
          supportingContent = { Text(stringResource(R.string.settings_language_body)) },
        )
      }
    }
  }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
  Text(
    text = text,
    modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
  )
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
  ListItem(
    modifier =
      Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    headlineContent = { Text(label) },
    leadingContent = { RadioButton(selected = selected, onClick = null) },
  )
}

@Preview(name = "Claro")
@Composable
private fun SettingsScreenPreview() {
  IronFlowTheme(darkTheme = false) {
    SettingsScreen(
      uiState = SettingsUiState.Success(WeightUnit.KG, ThemeMode.SYSTEM),
      onWeightUnitChange = {},
      onThemeModeChange = {},
      onOpenLanguageSettings = {},
    )
  }
}

@Preview(name = "Escuro")
@Composable
private fun SettingsScreenDarkPreview() {
  IronFlowTheme(darkTheme = true) {
    SettingsScreen(
      uiState = SettingsUiState.Success(WeightUnit.LB, ThemeMode.DARK),
      onWeightUnitChange = {},
      onThemeModeChange = {},
      onOpenLanguageSettings = null,
    )
  }
}
