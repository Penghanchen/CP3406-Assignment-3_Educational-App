package au.edu.jcu.weatherfolio.data

import androidx.room.withTransaction
import au.edu.jcu.weatherfolio.domain.Answer
import au.edu.jcu.weatherfolio.domain.City
import au.edu.jcu.weatherfolio.domain.CompletedSession
import au.edu.jcu.weatherfolio.domain.Preferences
import au.edu.jcu.weatherfolio.domain.Reading
import au.edu.jcu.weatherfolio.domain.Skill
import au.edu.jcu.weatherfolio.domain.SkillCount
import au.edu.jcu.weatherfolio.domain.Source
import au.edu.jcu.weatherfolio.domain.Statistics
import au.edu.jcu.weatherfolio.domain.WeatherCard
import au.edu.jcu.weatherfolio.domain.WeatherRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class LocalWeatherRepository(
    private val db: FolioDatabase,
    private val client: ForecastClient = OpenMeteoClient()
) : WeatherRepository {
    private val dao = db.folioDao()
    private val refreshLocks = City.values().associateWith { Mutex() }

    override val preferences = dao.observePreferences().map { row ->
        if (row == null) Preferences() else Preferences(City.valueOf(row.city), row.hints)
    }

    override fun cached(city: City): Flow<WeatherCard?> = dao.observeForecast(city.name).map { row ->
        row?.let {
            val temperatures = listOf(it.midnight, it.morning, it.noon, it.evening)
            WeatherCard(city, it.date, Source.FORECAST, temperatures.mapIndexed { i, t -> Reading(i * 6, t) })
        }
    }

    override suspend fun refresh(city: City): WeatherCard = refreshLocks.getValue(city).withLock {
        val card = client.fetch(city)
        require(card.city == city && card.source == Source.FORECAST)
        val (midnight, morning, noon, evening) = card.readings.map { it.celsius }
        dao.putForecast(ForecastRow(city.name, card.date, midnight, morning, noon, evening))
        card
    }

    override suspend fun setCity(city: City) = db.withTransaction {
        dao.insertPreferences(PreferenceRow())
        dao.updateCity(city.name)
    }

    override suspend fun setHints(enabled: Boolean) = db.withTransaction {
        dao.insertPreferences(PreferenceRow())
        dao.updateHints(enabled)
    }

    override suspend fun save(session: CompletedSession) = db.withTransaction {
        val row = SessionRow(session.id, session.endedAt, session.city.name, session.source.name)
        // A retried completion keeps the original answers and cannot increase the score twice.
        if (dao.insertSession(row) != -1L) {
            dao.insertAnswers(session.answers.map { AnswerRow(session.id, it.skill.name, it.correct) })
        }
    }

    override val stats = dao.observeSessionCount().map {
        db.withTransaction {
            val bySkill = dao.skillTotals().associateBy { it.skill }
            val skills = Skill.values().map { skill ->
                val row = bySkill[skill.name]
                SkillCount(skill, row?.correct ?: 0, row?.total ?: 0)
            }
            val recent = dao.recentSessions().map { record ->
                val row = record.session
                val answers = record.answers.map { Answer(Skill.valueOf(it.skill), it.correct) }.sortedBy { it.skill.ordinal }
                CompletedSession(row.id, row.endedAt, City.valueOf(row.city), Source.valueOf(row.source), answers)
            }
            Statistics(dao.sessionCount(), skills.sumOf { it.correct }, skills.sumOf { it.total }, skills, recent)
        }
    }

    override suspend fun clearHistory() = dao.clearSessions()
}
