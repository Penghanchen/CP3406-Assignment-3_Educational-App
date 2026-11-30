package au.edu.jcu.weatherfolio.data

import au.edu.jcu.weatherfolio.domain.City
import au.edu.jcu.weatherfolio.domain.Reading
import au.edu.jcu.weatherfolio.domain.Source
import au.edu.jcu.weatherfolio.domain.WeatherCard
import java.io.IOException
import java.net.URL
import java.net.URLEncoder
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

fun interface ForecastClient {
    suspend fun fetch(city: City): WeatherCard
}

class OpenMeteoClient : ForecastClient {
    override suspend fun fetch(city: City): WeatherCard = withContext(Dispatchers.IO) {
        val timeZone = URLEncoder.encode(city.zone, "UTF-8")
        val url = URL(
            "https://api.open-meteo.com/v1/forecast?latitude=${city.latitude}&longitude=${city.longitude}" +
                "&hourly=temperature_2m&temperature_unit=celsius&forecast_days=1&timezone=$timeZone"
        )
        val connection = url.openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode != 200) throw IOException("The forecast service is unavailable.")
            val json = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            decodeForecast(city, JSONObject(json))
        } finally {
            connection.disconnect()
        }
    }
}

internal fun decodeForecast(city: City, response: JSONObject): WeatherCard {
    require(response.getJSONObject("hourly_units").getString("temperature_2m") == "°C")
    val hours = response.getJSONObject("hourly")
    val time = hours.getJSONArray("time")
    val value = hours.getJSONArray("temperature_2m")
    // Each study city has a fixed UTC offset, so its local calendar day has exactly 24 forecast slots.
    require(time.length() == 24 && value.length() == 24)
    val date = time.getString(0).substringBefore('T')
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
    val position = ParsePosition(0)
    require(date.length == 10 && formatter.parse(date, position) != null && position.index == date.length)
    val readings = mutableListOf<Reading>()
    for (hour in 0 until 24) {
        val stamp = date + "T" + hour.toString().padStart(2, '0') + ":00"
        require(time.getString(hour) == stamp)
        val temperature = value.get(hour) as? Number ?: throw IOException("A forecast reading is missing.")
        val degrees = temperature.toDouble()
        require(degrees.isFinite() && degrees in -95.0..65.0)
        if (hour % 6 == 0) readings += Reading(hour, degrees.roundToInt())
    }
    return WeatherCard(city, date, Source.FORECAST, readings)
}
