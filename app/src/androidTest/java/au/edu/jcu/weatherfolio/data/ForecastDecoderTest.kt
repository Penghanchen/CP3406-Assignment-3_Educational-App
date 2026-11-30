package au.edu.jcu.weatherfolio.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import au.edu.jcu.weatherfolio.domain.City
import au.edu.jcu.weatherfolio.domain.Source
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ForecastDecoderTest {
    private fun response(): JSONObject {
        val times = JSONArray((0..23).map { "2025-04-12T" + it.toString().padStart(2, '0') + ":00" })
        val temperatures = JSONArray((0..23).map { it / 2.0 - 5.4 })
        return JSONObject().apply {
            put("hourly_units", JSONObject().put("temperature_2m", "°C"))
            put("hourly", JSONObject().put("time", times).put("temperature_2m", temperatures))
        }
    }

    @Test fun sixHourReadingsUseTheSameRoundedValuesAsTheLesson() {
        val card = decodeForecast(City.REYKJAVIK, response())
        assertEquals("2025-04-12", card.date)
        assertEquals(Source.FORECAST, card.source)
        assertEquals(listOf(-5, -2, 1, 4), card.readings.map { it.celsius })
    }

    @Test fun missingUnitTruncatedValuesNullsAndOutOfOrderTimesAreRejected() {
        val invalid = listOf(
            response().apply { remove("hourly_units") },
            response().apply { getJSONObject("hourly").put("temperature_2m", JSONArray()) },
            response().apply { getJSONObject("hourly").getJSONArray("temperature_2m").put(3, JSONObject.NULL) },
            response().apply { getJSONObject("hourly").getJSONArray("time").put(6, "2025-04-12T05:00") }
        )
        invalid.forEach { assertTrue(runCatching { decodeForecast(City.SINGAPORE, it) }.isFailure) }
    }
}
