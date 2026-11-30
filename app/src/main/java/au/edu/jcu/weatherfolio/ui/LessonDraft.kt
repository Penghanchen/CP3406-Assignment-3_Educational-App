package au.edu.jcu.weatherfolio.ui

import android.os.Bundle
import au.edu.jcu.weatherfolio.domain.City
import au.edu.jcu.weatherfolio.domain.Reading
import au.edu.jcu.weatherfolio.domain.Source
import au.edu.jcu.weatherfolio.domain.WeatherCard
import au.edu.jcu.weatherfolio.domain.questionsFor

internal data class LessonDraft(
    val id: String,
    val seed: Int,
    val card: WeatherCard,
    val index: Int = 0,
    val answers: List<Int> = emptyList(),
    val selected: Int? = null,
    val endedAt: Long? = null,
    val finished: Boolean = false
) {
    val questions = questionsFor(card, seed)
    val checked: Boolean get() = answers.size > index

    fun toUi(saving: Boolean, saveError: String?) = LessonUi(
        card, questions, index, answers, selected, checked, finished, saving, saveError,
        answers.indices.count { answers[it] == questions[it].correctIndex }
    )

    // A refreshed forecast can replace its cache entry while a lesson is open.
    // Keep its four readings and seed with the answers so that restored choices still match.
    fun toBundle() = Bundle().apply {
        putString("id", id)
        putInt("seed", seed)
        putString("city", card.city.name)
        putString("source", card.source.name)
        putString("date", card.date)
        putIntArray("hours", card.readings.map { it.hour }.toIntArray())
        putIntArray("temperatures", card.readings.map { it.celsius }.toIntArray())
        putInt("index", index)
        putIntArray("answers", answers.toIntArray())
        putInt("selected", selected ?: -1)
        endedAt?.let { putLong("ended", it) }
        putBoolean("finished", finished)
    }

    companion object {
        fun restore(bundle: Bundle): LessonDraft? = runCatching {
            val hours = requireNotNull(bundle.getIntArray("hours"))
            val temperatures = requireNotNull(bundle.getIntArray("temperatures"))
            require(hours.size == temperatures.size && hours.isNotEmpty())
            val card = WeatherCard(
                City.valueOf(requireNotNull(bundle.getString("city"))),
                requireNotNull(bundle.getString("date")),
                Source.valueOf(requireNotNull(bundle.getString("source"))),
                hours.indices.map { Reading(hours[it], temperatures[it]) }
            )
            LessonDraft(
                requireNotNull(bundle.getString("id")), bundle.getInt("seed"), card,
                bundle.getInt("index"), requireNotNull(bundle.getIntArray("answers")).toList(),
                bundle.getInt("selected", -1).takeIf { it >= 0 },
                bundle.getLong("ended").takeIf { bundle.containsKey("ended") }, bundle.getBoolean("finished")
            ).also { draft ->
                require(draft.index in draft.questions.indices)
                require(draft.answers.size in draft.index..draft.index + 1)
                require(draft.answers.indices.all { draft.answers[it] in draft.questions[it].choices.indices })
                require(draft.selected == null || draft.selected in draft.questions[draft.index].choices.indices)
                require(draft.endedAt == null || draft.answers.size == draft.questions.size)
            }
        }.getOrNull()
    }
}
