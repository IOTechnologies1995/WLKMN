package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.TapeFilterPreset
import com.example.data.formatDurationMs
import com.example.ui.WlkmnApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name is WLKMN`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("WLKMN", appName)
    }

    @Test
    fun `tape filter presets attenuate high frequencies relative to clean digital`() {
        val ferricBands = TapeFilterPreset.TYPE_I_FERRIC.bandsMb
        val wornBands = TapeFilterPreset.WORN_CASSETTE.bandsMb
        assertEquals(5, ferricBands.size)
        assertTrue(ferricBands.last() < 0)
        assertTrue(wornBands.last() < ferricBands.last())
        assertEquals("03:05", formatDurationMs(185_000L))
    }

    @Test
    fun `launch splash shows spinning cassette and transitions to song list`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            WlkmnApp(showLaunchSplash = true)
        }

        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.onNodeWithTag("wlkmn_launch_splash").assertIsDisplayed()
        composeRule.onNodeWithTag("splash_spinning_cassette", useUnmergedTree = true).assertIsDisplayed()

        // Tap splash to dismiss immediately into the song list
        composeRule.onNodeWithTag("wlkmn_launch_splash").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.onNodeWithText("WLKMN — Side A Mixtape List").assertIsDisplayed()
    }

    @Test
    fun `navigation, FF REW transport controls, and full customizer options work`() {
        composeRule.setContent {
            WlkmnApp(showLaunchSplash = false)
        }

        // Handwritten song list header is visible
        composeRule.onNodeWithText("WLKMN — Side A Mixtape List").assertIsDisplayed()

        // Navigate to Cassette Deck and confirm REW & FF keys replace skip buttons
        composeRule.onNodeWithTag("nav_cassette_deck").performClick()
        composeRule.onNodeWithTag("transport_rewind_button").assertIsDisplayed()
        composeRule.onNodeWithTag("transport_play_pause_button").assertIsDisplayed()
        composeRule.onNodeWithTag("transport_fast_forward_button").assertIsDisplayed()
        composeRule.onNodeWithTag("deck_tape_filter_badge").assertIsDisplayed()

        // Open Customizer Studio and exercise custom label, reels, colors, fonts, shell, and EQ preset
        composeRule.onNodeWithTag("deck_tape_filter_badge").performClick()
        composeRule.onNodeWithTag("custom_label_title_input").performScrollTo().performTextInput("SUMMER MIX 88")
        composeRule.onNodeWithTag("label_style_racing_stripe").performScrollTo().performClick()
        composeRule.onNodeWithTag("reel_style_studio_nab").performScrollTo().performClick()
        composeRule.onNodeWithTag("color_scheme_cyber_chrome").performScrollTo().performClick()
        composeRule.onNodeWithTag("font_style_sharpie_marker").performScrollTo().performClick()
        composeRule.onNodeWithTag("shell_navy_walkman").performScrollTo().performClick()
        composeRule.onNodeWithTag("preset_worn_cassette").performScrollTo().performClick()
    }

    @Test
    @Config(qualifiers = "w915dp-h412dp-land")
    fun `landscape orientation shows full screen cassette tape with FF and REW HUD`() {
        composeRule.setContent {
            WlkmnApp(showLaunchSplash = false)
        }

        composeRule.onNodeWithTag("landscape_cassette_root").assertIsDisplayed()
        composeRule.onNodeWithTag("landscape_full_cassette", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("landscape_rewind_button").assertIsDisplayed()
        composeRule.onNodeWithTag("landscape_play_pause_button").assertIsDisplayed()
        composeRule.onNodeWithTag("landscape_fast_forward_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_song_list").assertDoesNotExist()
    }
}
