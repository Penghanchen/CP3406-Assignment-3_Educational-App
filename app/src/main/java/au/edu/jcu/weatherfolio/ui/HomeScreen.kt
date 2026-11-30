package au.edu.jcu.weatherfolio.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import au.edu.jcu.weatherfolio.domain.Source

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(state: FolioUiState, actions: FolioActions) {
    FolioPage {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            FolioMark()
            Text("Weather Folio", Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge)
        }
        val active = state.lesson?.takeUnless { it.finished }
        Surface(shape = PanelShape, color = CoverInk, contentColor = CoverPaper) {
            Column(Modifier.fillMaxWidth()) {
                FieldLandscape(Modifier.fillMaxWidth().height(97.dp))
                Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 18.dp, top = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("TEMPERATURE FIELD STUDY", style = MaterialTheme.typography.labelSmall, color = CoverAccent)
                    Text("Read a weather curve", Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium)
                    Text(if (active == null) "Find the peak, measure the range and compare changes across a day."
                        else "Continue your field study for ${active.card.city.label}.",
                        style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD7E7E1))
                    Button(onClick = actions::openLesson, enabled = state.ready,
                        modifier = Modifier.padding(top = 5.dp).heightIn(min = 48.dp).testTag("home_practice"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CoverPaper, contentColor = CoverInk),
                        contentPadding = PaddingValues(horizontal = 19.dp, vertical = 8.dp)) {
                        Text(if (active == null) "Start field study" else "Resume field study",
                            fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        SectionTitle("Study dataset")
        FolioPanel {
            CardDataTitle(state.card)
            WeatherPlot(state.card)
            if (state.hasForecast) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.selectableGroup()) {
                    FilterChip(selected = state.card.source == Source.EXAMPLE,
                        onClick = { actions.selectSource(Source.EXAMPLE) }, label = { Text("Illustrative") })
                    FilterChip(selected = state.card.source == Source.FORECAST,
                        onClick = { actions.selectSource(Source.FORECAST) }, label = { Text("Saved forecast") })
                }
            }
            SupportingText("Study a six-hourly sample in whole degrees. Fetching a forecast contacts Open-Meteo for the selected city.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                OutlinedButton(onClick = actions::refreshForecast, enabled = state.ready && !state.loadingForecast,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("forecast_refresh")) {
                    Text(if (state.loadingForecast) "Fetching forecast…" else if (state.hasForecast)
                        "Refresh forecast" else "Fetch forecast")
                }
                TextButton(onClick = actions::openSettings, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Change city")
                }
            }
            state.forecastMessage?.let { message ->
                Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
