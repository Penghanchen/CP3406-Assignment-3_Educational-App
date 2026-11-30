package au.edu.jcu.weatherfolio.ui

import android.os.Bundle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import au.edu.jcu.weatherfolio.domain.Answer
import au.edu.jcu.weatherfolio.domain.City
import au.edu.jcu.weatherfolio.domain.CompletedSession
import au.edu.jcu.weatherfolio.domain.Preferences
import au.edu.jcu.weatherfolio.domain.Source
import au.edu.jcu.weatherfolio.domain.WeatherCard
import au.edu.jcu.weatherfolio.domain.WeatherRepository
import au.edu.jcu.weatherfolio.domain.exampleCard
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class FolioViewModel(
    private val repository: WeatherRepository,
    private val saved: SavedStateHandle
) : ViewModel() {
    private data class ForecastStatus(
        val city: City? = null, val loading: Boolean = false, val message: String? = null
    )
    private data class LibraryCard(
        val preferences: Preferences, val card: WeatherCard, val hasForecast: Boolean,
        val status: ForecastStatus
    )
    private data class SaveStatus(val saving: Boolean = false, val error: String? = null)

    private val draft = MutableStateFlow(saved.get<Bundle>("lesson")?.let(LessonDraft::restore))
    private val saveStatus = MutableStateFlow(SaveStatus())
    private val forecastStatus = MutableStateFlow(ForecastStatus())
    private val source = saved.getStateFlow("source", Source.EXAMPLE.name)
    private val historyWrites = Mutex()
    private var forecastJob: Job? = null
    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> get() = _notice

    @OptIn(ExperimentalCoroutinesApi::class)
    private val library = combine(
        repository.preferences.flatMapLatest { prefs -> repository.cached(prefs.city).map { prefs to it } },
        source, forecastStatus
    ) { (prefs, cached), preferred, status ->
        val card = cached?.takeIf { preferred == Source.FORECAST.name } ?: exampleCard(prefs.city)
        LibraryCard(prefs, card, cached != null, status.takeIf { it.city == prefs.city } ?: ForecastStatus())
    }

    val ui = combine(library, repository.stats, draft, saveStatus) { libraryCard, stats, lesson, saving ->
        FolioUiState(
            libraryCard.preferences, libraryCard.card, libraryCard.hasForecast,
            libraryCard.status.loading, libraryCard.status.message, stats,
            lesson?.toUi(saving.saving, saving.error), ready = true
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FolioUiState())

    init {
        // An interrupted write uses the same primary key on every retry.
        if (draft.value?.endedAt != null && draft.value?.finished == false) retrySave()
    }

    private fun setDraft(value: LessonDraft?) {
        saved["lesson"] = value?.toBundle()
        draft.value = value
    }

    fun startOrResume(): Boolean {
        if (!ui.value.ready) return false
        if (draft.value?.finished != false) {
            val id = UUID.randomUUID()
            saveStatus.value = SaveStatus()
            setDraft(LessonDraft(id.toString(), id.hashCode(), ui.value.card))
        }
        return true
    }

    fun selectAnswer(index: Int) {
        val current = draft.value ?: return
        if (!current.checked && index in current.questions[current.index].choices.indices) {
            setDraft(current.copy(selected = index))
        }
    }

    fun checkAnswer() {
        val current = draft.value ?: return
        val choice = current.selected ?: return
        if (!current.checked) setDraft(current.copy(answers = current.answers + choice))
    }

    fun advance() {
        val current = draft.value ?: return
        if (!current.checked || current.finished || saveStatus.value.saving) return
        if (current.index < current.questions.lastIndex) {
            setDraft(current.copy(index = current.index + 1, selected = null))
        } else {
            if (current.endedAt == null) setDraft(current.copy(endedAt = System.currentTimeMillis()))
            retrySave()
        }
    }

    fun retrySave() {
        val current = draft.value ?: return
        val end = current.endedAt ?: return
        if (current.finished || saveStatus.value.saving) return
        saveStatus.value = SaveStatus(saving = true)
        viewModelScope.launch {
            try {
                historyWrites.withLock {
                    if (draft.value?.id != current.id) return@withLock
                    val answers = current.questions.mapIndexed { index, question ->
                        Answer(question.skill, question.correctIndex == current.answers[index])
                    }
                    repository.save(CompletedSession(current.id, end, current.card.city, current.card.source, answers))
                    setDraft(current.copy(finished = true))
                }
                saveStatus.value = SaveStatus()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                saveStatus.value = SaveStatus(error = "Your answers are still here. Try saving this practice again.")
            }
        }
    }

    fun selectSource(value: Source) {
        if (value == Source.EXAMPLE || ui.value.hasForecast) {
            saved["source"] = value.name
        }
    }

    fun refreshForecast() {
        if (!ui.value.ready || forecastJob?.isActive == true) return
        val city = ui.value.preferences.city
        forecastStatus.value = ForecastStatus(city, loading = true)
        forecastJob = viewModelScope.launch {
            try {
                repository.refresh(city)
                saved["source"] = Source.FORECAST.name
                forecastStatus.value = ForecastStatus(city, message = "Updated the forecast for ${city.label}.")
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                forecastStatus.value = ForecastStatus(
                    city, message = "Couldn’t update the forecast. Your saved material is still available."
                )
            }
        }
    }

    fun selectCity(city: City) {
        if (city == ui.value.preferences.city) return
        forecastJob?.cancel()
        forecastStatus.value = ForecastStatus()
        saved["source"] = Source.EXAMPLE.name
        perform("Couldn’t save the study city.") { repository.setCity(city) }
    }

    fun setHints(enabled: Boolean) {
        perform("Couldn’t save the hint setting.") { repository.setHints(enabled) }
    }

    fun clearHistory() {
        perform("Couldn’t clear practice history.") {
            historyWrites.withLock {
                repository.clearHistory()
                if (draft.value?.endedAt != null) {
                    setDraft(null)
                    saveStatus.value = SaveStatus()
                }
            }
            _notice.value = "Practice history cleared."
        }
    }

    private fun perform(failureMessage: String, action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _notice.value = failureMessage
            }
        }
    }

    fun dismissNotice(message: String) {
        _notice.compareAndSet(message, null)
    }
}
