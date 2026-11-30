package au.edu.jcu.weatherfolio

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceScreenTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    @Test fun openFourScreensAndFinishAnOfflineStudy() {
        val start = app.onNodeWithTag("home_practice")
        app.waitUntil(10_000) { runCatching { start.assertIsEnabled() }.isSuccess }
        capture("01-home")
        app.onNodeWithTag("nav_settings").performClick()
        app.onNodeWithTag("hints_switch").assertExists()
        capture("02-settings")
        app.onNodeWithTag("nav_home").performClick()
        start.performScrollTo().performClick()
        app.onNodeWithTag("check_answer").assertExists()
        capture("03-study")
        repeat(3) { index ->
            app.onNodeWithTag("answer_0").performScrollTo().performClick()
            app.onNodeWithTag("check_answer").performScrollTo().performClick()
            val next = app.onNodeWithTag("next_question")
            next.performScrollTo()
            if (index == 0) capture("04-explanation")
            next.performClick()
        }
        app.waitUntil(10_000) {
            runCatching { app.onNodeWithTag("lesson_summary").assertExists() }.isSuccess
        }
        capture("05-summary")
        app.onNodeWithText("View statistics").performScrollTo().performClick()
        app.waitUntil(10_000) {
            runCatching { app.onNodeWithText("OVERALL ACCURACY").assertExists() }.isSuccess
        }
        capture("06-statistics")
    }

    private fun capture(name: String) {
        app.waitForIdle()
        val image = app.onRoot().captureToImage().asAndroidBitmap()
        val directory = requireNotNull(app.activity.getExternalFilesDir("screen-check"))
        File(directory, "$name.png").outputStream().use {
            check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
