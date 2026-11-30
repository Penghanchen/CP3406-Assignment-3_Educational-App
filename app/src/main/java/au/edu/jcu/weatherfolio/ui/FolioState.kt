package au.edu.jcu.weatherfolio.ui

import au.edu.jcu.weatherfolio.domain.City
import au.edu.jcu.weatherfolio.domain.Preferences
import au.edu.jcu.weatherfolio.domain.Question
import au.edu.jcu.weatherfolio.domain.Source
import au.edu.jcu.weatherfolio.domain.Statistics
import au.edu.jcu.weatherfolio.domain.WeatherCard
import au.edu.jcu.weatherfolio.domain.exampleCard

data class FolioUiState(
    val preferences: Preferences = Preferences(),
    val card: WeatherCard = exampleCard(City.SINGAPORE),
    val hasForecast: Boolean = false,
    val loadingForecast: Boolean = false,
    val forecastMessage: String? = null,
    val statistics: Statistics = Statistics(),
    val lesson: LessonUi? = null,
    val ready: Boolean = false
)

data class LessonUi(
    val card: WeatherCard,
    val questions: List<Question>,
    val index: Int,
    val answers: List<Int>,
    val selected: Int?,
    val checked: Boolean,
    val finished: Boolean,
    val saving: Boolean,
    val saveError: String?,
    val correctCount: Int
)

interface FolioActions {
    fun openLesson()
    fun newLesson()
    fun home()
    fun openStats()
    fun openSettings()
    fun selectCity(city: City)
    fun setHints(enabled: Boolean)
    fun selectSource(source: Source)
    fun refreshForecast()
    fun selectAnswer(index: Int)
    fun checkAnswer()
    fun advance()
    fun retrySave()
    fun clearHistory()
}
