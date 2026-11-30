package au.edu.jcu.weatherfolio

import android.app.Application
import au.edu.jcu.weatherfolio.data.FolioDatabase
import au.edu.jcu.weatherfolio.data.LocalWeatherRepository
import au.edu.jcu.weatherfolio.domain.WeatherRepository

class FolioApplication : Application() {
    val repository: WeatherRepository by lazy {
        LocalWeatherRepository(FolioDatabase.create(this))
    }
}
