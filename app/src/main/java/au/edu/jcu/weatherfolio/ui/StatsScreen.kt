package au.edu.jcu.weatherfolio.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

@Composable
fun StatsScreen(state: FolioUiState, actions: FolioActions) {
    val stats = state.statistics
    FolioPage {
        PageTitle("Statistics", "Your completed studies on this device.")
        if (stats.sessions == 0) {
            Surface(shape = PanelShape, color = CoverInk, contentColor = CoverPaper) {
                Column(Modifier.fillMaxWidth()) {
                    FieldLandscape(Modifier.fillMaxWidth().height(97.dp))
                    Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 18.dp, top = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No studies yet", style = MaterialTheme.typography.headlineMedium)
                        Text("Finish a field study to see your answers by skill and revisit recent results.",
                            style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = actions::openLesson, enabled = state.ready,
                            colors = ButtonDefaults.buttonColors(containerColor = CoverPaper, contentColor = CoverInk)) {
                            Text(if (state.lesson?.finished == false) "Resume field study" else "Start field study")
                        }
                    }
                }
            }
        } else {
            Surface(shape = PanelShape, color = CoverInk, contentColor = CoverPaper) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("OVERALL ACCURACY", style = MaterialTheme.typography.labelSmall, color = CoverAccent)
                    val percent = if (stats.total == 0) 0 else (100.0 * stats.correct / stats.total).roundToInt()
                    Text("$percent%", style = MaterialTheme.typography.headlineLarge)
                    Text("${stats.correct} of ${stats.total} answers correct across ${stats.sessions} ${if (stats.sessions == 1) "study" else "studies"}.",
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            SectionTitle("Accuracy by skill")
            FolioPanel {
                stats.skills.forEachIndexed { i, item ->
                    if (i > 0) Rule()
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(item.skill.label, style = MaterialTheme.typography.titleMedium)
                        SupportingText(if (item.total == 0) "No answers yet" else "${item.correct} of ${item.total} correct")
                        LinearProgressIndicator(progress = { if (item.total == 0) 0f else item.correct.toFloat() / item.total },
                            modifier = Modifier.fillMaxWidth(), trackColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                    }
                }
            }
            SectionTitle("Recent studies")
            FolioPanel {
                stats.recent.forEachIndexed { i, session ->
                    if (i > 0) Rule()
                    Text("${session.city.label} · ${session.score}/${session.answers.size} correct",
                        style = MaterialTheme.typography.titleMedium)
                    SupportingText("${sourceLabel(session.source)} · ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(session.endedAt))}")
                }
            }
        }
    }
}
