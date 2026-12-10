package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalReminderSettings
import com.example.data.local.currentDayKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @Test
  fun `app name matches Moksha Vriksha`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Moksha Vriksha", context.getString(R.string.app_name))
  }

  @Test
  fun `reminder settings accurately evaluate pause skip and snooze windows`() {
    val now = 1_700_000_000_000L
    val today = currentDayKey(now)
    val base = LocalReminderSettings(enabled = true, hour = 20, minute = 30)
    assertFalse(base.isPausedNow(now))
    assertFalse(base.isSkippedToday(today))
    assertFalse(base.isSnoozedNow(now))

    assertTrue(base.copy(pausedUntilEpochMs = now + 10_000L).isPausedNow(now))
    assertTrue(base.copy(skippedDateKey = today).isSkippedToday(today))
    assertTrue(base.copy(snoozedUntilEpochMs = now + 60_000L).isSnoozedNow(now))
  }
}
