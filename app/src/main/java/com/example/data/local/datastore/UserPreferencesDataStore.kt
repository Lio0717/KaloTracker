package com.example.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.EnergyUnit
import com.example.domain.model.ReminderSchedule
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPreferences
import com.example.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kalotracker_prefs")

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val HAS_SEEN_WELCOME = booleanPreferencesKey("has_seen_welcome")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val USER_NAME = stringPreferencesKey("user_name")
        val DAILY_CALORIE_GOAL = intPreferencesKey("daily_calorie_goal")
        val PROTEIN_RATIO = intPreferencesKey("protein_ratio_percent")
        val CARBS_RATIO = intPreferencesKey("carbs_ratio_percent")
        val FAT_RATIO = intPreferencesKey("fat_ratio_percent")
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val ENERGY_UNIT = stringPreferencesKey("energy_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_SCHEDULE = stringPreferencesKey("reminder_schedule")
        val PROACTIVE_INSIGHTS_ENABLED = booleanPreferencesKey("proactive_insights_enabled")
        fun activeChatSessionKey(uid: String) = longPreferencesKey("active_chat_session_$uid")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val weightUnitName = prefs[Keys.WEIGHT_UNIT] ?: WeightUnit.GRAMS.name
        val energyUnitName = prefs[Keys.ENERGY_UNIT] ?: EnergyUnit.KCAL.name
        UserPreferences(
            hasSeenWelcome = prefs[Keys.HAS_SEEN_WELCOME] ?: false,
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            userName = prefs[Keys.USER_NAME] ?: "Alex",
            dailyCalorieGoal = prefs[Keys.DAILY_CALORIE_GOAL] ?: 2000,
            proteinRatioPercent = prefs[Keys.PROTEIN_RATIO] ?: 25,
            carbsRatioPercent = prefs[Keys.CARBS_RATIO] ?: 45,
            fatRatioPercent = prefs[Keys.FAT_RATIO] ?: 30,
            weightUnit = runCatching { WeightUnit.valueOf(weightUnitName) }.getOrDefault(WeightUnit.GRAMS),
            energyUnit = runCatching { EnergyUnit.valueOf(energyUnitName) }.getOrDefault(EnergyUnit.KCAL),
            themeMode = ThemeMode.fromStoredName(prefs[Keys.THEME_MODE]),
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: false,
            reminderSchedule = ReminderSchedule.fromStoredName(prefs[Keys.REMINDER_SCHEDULE]),
            proactiveInsightsEnabled = prefs[Keys.PROACTIVE_INSIGHTS_ENABLED] ?: true
        )
    }

    suspend fun getActiveChatSessionId(uid: String): Long? {
        if (uid.isBlank()) return null
        return context.dataStore.data.first()[Keys.activeChatSessionKey(uid)]
    }

    suspend fun setActiveChatSessionId(uid: String, sessionId: Long?) {
        if (uid.isBlank()) return
        context.dataStore.edit { prefs ->
            val key = Keys.activeChatSessionKey(uid)
            if (sessionId == null) {
                prefs.remove(key)
            } else {
                prefs[key] = sessionId
            }
        }
    }

    suspend fun markWelcomeSeen() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAS_SEEN_WELCOME] = true
        }
    }

    suspend fun completeOnboarding(userName: String, dailyCalorieGoal: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAS_SEEN_WELCOME] = true
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = true
            prefs[Keys.USER_NAME] = userName.trim().ifBlank { "Alex" }
            prefs[Keys.DAILY_CALORIE_GOAL] = dailyCalorieGoal.coerceIn(800, 10000)
        }
    }

    suspend fun updateUserName(userName: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = userName.trim().ifBlank { "Alex" }
        }
    }

    suspend fun updateCalorieGoal(goal: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DAILY_CALORIE_GOAL] = goal.coerceIn(800, 10000)
        }
    }

    suspend fun updateMacroRatios(protein: Int, carbs: Int, fat: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PROTEIN_RATIO] = protein
            prefs[Keys.CARBS_RATIO] = carbs
            prefs[Keys.FAT_RATIO] = fat
        }
    }

    suspend fun updateWeightUnit(unit: WeightUnit) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEIGHT_UNIT] = unit.name
        }
    }

    suspend fun updateEnergyUnit(unit: EnergyUnit) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ENERGY_UNIT] = unit.name
        }
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun updateRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REMINDERS_ENABLED] = enabled
        }
    }

    suspend fun updateReminderSchedule(schedule: ReminderSchedule) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REMINDER_SCHEDULE] = schedule.name
        }
    }

    suspend fun updateProactiveInsightsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PROACTIVE_INSIGHTS_ENABLED] = enabled
        }
    }
}
