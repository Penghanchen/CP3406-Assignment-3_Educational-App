package au.edu.jcu.weatherfolio.domain

import kotlin.math.abs
import kotlin.random.Random

enum class Skill(val label: String) {
    PEAK("Find the peak"), RANGE("Calculate range"), CHANGE("Compare changes")
}

data class Question(
    val skill: Skill,
    val prompt: String,
    val choices: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val hint: String
)

fun questionsFor(card: WeatherCard, seed: Int): List<Question> {
    val random = Random(seed)
    val readings = card.readings
    val peak = readings.maxBy { it.celsius }
    val minimum = readings.minOf { it.celsius }
    val range = peak.celsius - minimum
    val peakTimes = readings.filter { it.celsius == peak.celsius }
    val peakExplanation = if (peakTimes.size == 1) {
        "${peak.timeLabel} has the highest reading, ${peak.celsius} °C."
    } else {
        val times = peakTimes.joinToString(", ") { it.timeLabel }
        "The highest value, ${peak.celsius} °C, occurs at $times. The first is ${peak.timeLabel}."
    }
    val peakQuestion = question(
        Skill.PEAK, "Which time first shows the highest temperature?",
        readings.map { it.timeLabel }, peak.timeLabel, peakExplanation,
        "Compare all four temperatures. If the maximum occurs twice or more, use the earliest time.", random
    )
    val distractors = listOf(range + 1, range + 2, abs(range - 1), abs(range - 2), range / 2)
        .distinct().filter { it != range }.shuffled(random).take(2)
    val rangeQuestion = question(
        Skill.RANGE, "What is the temperature range across the four readings?",
        (distractors + range).map { "$it °C" }, "$range °C",
        "Subtract the lowest reading from the highest: ${peak.celsius} − ($minimum) = $range °C.",
        "The range is the largest temperature minus the smallest.", random
    )
    val intervals = readings.zipWithNext()
    val changes = intervals.map { (a, b) -> abs(b.celsius - a.celsius) }
    val largest = random.nextBoolean()
    val direction = if (largest) "largest" else "smallest"
    val target = if (largest) changes.max() else changes.min()
    val labels = intervals.map { (a, b) -> "${a.timeLabel}–${b.timeLabel}" }
    val first = changes.indexOf(target)
    val changeExplanation = changes.mapIndexed { i, change -> "${labels[i]}: $change °C" }.joinToString(", ")
    val changeQuestion = question(
        Skill.CHANGE, "Which period shows the $direction change in either direction? Choose the earliest if tied.",
        labels, labels[first], "$changeExplanation. The first period with the $direction change is ${labels[first]}.",
        "Find the distance between each pair of neighbouring values. A fall of 3 °C counts the same as a rise of 3 °C.", random
    )
    return listOf(peakQuestion, rangeQuestion, changeQuestion)
}

private fun question(
    skill: Skill, prompt: String, options: List<String>, answer: String,
    explanation: String, hint: String, random: Random
): Question {
    val choices = options.shuffled(random)
    return Question(skill, prompt, choices, choices.indexOf(answer), explanation, hint)
}
