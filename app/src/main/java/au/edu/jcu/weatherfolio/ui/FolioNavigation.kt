package au.edu.jcu.weatherfolio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import au.edu.jcu.weatherfolio.domain.City
import au.edu.jcu.weatherfolio.domain.Source

private enum class Section(val route: String, val title: String) {
    HOME("home", "Home"), STATS("stats", "Statistics"), SETTINGS("settings", "Settings")
}
private const val PRACTICE = "practice"

private fun NavHostController.goTo(section: Section) {
    if (currentDestination?.route == section.route) return
    if (section == Section.HOME && popBackStack(Section.HOME.route, false)) return
    navigate(section.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private class NavigationActions(
    private val nav: NavHostController, private val model: FolioViewModel
) : FolioActions {
    override fun openLesson() {
        if (model.startOrResume()) nav.navigate(PRACTICE) { launchSingleTop = true }
    }
    override fun newLesson() = openLesson()
    override fun home() = nav.goTo(Section.HOME)
    override fun openStats() = nav.goTo(Section.STATS)
    override fun openSettings() = nav.goTo(Section.SETTINGS)
    override fun selectCity(city: City) = model.selectCity(city)
    override fun setHints(enabled: Boolean) = model.setHints(enabled)
    override fun selectSource(source: Source) = model.selectSource(source)
    override fun refreshForecast() = model.refreshForecast()
    override fun selectAnswer(index: Int) = model.selectAnswer(index)
    override fun checkAnswer() = model.checkAnswer()
    override fun advance() = model.advance()
    override fun retrySave() = model.retrySave()
    override fun clearHistory() = model.clearHistory()
}

@Composable
fun WeatherFolioApp(model: FolioViewModel) {
    WeatherFolioTheme {
        val nav = rememberNavController()
        val actions = remember(nav, model) { NavigationActions(nav, model) }
        val state by model.ui.collectAsStateWithLifecycle()
        val notice by model.notice.collectAsStateWithLifecycle()
        val snackbar = remember { SnackbarHostState() }
        val entry by nav.currentBackStackEntryAsState()
        val route = entry?.destination?.route ?: Section.HOME.route
        LaunchedEffect(notice) {
            notice?.let { message ->
                snackbar.showSnackbar(message)
                model.dismissNotice(message)
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 720.dp
            val showNavigation = route != PRACTICE
            Scaffold(
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    if (showNavigation && !wide) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            Section.entries.forEach { section ->
                                NavigationBarItem(
                                    selected = route == section.route, onClick = { nav.goTo(section) },
                                    icon = { SectionIcon(section) }, label = { Text(section.title) },
                                    modifier = Modifier.testTag("nav_${section.route}")
                                )
                            }
                        }
                    }
                }
            ) { insets ->
                Row(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets)) {
                    if (wide && showNavigation) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Section.entries.forEach { section ->
                                NavigationRailItem(
                                    selected = route == section.route, onClick = { nav.goTo(section) },
                                    icon = { SectionIcon(section) }, label = { Text(section.title) },
                                    modifier = Modifier.testTag("nav_${section.route}")
                                )
                            }
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        NavHost(nav, Section.HOME.route) {
                            composable(Section.HOME.route) { HomeScreen(state, actions) }
                            composable(Section.STATS.route) { StatsScreen(state, actions) }
                            composable(Section.SETTINGS.route) { SettingsScreen(state, actions) }
                            composable(PRACTICE) { LessonScreen(state, actions) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionIcon(section: Section) {
    val color = androidx.compose.material3.LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        val u = size.minDimension / 24f
        fun line(x1: Int, y1: Int, x2: Int, y2: Int) = drawLine(
            color, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), 1.8f * u, StrokeCap.Round
        )
        when (section) {
            Section.HOME -> {
                val outline = Path().apply {
                    moveTo(3 * u, 10 * u)
                    lineTo(12 * u, 3 * u)
                    lineTo(21 * u, 10 * u)
                    moveTo(5 * u, 9 * u)
                    lineTo(5 * u, 20 * u)
                    lineTo(10 * u, 20 * u)
                    lineTo(10 * u, 14 * u)
                    lineTo(14 * u, 14 * u)
                    lineTo(14 * u, 20 * u)
                    lineTo(19 * u, 20 * u)
                    lineTo(19 * u, 9 * u)
                }
                drawPath(outline, color, style = Stroke(1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            Section.STATS -> {
                line(4, 20, 20, 20)
                line(6, 16, 6, 12)
                line(12, 16, 12, 5)
                line(18, 16, 18, 9)
            }
            Section.SETTINGS -> {
                line(3, 7, 21, 7)
                line(3, 17, 21, 17)
                drawCircle(color, 3 * u, Offset(9 * u, 7 * u))
                drawCircle(color, 3 * u, Offset(16 * u, 17 * u))
            }
        }
    }
}
