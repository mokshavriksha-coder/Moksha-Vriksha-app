package com.example

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun welcome_screen_displays_guruji_mantra_and_continue_action() {
    // Keep the welcome screen visible; its normal 4.2-second auto-continue is not
    // part of this rendering/accessibility test.
    composeRule.mainClock.autoAdvance = false

    composeRule.onNodeWithContentDescription("Guruji").assertIsDisplayed()
    composeRule.onNodeWithText("OM NAHMAHA SHIVAYA").assertIsDisplayed()
    composeRule.onNodeWithText("Tap to hear the mantra").assertIsDisplayed()
    composeRule.onNodeWithText("Tap to continue").assertHasClickAction()
  }
}
