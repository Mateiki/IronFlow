package com.example.ironflow.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import com.example.ironflow.R

/** Campo de seleção (somente leitura) que abre um menu com as opções. */
@Composable
fun <T> SelectField(
  label: String,
  selected: T,
  options: List<T>,
  optionLabel: @Composable (T) -> String,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(false) }
  Box(modifier = modifier) {
    OutlinedTextField(
      value = optionLabel(selected),
      onValueChange = {},
      modifier = Modifier.fillMaxWidth(),
      readOnly = true,
      singleLine = true,
      label = { Text(label) },
      trailingIcon = { Icon(painterResource(R.drawable.ic_arrow_drop_down), contentDescription = null) },
    )
    // Camada clicável por cima do campo: o OutlinedTextField somente leitura não abre o menu.
    Box(
      modifier =
        Modifier.matchParentSize().clickable(role = Role.DropdownList, onClickLabel = label) {
          expanded = true
        }
    )
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      options.forEach { option ->
        DropdownMenuItem(
          text = { Text(optionLabel(option)) },
          onClick = {
            onSelect(option)
            expanded = false
          },
        )
      }
    }
  }
}
