package com.example.ironflow.feature.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ironflow.BuildConfig
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.component.IronFlowCard
import com.example.ironflow.core.designsystem.component.IronFlowMark
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.ThemeMode
import com.example.ironflow.core.util.WeightUnit

@Composable
fun SettingsScreen(modifier: Modifier = Modifier, viewModel: SettingsViewModel = hiltViewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  SettingsScreen(
    uiState = uiState,
    versionName = BuildConfig.VERSION_NAME,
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
  versionName: String,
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
    Column(
      Modifier.fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      ChoiceSection(
        title = stringResource(R.string.settings_weight_unit),
        options =
          listOf(
            stringResource(R.string.settings_unit_kg) to (state.weightUnit == WeightUnit.KG),
            stringResource(R.string.settings_unit_lb) to (state.weightUnit == WeightUnit.LB),
          ),
        onSelect = { index -> onWeightUnitChange(listOf(WeightUnit.KG, WeightUnit.LB)[index]) },
      )
      ChoiceSection(
        title = stringResource(R.string.settings_theme),
        options =
          listOf(
            stringResource(R.string.settings_theme_system) to (state.themeMode == ThemeMode.SYSTEM),
            stringResource(R.string.settings_theme_light) to (state.themeMode == ThemeMode.LIGHT),
            stringResource(R.string.settings_theme_dark) to (state.themeMode == ThemeMode.DARK),
          ),
        onSelect = { index ->
          onThemeModeChange(listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)[index])
        },
      )
      if (onOpenLanguageSettings != null) {
        IronFlowCard(onClick = onOpenLanguageSettings, modifier = Modifier.fillMaxWidth()) {
          ListItem(
            headlineContent = { Text(stringResource(R.string.settings_language)) },
            supportingContent = { Text(stringResource(R.string.settings_language_body)) },
            colors = ListItemDefaults.colors(containerColor = IronFlowTheme.surfaces.card),
          )
        }
      }
      AboutFooter(versionName = versionName, modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
    }
  }
}

/** Título da seção e as opções como botões segmentados: a escolhida fica em teal sólido. */
@Composable
private fun ChoiceSection(
  title: String,
  options: List<Pair<String, Boolean>>,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
      val colors =
        SegmentedButtonDefaults.colors(
          activeContainerColor = MaterialTheme.colorScheme.primary,
          activeContentColor = MaterialTheme.colorScheme.onPrimary,
          activeBorderColor = MaterialTheme.colorScheme.primary,
          inactiveContainerColor = IronFlowTheme.surfaces.card,
          inactiveBorderColor = MaterialTheme.colorScheme.outline,
        )
      options.forEachIndexed { index, (label, selected) ->
        SegmentedButton(
          selected = selected,
          onClick = { onSelect(index) },
          shape = SegmentedButtonDefaults.itemShape(index, options.size, MaterialTheme.shapes.medium),
          modifier = Modifier.heightIn(min = 48.dp),
          colors = colors,
          icon = {},
          label = { Text(label, maxLines = 1) },
        )
      }
    }
  }
}

/** Rodapé com a marca, a versão e a promessa de privacidade do app (CLAUDE.md §1). */
@Composable
private fun AboutFooter(versionName: String, modifier: Modifier = Modifier) {
  Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    IronFlowMark(Modifier.size(width = 48.dp, height = 35.dp))
    Spacer(Modifier.size(12.dp))
    Text(
      text = stringResource(R.string.settings_about_version, versionName),
      style = MaterialTheme.typography.titleMedium,
    )
    Text(
      text = stringResource(R.string.settings_about_offline),
      modifier = Modifier.padding(top = 4.dp),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

@Preview(name = "Claro")
@Composable
private fun SettingsScreenPreview() {
  IronFlowTheme(darkTheme = false) {
    SettingsScreen(
      uiState = SettingsUiState.Success(WeightUnit.KG, ThemeMode.SYSTEM),
      versionName = "1.0",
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
      versionName = "1.0",
      onWeightUnitChange = {},
      onThemeModeChange = {},
      onOpenLanguageSettings = null,
    )
  }
}
