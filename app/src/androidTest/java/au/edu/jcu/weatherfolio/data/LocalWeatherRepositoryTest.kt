package au.edu.jcu.weatherfolio.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import au.edu.jcu.weatherfolio.domain.Answer
import au.edu.jcu.weatherfolio.domain.City
import au.edu.jcu.weatherfolio.domain.CompletedSession
import au.edu.jcu.weatherfolio.domain.Preferences
import au.edu.jcu.weatherfolio.domain.Skill
import au.edu.jcu.weatherfolio.domain.Source
import au.edu.jcu.weatherfolio.domain.exampleCard
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalWeatherRepositoryTest {
    private lateinit var database: FolioDatabase
    private lateinit var repository: LocalWeatherRepository
    private var offline = false

    @Before fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, FolioDatabase::class.java).build()
        repository = LocalWeatherRepository(database) { city ->
            if (offline) throw IOException("Offline")
            exampleCard(city).copy(date = "2025-04-12", source = Source.FORECAST)
        }
    }

    @After fun close() = database.close()

    private fun session(id: String, time: Long) = CompletedSession(
        id, time, City.TOWNSVILLE, Source.EXAMPLE,
        Skill.values().map { Answer(it, it != Skill.CHANGE) }
    )

    @Test fun repeatedCompletionCountsOnceAndTotalsIncludeAllSessions() = runBlocking {
        for (i in 1..7) {
            val result = session("round-$i", i.toLong())
            repository.save(result)
            repository.save(result)
        }
        val stats = repository.stats.first()
        assertEquals(7, stats.sessions)
        assertEquals(21, stats.total)
        assertEquals(14, stats.correct)
        assertEquals(0, stats.skills.single { it.skill == Skill.CHANGE }.correct)
        assertEquals((7 downTo 3).map { "round-$it" }, stats.recent.map { it.id })
    }

    @Test fun clearingHistoryPreservesPreferencesAndForecasts() = runBlocking {
        repository.setHints(false)
        repository.setCity(City.REYKJAVIK)
        val cached = repository.refresh(City.REYKJAVIK)
        repository.save(session("one", 1))
        repository.clearHistory()
        assertEquals(0, repository.stats.first().total)
        assertEquals(0, repository.stats.first().sessions)
        assertEquals(Preferences(City.REYKJAVIK, false), repository.preferences.first())
        assertEquals(cached, repository.cached(City.REYKJAVIK).first())
    }

    @Test fun failedRefreshKeepsPreviousForecastAndIsolatesCities() = runBlocking {
        val original = repository.refresh(City.SINGAPORE)
        offline = true
        try {
            repository.refresh(City.SINGAPORE)
            fail("Refresh should fail offline")
        } catch (_: IOException) {
            assertEquals(original, repository.cached(City.SINGAPORE).first())
        }
        assertNull(repository.cached(City.TOWNSVILLE).first())
    }
}
