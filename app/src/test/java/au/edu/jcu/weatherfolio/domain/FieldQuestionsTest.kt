package au.edu.jcu.weatherfolio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FieldQuestionsTest {
    private fun card(vararg values: Int) = WeatherCard(
        City.REYKJAVIK, "", Source.EXAMPLE, values.mapIndexed { i, t -> Reading(i * 6, t) }
    )

    private fun Question.answer() = choices[correctIndex]

    @Test fun peakTiesUseTheFirstTime() {
        val question = questionsFor(card(-8, -3, -3, -6), 8)[0]
        assertEquals("06:00", question.answer())
        assertTrue(question.explanation.contains("12:00"))
    }

    @Test fun rangeCrossesZero() {
        val question = questionsFor(card(-6, -1, 5, 2), 21)[1]
        assertEquals("11 °C", question.answer())
    }

    @Test fun equalReadingsHaveOneCorrectChoiceForEverySkill() {
        val questions = questionsFor(card(4, 4, 4, 4), 16)
        assertEquals(listOf("00:00", "0 °C", "00:00–06:00"), questions.map { it.answer() })
        questions.forEach { assertEquals(it.choices.distinct(), it.choices) }
    }

    @Test fun absoluteChangesIncludeFallsAndUseTheEarliestTiedInterval() {
        val deck = card(10, 4, 8, 2)
        val questions = (0..30).map { questionsFor(deck, it)[2] }
        val largest = questions.filter { "largest" in it.prompt }
        val smallest = questions.filter { "smallest" in it.prompt }
        assertTrue(largest.isNotEmpty() && smallest.isNotEmpty())
        assertTrue(largest.all { it.answer() == "00:00–06:00" })
        assertTrue(smallest.all { it.answer() == "06:00–12:00" })
    }

    @Test fun seedRecreatesTheExactQuestionsAndOptions() {
        val deck = exampleCard(City.TOWNSVILLE)
        assertEquals(questionsFor(deck, 78), questionsFor(deck, 78))
        assertTrue((0..20).map { questionsFor(deck, it) }.distinct().size > 1)
    }

    @Test fun allSamplesAndSeedsGiveValidAnswerSets() {
        for (city in City.values()) {
            assertEquals(Source.EXAMPLE, exampleCard(city).source)
            for (seed in -10..10) {
                val questions = questionsFor(exampleCard(city), seed)
                assertEquals(Skill.values().toList(), questions.map { it.skill })
                questions.forEach {
                    assertEquals(it.choices.size, it.choices.distinct().size)
                    assertTrue(it.choices.size >= 3)
                    assertTrue(it.correctIndex in it.choices.indices)
                    assertFalse(it.hint.isBlank() || it.explanation.isBlank())
                }
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun incompleteDaysCannotBecomeQuestions() {
        card(1, 2, 3)
    }

    @Test(expected = IllegalArgumentException::class)
    fun onlyCompleteSessionsCanBeCounted() {
        CompletedSession("unfinished", 4, City.SINGAPORE, Source.EXAMPLE, listOf(Answer(Skill.RANGE, true)))
    }
}
