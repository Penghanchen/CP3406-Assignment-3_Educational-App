package au.edu.jcu.weatherfolio.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import au.edu.jcu.weatherfolio.domain.City

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(state: FolioUiState, actions: FolioActions) {
    var confirmErase by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    FolioPage {
        PageTitle("Settings")
        FolioPanel {
            SectionTitle("Study city")
            SupportingText("Choose the city for your next field study. Forecasts use its fixed coordinates.")
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                City.values().forEach { city ->
                    ChoiceRow(city.label, city.zone.replace('_', ' '), selected = city == state.preferences.city,
                        enabled = state.ready) { actions.selectCity(city) }
                }
            }
        }
        FolioPanel {
            SectionTitle("Learning support")
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("hints_switch")
                .toggleable(value = state.preferences.hints, enabled = state.ready, role = Role.Switch,
                    onValueChange = actions::setHints),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Offer hints", style = MaterialTheme.typography.titleMedium)
                    SupportingText("Reveal a clue before checking an answer.")
                }
                Switch(checked = state.preferences.hints, onCheckedChange = null, enabled = state.ready)
            }
        }
        FolioPanel {
            SectionTitle("Data and privacy")
            Text("Examples work offline. Only a forecast request sends the study city’s fixed coordinates to Open-Meteo. Your device location and answers are never sent.",
                style = MaterialTheme.typography.bodyMedium)
            SupportingText("Forecasts are sampled every six hours and rounded to whole degrees. Weather data by Open-Meteo, licensed under CC BY 4.0.")
            var linkError by remember { mutableStateOf(false) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { linkError = runCatching { uriHandler.openUri("https://open-meteo.com/") }.isFailure }) {
                    Text("Open-Meteo")
                }
                TextButton(onClick = { linkError = runCatching { uriHandler.openUri("https://creativecommons.org/licenses/by/4.0/") }.isFailure }) {
                    Text("Data licence")
                }
            }
            if (linkError) SupportingText("A web browser is needed to open this link.")
            Rule()
            Text("Study history", style = MaterialTheme.typography.titleMedium)
            SupportingText("Completed studies and individual results are stored on this device.")
            OutlinedButton(onClick = { confirmErase = true },
                modifier = Modifier.heightIn(min = 48.dp).testTag("history_clear"),
                enabled = state.ready && state.statistics.sessions > 0,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                Text("Clear study history")
            }
        }
    }
    if (confirmErase) {
        AlertDialog(onDismissRequest = { confirmErase = false },
            title = { Text("Clear study history?") },
            text = { Text("This permanently deletes completed studies and skill results from this device. Your city, hints and saved forecasts stay available.") },
            dismissButton = { TextButton(onClick = { confirmErase = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(onClick = { confirmErase = false; actions.clearHistory() },
                    modifier = Modifier.testTag("history_confirm"),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text("Clear history")
                }
            })
    }
}
