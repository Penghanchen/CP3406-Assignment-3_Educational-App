package au.edu.jcu.weatherfolio

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import au.edu.jcu.weatherfolio.domain.Answer
import au.edu.jcu.weatherfolio.domain.City
import au.edu.jcu.weatherfolio.domain.CompletedSession
import au.edu.jcu.weatherfolio.domain.Preferences
import au.edu.jcu.weatherfolio.domain.Source
import au.edu.jcu.weatherfolio.domain.Statistics
import au.edu.jcu.weatherfolio.domain.WeatherCard
import au.edu.jcu.weatherfolio.domain.WeatherRepository
import au.edu.jcu.weatherfolio.domain.exampleCard
import au.edu.jcu.weatherfolio.ui.FolioViewModel
import au.edu.jcu.weatherfolio.ui.WeatherFolioApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FieldStudyFlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val repository = ScreenTestRepository()
    private val handle = SavedStateHandle()
    private lateinit var model: FolioViewModel

    @Before fun showFolio() {
        compose.runOnUiThread { model = FolioViewModel(repository, handle) }
        compose.setContent { WeatherFolioApp(model) }
        compose.waitUntil(5_000) { model.ui.value.ready }
    }

    private fun tapInPage(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo().performClick()
    }

    @Test fun checkedAnswerSurvivesBackNavigationAndCannotBeScoredTwice() {
        tapInPage("home_practice")
        compose.onNodeWithTag("check_answer").assertIsNotEnabled()
        tapInPage("answer_0")
        tapInPage("check_answer")
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("home_practice").assertTextContains("Resume field study")
        tapInPage("home_practice")
        compose.onNodeWithTag("next_question").assertIsEnabled()
        compose.runOnIdle { assertEquals(listOf(0), model.ui.value.lesson?.answers) }
        tapInPage("next_question")
        compose.onNodeWithTag("check_answer").assertIsNotEnabled()
    }

    @Test fun threeAnswersProduceOneCompletedStudyAndVisibleStatistics() {
        tapInPage("home_practice")
        repeat(3) {
            val correct = compose.runOnIdle {
                val lesson = requireNotNull(model.ui.value.lesson)
                lesson.questions[lesson.index].correctIndex
            }
            tapInPage("answer_$correct")
            tapInPage("check_answer")
            tapInPage("next_question")
        }
        compose.onNodeWithTag("lesson_summary").assertExists()
        compose.runOnIdle {
            assertEquals(1, repository.stats.value.sessions)
            assertEquals(3, repository.stats.value.correct)
        }
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("nav_stats").performClick()
        compose.onNodeWithTag("nav_settings").performClick()
        tapInPage("history_clear")
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertEquals(1, repository.stats.value.sessions) }
        tapInPage("history_clear")
        compose.onNodeWithTag("history_confirm").performClick()
        compose.runOnIdle { assertEquals(0, repository.stats.value.sessions) }
    }

    @Test fun hintsAndForecastChangeOnlyAfterExplicitActions() {
        compose.runOnIdle { assertEquals(0, repository.refreshCount) }
        compose.onNodeWithTag("nav_settings").performClick()
        tapInPage("hints_switch")
        compose.runOnIdle { assertFalse(repository.preferences.value.hints) }
        compose.onNodeWithTag("nav_home").performClick()
        repository.failRefresh = true
        tapInPage("forecast_refresh")
        compose.onNodeWithText("Couldn’t update the forecast", substring = true).assertExists()
        compose.runOnIdle { assertEquals(Source.EXAMPLE, model.ui.value.card.source) }
        repository.failRefresh = false
        tapInPage("forecast_refresh")
        compose.waitUntil(5_000) { model.ui.value.card.source == Source.FORECAST }
        compose.runOnIdle { assertEquals(2, repository.refreshCount) }
    }

    @Test fun savedStateRestoresTheSameQuestionAndCheckedChoice() {
        tapInPage("home_practice")
        tapInPage("answer_1")
        tapInPage("check_answer")
        val original = compose.runOnIdle { requireNotNull(model.ui.value.lesson) }
        val restored = compose.runOnUiThread {
            val values = handle.keys().associateWith { handle.get<Any?>(it) }
            FolioViewModel(repository, SavedStateHandle(values))
        }
        compose.waitUntil(5_000) { restored.ui.value.ready }
        compose.runOnIdle {
            assertEquals(original, restored.ui.value.lesson)
            assertTrue(requireNotNull(restored.ui.value.lesson).checked)
        }
    }
}

private class ScreenTestRepository : WeatherRepository {
    override val preferences = MutableStateFlow(Preferences())
    override val stats = MutableStateFlow(Statistics())
    private val cards = MutableStateFlow<Map<City, WeatherCard>>(emptyMap())
    var refreshCount = 0
    var failRefresh = false

    override fun cached(city: City) = cards.map { it[city] }

    override suspend fun refresh(city: City): WeatherCard {
        refreshCount++
        check(!failRefresh)
        val forecast = exampleCard(city).copy(date = "2026-11-30", source = Source.FORECAST)
        cards.value = cards.value + (city to forecast)
        return forecast
    }

    override suspend fun setCity(city: City) { preferences.value = preferences.value.copy(city = city) }
    override suspend fun setHints(enabled: Boolean) { preferences.value = preferences.value.copy(hints = enabled) }

    override suspend fun save(session: CompletedSession) {
        val history = (stats.value.recent + session).distinctBy { it.id }
        val answers = history.flatMap { it.answers }
        stats.value = Statistics(
            sessions = history.size, correct = answers.count(Answer::correct),
            total = answers.size, recent = history
        )
    }

    override suspend fun clearHistory() { stats.value = Statistics() }
}
