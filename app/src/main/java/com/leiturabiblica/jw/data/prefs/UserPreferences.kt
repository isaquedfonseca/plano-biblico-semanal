package com.leiturabiblica.jw.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

enum class ThemeMode(val labelPt: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Escuro");

    companion object {
        fun fromString(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

enum class WorkbookTargetWeek(val labelPt: String) {
    NEXT_WEEK("Semana seguinte"),
    CURRENT_WEEK("Semana corrente");

    companion object {
        fun fromString(value: String?): WorkbookTargetWeek =
            entries.firstOrNull { it.name == value } ?: NEXT_WEEK
    }
}

data class UserPrefs(
    val wtLocale: String = "TPO",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val autoRecalculate: Boolean = false,
    val activePlanId: Long = -1L,
    val cycleStartDayOfWeek: Int = DayOfWeek.WEDNESDAY.value,
    val workbookTargetWeek: WorkbookTargetWeek = WorkbookTargetWeek.NEXT_WEEK
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val WT_LOCALE = stringPreferencesKey("wt_locale")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val AUTO_RECALCULATE = booleanPreferencesKey("auto_recalculate")
        val ACTIVE_PLAN_ID = longPreferencesKey("active_plan_id")
        val CYCLE_START_DAY = intPreferencesKey("cycle_start_day")
        val WORKBOOK_TARGET_WEEK = stringPreferencesKey("workbook_target_week")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        UserPrefs(
            wtLocale = prefs[Keys.WT_LOCALE] ?: "TPO",
            themeMode = ThemeMode.fromString(prefs[Keys.THEME_MODE]),
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 8,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            autoRecalculate = prefs[Keys.AUTO_RECALCULATE] ?: false,
            activePlanId = prefs[Keys.ACTIVE_PLAN_ID] ?: -1L,
            cycleStartDayOfWeek = (prefs[Keys.CYCLE_START_DAY] ?: DayOfWeek.WEDNESDAY.value).coerceIn(1, 7),
            workbookTargetWeek = WorkbookTargetWeek.fromString(prefs[Keys.WORKBOOK_TARGET_WEEK])
        )
    }

    suspend fun setWtLocale(locale: String) {
        val clean = locale.trim().uppercase().ifEmpty { "TPO" }
        context.dataStore.edit { it[Keys.WT_LOCALE] = clean }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDER_ENABLED] = enabled }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setAutoRecalculate(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RECALCULATE] = enabled }
    }

    suspend fun setActivePlanId(planId: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_PLAN_ID] = planId }
    }

    suspend fun setCycleStartDay(dayOfWeek: Int) {
        context.dataStore.edit { it[Keys.CYCLE_START_DAY] = dayOfWeek.coerceIn(1, 7) }
    }

    suspend fun setWorkbookTargetWeek(target: WorkbookTargetWeek) {
        context.dataStore.edit { it[Keys.WORKBOOK_TARGET_WEEK] = target.name }
    }
}
