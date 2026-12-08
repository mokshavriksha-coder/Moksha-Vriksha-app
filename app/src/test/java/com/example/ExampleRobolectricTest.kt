package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalReminderSettings
import com.example.data.local.currentDayKey
import com.example.model.AppLanguage
import com.example.model.DonationCategory
import com.example.model.DonationRecord
import com.example.model.MathaConstants
import com.example.model.MathaMainConfig
import com.example.model.PaymentStatus
import com.example.ui.strings.AppStringsProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Ignore("Requires Robolectric android-all-instrumented download; pure JVM unit tests run in ExampleUnitTest")
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches Moksha Vriksha`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Moksha Vriksha", context.getString(R.string.app_name))
  }

  @Test
  fun `default language is Kannada and strings remain localized`() {
    assertEquals(AppLanguage.KANNADA, AppLanguage.fromCode(null))
    assertEquals(AppLanguage.KANNADA, AppLanguage.fromCode("unknown"))
    assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))

    val kn = AppStringsProvider.forLanguage(AppLanguage.KANNADA)
    val en = AppStringsProvider.forLanguage(AppLanguage.ENGLISH)
    assertTrue(kn.dailySevaTitle.contains("₹1"))
    assertTrue(en.mottoBanner.contains("300"))
    assertFalse(en.dailySevaPitch.contains("gurubasava", ignoreCase = true))
    assertFalse(kn.coupletText.contains("gurubasava", ignoreCase = true))
  }

  @Test
  fun `guruji name sanitizer enforces Abhinava Murughendra Shivacharya`() {
    assertEquals(
      "Abhinava Murughendra Shivacharya",
      MathaConstants.sanitizeGurujiName("Paramapujya Abhinava Gurubasava Shivacharya"),
    )
    assertEquals(
      "Abhinava Murughendra Shivacharya",
      MathaConstants.sanitizeGurujiName(""),
    )
    assertEquals(
      "Abhinava Murughendra Shivacharya",
      MathaMainConfig().gurujiName,
    )
  }

  @Test
  fun `client donation record never self-verifies on creation`() {
    val record = DonationRecord(
      userId = "user_1",
      amountInr = 1L,
      category = DonationCategory.DAILY_SEVA.wire,
      paymentMethod = "upi_qr",
      paymentStatus = PaymentStatus.VERIFIED.wire,
    )
    val map = record.toCreateMap()
    assertEquals(PaymentStatus.PENDING_VERIFICATION.wire, map["paymentStatus"])
    assertFalse(map.containsKey("verificationSource"))
    assertFalse(map.containsKey("verifiedByAdminUid"))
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
