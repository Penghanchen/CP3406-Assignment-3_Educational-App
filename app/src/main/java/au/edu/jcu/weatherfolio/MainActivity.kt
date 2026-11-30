package au.edu.jcu.weatherfolio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import au.edu.jcu.weatherfolio.ui.FolioViewModel
import au.edu.jcu.weatherfolio.ui.WeatherFolioApp

class MainActivity : ComponentActivity() {
    private val model: FolioViewModel by viewModels {
        viewModelFactory {
            initializer {
                FolioViewModel((application as FolioApplication).repository, createSavedStateHandle())
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { WeatherFolioApp(model) }
    }
}
