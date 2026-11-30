# Weather Folio

Weather Folio is an Android field notebook for students aged 13–16 who are learning to interpret temperature data. A learner studies four readings from one city, identifies the first peak, calculates the range and compares the size of changes between readings. A session takes three questions and can be completed offline.

Penghan Chen · 14758250 · CP3406 Mobile Computing · Assignment 3

## Try a field study

1. On **Home**, select **Start field study**. The initial Singapore practice card contains readings for 00:00, 06:00, 12:00 and 18:00, all in the city's local time.
2. Choose an answer and select **Check answer**. The explanation shows how the answer follows from the readings. For example, Singapore's practice values of 26, 25, 32 and 29 °C give a range of 7 °C. **Back to folio** lets you pause and resume the same study.
3. Select **Finish study** after the third question to record the session. **View statistics** shows performance by skill and the five most recent completed sessions. These records stay on the device.
4. In **Settings**, choose Singapore, Townsville or Reykjavík and adjust the hints. Try Reykjavík's example to practise with temperatures below zero. On **Home**, **Fetch forecast** retrieves a new card for that city. After a successful request, **Illustrative** and **Saved forecast** switch between the two datasets.

## Data and privacy

Each city has a bundled example for offline practice. An optional refresh requests one day of hourly forecast temperatures for the selected city's fixed coordinates and time zone. The app checks the response, selects four readings six hours apart and rounds them to whole degrees Celsius. It caches the latest successful forecast for each city in Room. The forecast date identifies the day represented by a saved card.

Learners can practise without an account or a device-location permission. A forecast request discloses the connection's IP address to the provider. Names, answers and scores are never included in that request. Clearing study history deletes completed sessions and their answers while retaining preferences and cached forecasts.

Forecast data are supplied by Open-Meteo under CC BY 4.0. Weather Folio adapts the data by sampling, rounding and generating practice questions. The bundled examples are illustrative values. [Open-Meteo Weather Forecast API](https://open-meteo.com/en/docs) · [Open-Meteo terms](https://open-meteo.com/en/terms) · [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)

## Build and run

Open the directory containing `settings.gradle.kts` in Android Studio. Install Android SDK Platform 36, select a Gradle JDK of 17 or 21, and let the Gradle wrapper sync the project. Select the `app` run configuration and an emulator or device running Android 8.0 (API 26) or later. The first build needs internet access to download Gradle and Android dependencies. The app requires no API key.

Run these commands from the project root on Windows.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

Use `./gradlew` in place of `.\gradlew.bat` on macOS or Linux. The last command needs a running emulator or connected Android device. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Implementation

| Area | Responsibility |
| --- | --- |
| `domain/` | Defines the weather card, the three data skills, seeded question generation, statistics and the repository interface. The calculation uses the same rounded values the learner sees. |
| `data/ForecastClient.kt` | Reads the Open-Meteo HTTPS response on an I/O dispatcher. It validates timestamps, units and temperature values before a forecast can replace the cache. |
| `data/FolioDatabase.kt` | Defines Room tables for preferences, forecasts, completed sessions and answers. Session and answer records are related through a foreign key. |
| `data/LocalWeatherRepository.kt` | Exposes observed data as Kotlin flows, groups answers and sessions into one transaction, and handles repeated saves without adding duplicate sessions. |
| `FolioApplication.kt` | Supplies one shared repository through manual dependency injection. |
| `ui/FolioNavigation.kt` | Connects Home, the study, Statistics and Settings with Navigation Compose. Top-level navigation switches from a bottom bar to a side rail at a width of 720 dp. |
| `ui/FolioViewModel.kt` and `ui/LessonDraft.kt` | Combine repository flows into observable screen state. A saved-state handle retains the active card, question seed and checked answers when Android recreates the activity. |
| `ui/*Screen.kt` and `ui/FieldComponents.kt` | Render Material 3 controls, the weather plot and answer feedback. The readings have a screen-reader description with the time and value of each point. |

The Kotlin sources above are under `app/src/main/java/au/edu/jcu/weatherfolio/`.

## Test coverage

- **JVM tests** in `app/src/test/` check peak ties, ranges crossing zero, changes in either direction, reproducible question order, distinct choices and rejection of incomplete data.
- **Data instrumentation tests** in `app/src/androidTest/` validate forecast decoding and exercise the repository against an in-memory Room database. Cases include a failed refresh, a repeated save and clearing completed work while retaining settings and forecasts.
- **Compose instrumentation tests** in the same source set interact with the real screens using an injected in-memory repository. They exercise a complete study, navigation away from a checked answer, settings, an explicit forecast request and restoration of a saved lesson state.
- **Device screen test** launches the production activity, finishes an offline study and captures Home, Settings, a question, feedback, the result and Statistics on the emulator.

The **Android checks** GitHub Actions workflow runs on pushes to `main` and supports manual runs. In a successful run, the `weather-folio-checks` artifact contains the test reports and six screen captures.
