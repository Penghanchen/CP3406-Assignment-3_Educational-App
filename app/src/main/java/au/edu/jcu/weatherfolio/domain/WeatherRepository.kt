package au.edu.jcu.weatherfolio.domain

import kotlinx.coroutines.flow.Flow

data class Preferences(val city: City = City.SINGAPORE, val hints: Boolean = true)
data class Answer(val skill: Skill, val correct: Boolean)

data class CompletedSession(
    val id: String,
    val endedAt: Long,
    val city: City,
    val source: Source,
    val answers: List<Answer>
) {
    init {
        require(id.isNotBlank() && endedAt >= 0)
        require(answers.size == Skill.values().size && answers.map { it.skill }.toSet() == Skill.values().toSet())
    }
    val score: Int get() = answers.count { it.correct }
}

data class SkillCount(val skill: Skill, val correct: Int, val total: Int)
data class Statistics(
    val sessions: Int = 0,
    val correct: Int = 0,
    val total: Int = 0,
    val skills: List<SkillCount> = emptyList(),
    val recent: List<CompletedSession> = emptyList()
)

interface WeatherRepository {
    val preferences: Flow<Preferences>
    val stats: Flow<Statistics>
    fun cached(city: City): Flow<WeatherCard?>
    suspend fun refresh(city: City): WeatherCard
    suspend fun setCity(city: City)
    suspend fun setHints(enabled: Boolean)
    suspend fun save(session: CompletedSession)
    suspend fun clearHistory()
}
