package au.edu.jcu.weatherfolio.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LessonScreen(state: FolioUiState, actions: FolioActions) {
    val lesson = state.lesson
    if (lesson == null) {
        FolioPage {
            PageTitle("Field study")
            SupportingText(if (state.ready) "Choose a dataset in your folio to begin." else "Opening your field study…")
            TextButton(onClick = actions::home) { Text("Back to folio") }
        }
        return
    }
    if (lesson.finished) {
        LessonSummary(lesson, actions)
        return
    }
    val question = lesson.questions.getOrNull(lesson.index) ?: return
    key(lesson.index, lesson.card) {
        FolioPage {
            TextButton(onClick = actions::home, contentPadding = PaddingValues(horizontal = 0.dp),
                modifier = Modifier.heightIn(min = 48.dp)) { Text("‹  Back to folio") }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("QUESTION ${lesson.index + 1} OF ${lesson.questions.size}",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(question.skill.label, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                LinearProgressIndicator(progress = { (lesson.index + 1f) / lesson.questions.size },
                    modifier = Modifier.fillMaxWidth(), trackColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            }
            FolioPanel {
                CardDataTitle(lesson.card)
                WeatherPlot(lesson.card)
            }
            Text(question.prompt, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            if (state.preferences.hints && !lesson.checked) {
                var showHint by remember(lesson.index) { mutableStateOf(false) }
                TextButton(onClick = { showHint = !showHint }, contentPadding = PaddingValues(horizontal = 0.dp)) {
                    Text(if (showHint) "Hide hint" else "Show a hint")
                }
                if (showHint) SupportingText(question.hint, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                question.choices.forEachIndexed { index, choice ->
                    ChoiceRow(label = choice, detail = null, selected = index == lesson.selected,
                        enabled = !lesson.checked, modifier = Modifier.testTag("answer_$index")) {
                        actions.selectAnswer(index)
                    }
                }
            }
            if (!lesson.checked) {
                Button(onClick = actions::checkAnswer, enabled = lesson.selected != null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("check_answer")) {
                    Text("Check answer")
                }
            } else {
                val correct = lesson.selected == question.correctIndex
                val colors = MaterialTheme.colorScheme
                val focus = remember { BringIntoViewRequester() }
                Column(Modifier.bringIntoViewRequester(focus), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = RoundedCornerShape(16.dp),
                        color = if (correct) colors.tertiaryContainer else colors.secondaryContainer,
                        contentColor = if (correct) colors.onTertiaryContainer else colors.onSecondaryContainer) {
                        Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(if (correct) "Correct" else "Let’s work it through",
                                style = MaterialTheme.typography.titleMedium)
                            if (!correct) Text("Answer: ${question.choices[question.correctIndex]}")
                            Text(question.explanation, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    val error = lesson.saveError
                    if (error != null) {
                        Text(error, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = colors.error)
                    }
                    Button(onClick = if (error == null) actions::advance else actions::retrySave,
                        enabled = !lesson.saving, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                            .testTag("next_question")) {
                        Text(when {
                            lesson.saving -> "Saving study…"
                            error != null -> "Try saving again"
                            lesson.index == lesson.questions.lastIndex -> "Finish study"
                            else -> "Next question"
                        })
                    }
                }
                LaunchedEffect(Unit) { focus.bringIntoView() }
            }
        }
    }
}

@Composable
private fun LessonSummary(lesson: LessonUi, actions: FolioActions) {
    FolioPage {
        PageTitle("Study complete", "${lesson.card.city.label} · ${sourceLabel(lesson.card.source)}")
        Surface(shape = PanelShape, color = CoverInk, contentColor = CoverPaper,
            modifier = Modifier.fillMaxWidth().testTag("lesson_summary")) {
            Column(Modifier.padding(23.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("FIELD STUDY RESULT", style = MaterialTheme.typography.labelSmall, color = CoverAccent)
                Text("${lesson.correctCount} of ${lesson.questions.size} correct",
                    style = MaterialTheme.typography.headlineMedium)
                Text("This study has been saved on this device.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        SectionTitle("Review your answers")
        FolioPanel {
            lesson.questions.zip(lesson.answers).forEachIndexed { index, (question, answer) ->
                if (index > 0) Rule()
                Text(question.skill.label, style = MaterialTheme.typography.titleMedium)
                val chosen = question.choices.getOrNull(answer) ?: "Unavailable"
                if (answer == question.correctIndex) {
                    SupportingText("Correct · $chosen")
                } else {
                    SupportingText("Your answer: $chosen. Correct answer: ${question.choices[question.correctIndex]}.")
                }
                Text(question.explanation, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Button(onClick = actions::openStats, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
            Text("View statistics")
        }
        OutlinedButton(onClick = actions::newLesson, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Start another study")
        }
        TextButton(onClick = actions::home, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Back to folio") }
    }
}
