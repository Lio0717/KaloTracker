package com.example.domain.model

import kotlin.math.roundToInt

enum class MealType(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACKS("Snacks");

    companion object {
        fun fromLabel(label: String): MealType =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: SNACKS

        fun defaultForCurrentTime(): MealType {
            val hour = KaloDate.currentHourOfDay()
            return when (hour) {
                in 5..10 -> BREAKFAST
                in 11..15 -> LUNCH
                in 17..21 -> DINNER
                else -> SNACKS
            }
        }
    }
}

enum class WeightUnit(val label: String, val symbol: String) {
    GRAMS("Grams", "g"),
    OUNCES("Ounces", "oz")
}

enum class EnergyUnit(val label: String, val symbol: String) {
    KCAL("Calories (kcal)", "kcal"),
    KJ("Kilojoules (kJ)", "kJ")
}

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System Default");

    companion object {
        fun fromStoredName(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

enum class ReminderSchedule(val label: String, val detail: String, val hours: List<Int>) {
    THREE_MEALS("3 Meals Daily", "8:00 AM · 12:30 PM · 6:30 PM", listOf(8, 12, 18)),
    MORNING_EVENING("Morning & Evening", "9:00 AM · 7:00 PM", listOf(9, 19)),
    EVENING_CHECKIN("Evening Check-In", "8:00 PM daily summary", listOf(20));

    companion object {
        fun fromStoredName(raw: String?): ReminderSchedule =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: THREE_MEALS
    }
}

data class UserPreferences(
    val hasSeenWelcome: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val userName: String = "Alex",
    val dailyCalorieGoal: Int = 2000,
    val proteinRatioPercent: Int = 25,
    val carbsRatioPercent: Int = 45,
    val fatRatioPercent: Int = 30,
    val weightUnit: WeightUnit = WeightUnit.GRAMS,
    val energyUnit: EnergyUnit = EnergyUnit.KCAL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val remindersEnabled: Boolean = false,
    val reminderSchedule: ReminderSchedule = ReminderSchedule.THREE_MEALS,
    val proactiveInsightsEnabled: Boolean = true
) {
    val proteinGoalGrams: Int
        get() = ((dailyCalorieGoal * (proteinRatioPercent / 100.0)) / 4.0).roundToInt().coerceAtLeast(1)

    val carbsGoalGrams: Int
        get() = ((dailyCalorieGoal * (carbsRatioPercent / 100.0)) / 4.0).roundToInt().coerceAtLeast(1)

    val fatGoalGrams: Int
        get() = ((dailyCalorieGoal * (fatRatioPercent / 100.0)) / 9.0).roundToInt().coerceAtLeast(1)
}

data class FoodItemDraft(
    val localId: Long = System.nanoTime(),
    val scaleRevision: Int = 0,
    val name: String = "",
    val servingGrams: Double = 100.0,
    val calories: Int = 0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0
)

data class MealRecord(
    val id: Long = 0L,
    val mealType: MealType,
    val dateEpochDay: Long,
    val timestamp: Long,
    val totalCalories: Int,
    val totalProtein: Double,
    val totalCarbs: Double,
    val totalFat: Double,
    val imageUri: String?,
    val confidenceNote: String,
    val assumptions: List<String>,
    val items: List<FoodItemDraft>
)

data class NutritionTotals(
    val calories: Int = 0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0
)

data class GeminiAnalysisResult(
    val success: Boolean,
    val errorMessage: String? = null,
    val foodItems: List<FoodItemDraft> = emptyList(),
    val total: NutritionTotals = NutritionTotals(),
    val assumptions: List<String> = emptyList(),
    val confidenceNote: String = ""
)

object NutritionFormatter {
    private const val KCAL_TO_KJ = 4.184
    private const val GRAMS_TO_OZ = 0.03527396

    fun displayEnergyValue(kcal: Int, unit: EnergyUnit): Int {
        return when (unit) {
            EnergyUnit.KCAL -> kcal
            EnergyUnit.KJ -> (kcal * KCAL_TO_KJ).roundToInt()
        }
    }

    fun formatEnergy(kcal: Int, unit: EnergyUnit, includeUnit: Boolean = true): String {
        val value = displayEnergyValue(kcal, unit)
        return if (includeUnit) "%,d %s".format(value, unit.symbol) else "%,d".format(value)
    }

    fun formatMacroGrams(grams: Double, unit: WeightUnit): String {
        return when (unit) {
            WeightUnit.GRAMS -> {
                if (grams >= 100.0) "${grams.roundToInt()} g"
                else "%.1f g".format(grams).replace(".0 g", " g")
            }
            WeightUnit.OUNCES -> {
                val oz = grams * GRAMS_TO_OZ
                "%.1f oz".format(oz)
            }
        }
    }

    fun formatServingWeight(grams: Double, unit: WeightUnit): String {
        return when (unit) {
            WeightUnit.GRAMS -> "${grams.roundToInt()} g"
            WeightUnit.OUNCES -> "%.1f oz".format(grams * GRAMS_TO_OZ)
        }
    }
}
