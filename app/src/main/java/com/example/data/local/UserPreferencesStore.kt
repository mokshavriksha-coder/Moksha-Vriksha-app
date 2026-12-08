package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.mokshaDataStore: DataStore<Preferences> by preferencesDataStore(name = "moksha_vriksha_prefs")

data class LocalReminderSettings(
  val enabled: Boolean = true,
  val hour: Int = 20,
  val minute: Int = 30,
  val skippedDateKey: String = "",
  val pausedUntilEpochMs: Long = 0L,
  val snoozedUntilEpochMs: Long = 0L,
) {
  fun isPausedNow(nowMs: Long = System.currentTimeMillis()): Boolean = pausedUntilEpochMs > nowMs
  fun isSkippedToday(todayKey: String = currentDayKey()): Boolean = skippedDateKey == todayKey
  fun isSnoozedNow(nowMs: Long = System.currentTimeMillis()): Boolean = snoozedUntilEpochMs > nowMs
}

fun currentDayKey(nowMs: Long = System.currentTimeMillis()): String {
  val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  return fmt.format(Date(nowMs))
}

class UserPreferencesStore(private val context: Context) {
  private object Keys {
    val LANGUAGE = stringPreferencesKey("app_language")
    val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
    val REMINDER_HOUR = intPreferencesKey("reminder_hour")
    val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    val SKIPPED_DATE_KEY = stringPreferencesKey("skipped_date_key")
    val PAUSED_UNTIL_MS = longPreferencesKey("paused_until_ms")
    val SNOOZED_UNTIL_MS = longPreferencesKey("snoozed_until_ms")
    val LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
  }

  val languageFlow: Flow<AppLanguage> = context.mokshaDataStore.data.map { prefs ->
    AppLanguage.fromCode(prefs[Keys.LANGUAGE])
  }

  val reminderSettingsFlow: Flow<LocalReminderSettings> = context.mokshaDataStore.data.map { prefs ->
    LocalReminderSettings(
      enabled = prefs[Keys.REMINDER_ENABLED] ?: true,
      hour = (prefs[Keys.REMINDER_HOUR] ?: 20).coerceIn(0, 23),
      minute = (prefs[Keys.REMINDER_MINUTE] ?: 30).coerceIn(0, 59),
      skippedDateKey = prefs[Keys.SKIPPED_DATE_KEY] ?: "",
      pausedUntilEpochMs = prefs[Keys.PAUSED_UNTIL_MS] ?: 0L,
      snoozedUntilEpochMs = prefs[Keys.SNOOZED_UNTIL_MS] ?: 0L,
    )
  }

  val lastSyncFlow: Flow<Long> = context.mokshaDataStore.data.map { prefs ->
    prefs[Keys.LAST_SYNC_MS] ?: 0L
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.mokshaDataStore.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun setReminderEnabled(enabled: Boolean) {
    context.mokshaDataStore.edit {
      it[Keys.REMINDER_ENABLED] = enabled
      if (enabled) {
        it[Keys.PAUSED_UNTIL_MS] = 0L
      }
    }
  }

  suspend fun setReminderTime(hour: Int, minute: Int) {
    context.mokshaDataStore.edit {
      it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
      it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
    }
  }

  suspend fun skipToday(todayKey: String = currentDayKey()) {
    context.mokshaDataStore.edit { it[Keys.SKIPPED_DATE_KEY] = todayKey }
  }

  suspend fun clearSkip() {
    context.mokshaDataStore.edit { it[Keys.SKIPPED_DATE_KEY] = "" }
  }

  suspend fun pauseUntil(epochMs: Long) {
    context.mokshaDataStore.edit { it[Keys.PAUSED_UNTIL_MS] = epochMs }
  }

  suspend fun snoozeUntil(epochMs: Long) {
    context.mokshaDataStore.edit { it[Keys.SNOOZED_UNTIL_MS] = epochMs }
  }

  suspend fun markSynced(nowMs: Long = System.currentTimeMillis()) {
    context.mokshaDataStore.edit { it[Keys.LAST_SYNC_MS] = nowMs }
  }
}
