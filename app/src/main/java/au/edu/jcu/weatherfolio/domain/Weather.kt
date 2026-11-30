package au.edu.jcu.weatherfolio.domain

enum class City(val label: String, val zone: String, val latitude: Double, val longitude: Double) {
    SINGAPORE("Singapore", "Asia/Singapore", 1.3521, 103.8198),
    TOWNSVILLE("Townsville", "Australia/Brisbane", -19.2590, 146.8169),
    REYKJAVIK("Reykjavík", "Atlantic/Reykjavik", 64.1466, -21.9426)
}

enum class Source { EXAMPLE, FORECAST }

data class Reading(val hour: Int, val celsius: Int) {
    val timeLabel: String get() = hour.toString().padStart(2, '0') + ":00"
}

data class WeatherCard(
    val city: City,
    val date: String,
    val source: Source,
    val readings: List<Reading>
) {
    init {
        require(readings.map { it.hour } == listOf(0, 6, 12, 18))
        require(readings.all { it.celsius in -95..65 })
        require(source == Source.EXAMPLE || date.matches(Regex("""\d{4}-\d{2}-\d{2}""")))
    }
}

fun exampleCard(city: City): WeatherCard {
    val temperatures = when (city) {
        City.SINGAPORE -> listOf(26, 25, 32, 29)
        City.TOWNSVILLE -> listOf(22, 20, 31, 27)
        City.REYKJAVIK -> listOf(-4, -6, 2, -1)
    }
    return WeatherCard(city, "", Source.EXAMPLE, temperatures.mapIndexed { i, t -> Reading(i * 6, t) })
}
