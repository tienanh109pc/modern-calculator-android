package dev.expressive.calculator

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Launches the real activity in Robolectric, taps keys and checks what the display shows. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenTest {

    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun tap(desc: String) = compose.onNodeWithContentDescription(desc).performClick()

    @Test fun lightTheme() {
        listOf("1", "2", "3", "4", "Cộng", "5", "6", "Nhân", "Dấu ngoặc", "7", "Trừ", "2", "Dấu ngoặc")
            .forEach(::tap)
        compose.onNodeWithText("1,234+56×(7−2)").assertExists()
        compose.onNodeWithText("1,514").assertExists()
        tap("Bằng")
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("1,514").assertExists()
    }

    @Config(qualifiers = "w411dp-h891dp-night-xxhdpi")
    @Test fun darkThemeDivideByZero() {
        listOf("9", "Chia", "0", "Bằng").forEach(::tap)
        compose.onNodeWithText("Không thể chia cho 0").assertExists()
    }

    @Config(qualifiers = "w891dp-h411dp-xxhdpi")
    @Test fun landscape() {
        listOf("8", "Chia", "3").forEach(::tap)
    }
}
