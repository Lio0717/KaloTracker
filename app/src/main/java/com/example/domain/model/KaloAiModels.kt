package com.example.domain.model

import kotlin.math.abs
import kotlin.math.roundToInt

val KALO_AI_SUGGESTED_QUESTIONS: List<String> = listOf(
    "How many calories should I eat today?",
    "What should I eat for dinner?",
    "Am I reaching my daily protein goal?",
    "Recommend a Filipino meal within my remaining calories.",
    "Analyze my eating habits today.",
    "How can I achieve my target weight?"
)

enum class ChatRole {
    USER,
    ASSISTANT;

    companion object {
        fun fromStored(raw: String?): ChatRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ASSISTANT
    }
}

data class PendingMealLogAction(
    val dishId: String,
    val dishName: String,
    val mealType: MealType,
    val servingsMultiplier: Double,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val servingLabel: String,
    val isCompleted: Boolean = false
) {
    fun serialize(): String {
        return listOf(
            dishId,
            dishName.replace("|", " "),
            mealType.name,
            servingsMultiplier.toString(),
            calories.toString(),
            proteinGrams.toString(),
            carbsGrams.toString(),
            fatGrams.toString(),
            servingLabel.replace("|", " "),
            isCompleted.toString()
        ).joinToString("|")
    }

    companion object {
        fun deserialize(raw: String?): PendingMealLogAction? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split("|")
            if (parts.size < 10) return null
            return runCatching {
                PendingMealLogAction(
                    dishId = parts[0],
                    dishName = parts[1],
                    mealType = MealType.valueOf(parts[2]),
                    servingsMultiplier = parts[3].toDouble().coerceIn(0.5, 3.0),
                    calories = parts[4].toInt().coerceAtLeast(0),
                    proteinGrams = parts[5].toDouble().coerceAtLeast(0.0),
                    carbsGrams = parts[6].toDouble().coerceAtLeast(0.0),
                    fatGrams = parts[7].toDouble().coerceAtLeast(0.0),
                    servingLabel = parts[8],
                    isCompleted = parts[9].toBoolean()
                )
            }.getOrNull()
        }
    }
}

data class ChatMessage(
    val id: Long = 0L,
    val sessionId: Long,
    val role: ChatRole,
    val content: String,
    val recommendedDishIds: List<String> = emptyList(),
    val pendingAction: PendingMealLogAction? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isError: Boolean = false
)

data class ChatSessionSummary(
    val id: Long,
    val uid: String,
    val title: String,
    val lastMessagePreview: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class KaloAiUserSnapshot(
    val preferences: UserPreferences,
    val onboardingProfile: OnboardingProfile?,
    val allMeals: List<MealRecord>,
    val favoriteFoodIds: Set<String>,
    val todayEpochDay: Long = KaloDate.today().toEpochDay(),
    val currentHourOfDay: Int = KaloDate.currentHourOfDay()
) {
    val dailyCalorieTarget: Int
        get() = (preferences.dailyCalorieGoal.takeIf { it > 0 }
            ?: onboardingProfile?.dailyCalorieTarget
            ?: 2000).coerceIn(800, 10000)

    val todayMeals: List<MealRecord>
        get() = allMeals.filter { it.dateEpochDay == todayEpochDay }
}

data class ToolExecutionOutcome(
    val payload: Map<String, Any?>,
    val recommendedDishIds: List<String> = emptyList(),
    val pendingAction: PendingMealLogAction? = null
)

object KaloAiToolExecutor {

    private val budgetFriendlyDishIds: Set<String> = setOf(
        "ginisang_monggo",
        "tortang_talong",
        "ginisang_sayote",
        "ginisang_sardinas",
        "boiled_eggs_rice",
        "paksiw_isda",
        "inihaw_tilapia",
        "chicken_tinola",
        "chicken_giniling",
        "pinakbet",
        "adobong_kangkong",
        "chopsuey",
        "ensaladang_talong",
        "tuyo_rice",
        "arroz_caldo",
        "chicken_sopas",
        "tinolang_isda"
    )

    fun isBudgetFriendlyDish(dishId: String): Boolean = dishId in budgetFriendlyDishIds

    fun estimatedCostTier(dishId: String): String =
        if (isBudgetFriendlyDish(dishId)) "Budget-Friendly (everyday home staples)" else "Moderate"

    fun executeTool(
        name: String,
        args: Map<String, String?>,
        snapshot: KaloAiUserSnapshot
    ): ToolExecutionOutcome {
        return when (name) {
            "GetDailyNutritionSummary" -> {
                val offset = args["dayOffset"]?.toIntOrNull()?.coerceIn(-14, 0) ?: 0
                getDailyNutritionSummary(snapshot, offset)
            }
            "GetUserNutritionProfile" -> getUserNutritionProfile(snapshot)
            "GetLoggedMeals" -> {
                val daysBack = args["daysBack"]?.toIntOrNull()?.coerceIn(1, 14) ?: 1
                getLoggedMeals(snapshot, daysBack)
            }
            "GetRemainingCalories" -> getRemainingCalories(snapshot)
            "GetFoodRecommendations" -> getFoodRecommendations(
                snapshot = snapshot,
                mealSlotRaw = args["mealSlot"],
                budgetStyle = args["budgetStyle"],
                maxCalories = args["maxCalories"]?.toIntOrNull(),
                categoryRaw = args["category"],
                query = args["query"]
            )
            "CalculateNutritionProgress" -> calculateNutritionProgress(
                snapshot = snapshot,
                lookbackDays = args["lookbackDays"]?.toIntOrNull()?.coerceIn(3, 30) ?: 7
            )
            "PrepareMealLogConfirmation" -> prepareMealLogConfirmation(
                snapshot = snapshot,
                dishId = args["dishId"].orEmpty(),
                mealSlotRaw = args["mealSlot"],
                servingsMultiplier = args["servingsMultiplier"]?.toDoubleOrNull() ?: 1.0
            )
            else -> ToolExecutionOutcome(
                payload = mapOf(
                    "error" to "Unknown tool: $name",
                    "supportedTools" to listOf(
                        "GetDailyNutritionSummary",
                        "GetUserNutritionProfile",
                        "GetLoggedMeals",
                        "GetRemainingCalories",
                        "GetFoodRecommendations",
                        "CalculateNutritionProgress",
                        "PrepareMealLogConfirmation"
                    )
                )
            )
        }
    }

    fun getDailyNutritionSummary(
        snapshot: KaloAiUserSnapshot,
        dayOffset: Int = 0
    ): ToolExecutionOutcome {
        val targetEpoch = snapshot.todayEpochDay + dayOffset.toLong()
        val mealsForDay = snapshot.allMeals.filter { it.dateEpochDay == targetEpoch }
        val caloriesConsumed = mealsForDay.sumOf { it.totalCalories }
        val proteinConsumed = round1(mealsForDay.sumOf { it.totalProtein })
        val carbsConsumed = round1(mealsForDay.sumOf { it.totalCarbs })
        val fatConsumed = round1(mealsForDay.sumOf { it.totalFat })

        val targetCalories = snapshot.dailyCalorieTarget
        val remainingCalories = targetCalories - caloriesConsumed
        val proteinGoal = snapshot.preferences.proteinGoalGrams
        val carbsGoal = snapshot.preferences.carbsGoalGrams
        val fatGoal = snapshot.preferences.fatGoalGrams
        val calorieProgressPct = ((caloriesConsumed.toDouble() / targetCalories.coerceAtLeast(1)) * 100.0).roundToInt()

        return ToolExecutionOutcome(
            payload = linkedMapOf(
                "dateLabel" to KaloDate.fromEpochDay(targetEpoch).format("EEE, MMM d"),
                "isToday" to (dayOffset == 0),
                "loggedMealCount" to mealsForDay.size,
                "dailyCalorieTargetKcal" to targetCalories,
                "caloriesConsumedKcal" to caloriesConsumed,
                "remainingCaloriesKcal" to remainingCalories.coerceAtLeast(0),
                "overGoalByKcal" to if (remainingCalories < 0) abs(remainingCalories) else 0,
                "calorieGoalProgressPercent" to calorieProgressPct,
                "protein" to linkedMapOf(
                    "consumedGrams" to proteinConsumed,
                    "goalGrams" to proteinGoal,
                    "remainingGrams" to round1((proteinGoal - proteinConsumed).coerceAtLeast(0.0)),
                    "progressPercent" to ((proteinConsumed / proteinGoal.coerceAtLeast(1)) * 100.0).roundToInt()
                ),
                "carbs" to linkedMapOf(
                    "consumedGrams" to carbsConsumed,
                    "goalGrams" to carbsGoal,
                    "remainingGrams" to round1((carbsGoal - carbsConsumed).coerceAtLeast(0.0)),
                    "progressPercent" to ((carbsConsumed / carbsGoal.coerceAtLeast(1)) * 100.0).roundToInt()
                ),
                "fat" to linkedMapOf(
                    "consumedGrams" to fatConsumed,
                    "goalGrams" to fatGoal,
                    "remainingGrams" to round1((fatGoal - fatConsumed).coerceAtLeast(0.0)),
                    "progressPercent" to ((fatConsumed / fatGoal.coerceAtLeast(1)) * 100.0).roundToInt()
                ),
                "mealTypesLogged" to mealsForDay.map { it.mealType.label }.distinct()
            )
        )
    }

    fun getUserNutritionProfile(snapshot: KaloAiUserSnapshot): ToolExecutionOutcome {
        val prefs = snapshot.preferences
        val onboarding = snapshot.onboardingProfile
        val hasCompletedOnboarding = onboarding != null && onboarding.onboardingCompleted

        if (!hasCompletedOnboarding || onboarding == null) {
            return ToolExecutionOutcome(
                payload = linkedMapOf(
                    "profileComplete" to false,
                    "displayName" to prefs.userName,
                    "activeDailyCalorieGoalKcal" to snapshot.dailyCalorieTarget,
                    "macroRatioPercent" to linkedMapOf(
                        "protein" to prefs.proteinRatioPercent,
                        "carbs" to prefs.carbsRatioPercent,
                        "fat" to prefs.fatRatioPercent
                    ),
                    "macroGramGoals" to linkedMapOf(
                        "proteinGrams" to prefs.proteinGoalGrams,
                        "carbsGrams" to prefs.carbsGoalGrams,
                        "fatGrams" to prefs.fatGoalGrams
                    ),
                    "missingProfileFields" to listOf(
                        "biologicalSex",
                        "age",
                        "height",
                        "currentWeight",
                        "targetWeight",
                        "fitnessGoal",
                        "activityLevel",
                        "eatingPreference"
                    ),
                    "note" to "Personalized onboarding body stats are not yet completed. Do not invent weight, height, age, or BMR/TDEE; ask the user if those details are needed."
                )
            )
        }

        val targetWeightFormatted = onboarding.targetWeightKg?.let {
            CalorieGoalCalculator.formatWeight(it, onboarding.weightInputUnit)
        }
        val weightDiffKg = onboarding.targetWeightKg?.let { round1(it - onboarding.currentWeightKg) }

        return ToolExecutionOutcome(
            payload = linkedMapOf(
                "profileComplete" to true,
                "displayName" to onboarding.displayName.ifBlank { prefs.userName },
                "biologicalSex" to onboarding.biologicalSex.label,
                "age" to onboarding.age,
                "isUnder18Safeguard" to (onboarding.age < 18),
                "height" to CalorieGoalCalculator.formatHeight(onboarding.heightCm, onboarding.heightInputUnit),
                "currentWeight" to CalorieGoalCalculator.formatWeight(onboarding.currentWeightKg, onboarding.weightInputUnit),
                "currentWeightKg" to round1(onboarding.currentWeightKg),
                "targetWeight" to (targetWeightFormatted ?: "Not set"),
                "targetWeightKg" to onboarding.targetWeightKg?.let { round1(it) },
                "weightDeltaKg" to weightDiffKg,
                "fitnessGoal" to onboarding.fitnessGoal.label,
                "activityLevel" to onboarding.activityLevel.label,
                "workoutFrequency" to onboarding.workoutFrequency.label,
                "eatingPreference" to onboarding.eatingPreference.label,
                "dailyLifestyle" to onboarding.dailyLifestyle.label,
                "calculatedBmrKcal" to onboarding.calculatedBmr,
                "calculatedTdeeKcal" to onboarding.calculatedTdee,
                "activeDailyCalorieGoalKcal" to snapshot.dailyCalorieTarget,
                "macroRatioPercent" to linkedMapOf(
                    "protein" to prefs.proteinRatioPercent,
                    "carbs" to prefs.carbsRatioPercent,
                    "fat" to prefs.fatRatioPercent
                ),
                "macroGramGoals" to linkedMapOf(
                    "proteinGrams" to prefs.proteinGoalGrams,
                    "carbsGrams" to prefs.carbsGoalGrams,
                    "fatGrams" to prefs.fatGoalGrams
                ),
                "preferredEnergyUnit" to prefs.energyUnit.symbol,
                "preferredWeightUnit" to prefs.weightUnit.symbol
            )
        )
    }

    fun getLoggedMeals(
        snapshot: KaloAiUserSnapshot,
        daysBack: Int = 1
    ): ToolExecutionOutcome {
        val safeDays = daysBack.coerceIn(1, 14)
        val minEpoch = snapshot.todayEpochDay - (safeDays - 1).toLong()
        val matchingMeals = snapshot.allMeals
            .filter { it.dateEpochDay in minEpoch..snapshot.todayEpochDay }
            .sortedWith(compareByDescending<MealRecord> { it.dateEpochDay }.thenByDescending { it.timestamp })
            .take(25)

        val serializedMeals = matchingMeals.map { meal ->
            linkedMapOf(
                "mealId" to meal.id,
                "dateLabel" to KaloDate.fromEpochDay(meal.dateEpochDay).format("EEE, MMM d"),
                "isToday" to (meal.dateEpochDay == snapshot.todayEpochDay),
                "timeLabel" to KaloDate.formatTime(meal.timestamp),
                "mealType" to meal.mealType.label,
                "totalCaloriesKcal" to meal.totalCalories,
                "proteinGrams" to round1(meal.totalProtein),
                "carbsGrams" to round1(meal.totalCarbs),
                "fatGrams" to round1(meal.totalFat),
                "items" to meal.items.map { item ->
                    linkedMapOf(
                        "name" to item.name,
                        "servingGrams" to item.servingGrams.roundToInt(),
                        "caloriesKcal" to item.calories,
                        "proteinGrams" to round1(item.protein)
                    )
                }
            )
        }

        return ToolExecutionOutcome(
            payload = linkedMapOf(
                "daysInspected" to safeDays,
                "totalMealsFound" to serializedMeals.size,
                "meals" to serializedMeals
            )
        )
    }

    fun getRemainingCalories(snapshot: KaloAiUserSnapshot): ToolExecutionOutcome {
        val targetCalories = snapshot.dailyCalorieTarget
        val consumedCalories = snapshot.todayMeals.sumOf { it.totalCalories }
        val rawRemaining = targetCalories - consumedCalories
        val remainingPositive = rawRemaining.coerceAtLeast(0)

        val consumedProtein = round1(snapshot.todayMeals.sumOf { it.totalProtein })
        val consumedCarbs = round1(snapshot.todayMeals.sumOf { it.totalCarbs })
        val consumedFat = round1(snapshot.todayMeals.sumOf { it.totalFat })

        val proteinRemaining = round1((snapshot.preferences.proteinGoalGrams - consumedProtein).coerceAtLeast(0.0))
        val carbsRemaining = round1((snapshot.preferences.carbsGoalGrams - consumedCarbs).coerceAtLeast(0.0))
        val fatRemaining = round1((snapshot.preferences.fatGoalGrams - consumedFat).coerceAtLeast(0.0))

        val status = when {
            snapshot.todayMeals.isEmpty() -> "No meals logged today yet."
            rawRemaining > 600 -> "Plenty of calorie room left today."
            rawRemaining in 150..600 -> "Moderate calorie budget remaining; aim for a lighter or lean-protein dish."
            rawRemaining in 1..149 -> "Very small calorie margin remaining; stick to light broth, greens, or water/tea."
            else -> "Daily calorie target exceeded by ${abs(rawRemaining)} kcal."
        }

        return ToolExecutionOutcome(
            payload = linkedMapOf(
                "dailyCalorieTargetKcal" to targetCalories,
                "caloriesConsumedTodayKcal" to consumedCalories,
                "remainingCaloriesKcal" to remainingPositive,
                "overGoalByKcal" to if (rawRemaining < 0) abs(rawRemaining) else 0,
                "remainingProteinGrams" to proteinRemaining,
                "remainingCarbsGrams" to carbsRemaining,
                "remainingFatGrams" to fatRemaining,
                "status" to status
            )
        )
    }

    fun getFoodRecommendations(
        snapshot: KaloAiUserSnapshot,
        mealSlotRaw: String? = null,
        budgetStyle: String? = null,
        maxCalories: Int? = null,
        categoryRaw: String? = null,
        query: String? = null
    ): ToolExecutionOutcome {
        val target = snapshot.dailyCalorieTarget
        val consumedToday = snapshot.todayMeals.sumOf { it.totalCalories }
        val remainingToday = (target - consumedToday).coerceAtLeast(0)
        val ranked = FilipinoFoodRecommendationEngine.rankRecommendations(
            dishes = FilipinoFoodCatalog.allDishes,
            profile = snapshot.onboardingProfile,
            dailyCalorieTarget = target,
            consumedCaloriesToday = consumedToday,
            favoriteIds = snapshot.favoriteFoodIds
        )

        val mealSlot = mealSlotRaw?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
            MealType.entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            }
        }
        val category = categoryRaw?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
            FilipinoFoodCategory.entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) ||
                    it.label.equals(raw, ignoreCase = true) ||
                    it.label.contains(raw, ignoreCase = true)
            }
        }
        val wantsBudgetFriendly = budgetStyle?.lowercase()?.let {
            it.contains("cheap") || it.contains("budget") || it.contains("afford") || it.contains("tipid") || it.contains("inexpensive")
        } ?: false
        val cleanQuery = query?.trim().orEmpty()

        val effectiveCalorieCap = when {
            maxCalories != null && maxCalories > 0 -> maxCalories
            consumedToday > 0 && remainingToday in 120..520 -> remainingToday + 40
            else -> null
        }

        val scoredCandidates = ranked
            .filter { item ->
                val slotMatches = mealSlot == null || mealSlot in item.dish.recommendedMeals
                val categoryMatches = category == null ||
                    category == FilipinoFoodCategory.ALL ||
                    (category == FilipinoFoodCategory.SOUPS && item.dish.isSoup) ||
                    item.dish.category == category
                val queryMatches = cleanQuery.isEmpty() ||
                    item.dish.name.contains(cleanQuery, ignoreCase = true) ||
                    item.dish.subtitle.contains(cleanQuery, ignoreCase = true) ||
                    item.dish.keyIngredients.any { it.contains(cleanQuery, ignoreCase = true) }
                val calorieMatches = effectiveCalorieCap == null || item.adjustedCalories <= effectiveCalorieCap
                val budgetMatches = !wantsBudgetFriendly || isBudgetFriendlyDish(item.dish.id)
                slotMatches && categoryMatches && queryMatches && calorieMatches && budgetMatches
            }
            .ifEmpty {
                // Relax calorie/slot filter gracefully while keeping dietary & budget constraints if strict match was empty
                ranked.filter { item ->
                    val budgetMatches = !wantsBudgetFriendly || isBudgetFriendlyDish(item.dish.id)
                    val categoryMatches = category == null ||
                        category == FilipinoFoodCategory.ALL ||
                        (category == FilipinoFoodCategory.SOUPS && item.dish.isSoup) ||
                        item.dish.category == category
                    budgetMatches && categoryMatches
                }.ifEmpty { ranked }
            }
            .sortedWith(
                compareByDescending<RecommendedDishItem> { item ->
                    var bonus = 0
                    if (wantsBudgetFriendly && isBudgetFriendlyDish(item.dish.id)) bonus += 35
                    if (effectiveCalorieCap != null && item.adjustedCalories <= effectiveCalorieCap) bonus += 25
                    if (mealSlot != null && mealSlot in item.dish.recommendedMeals) bonus += 20
                    item.matchScore + bonus
                }.thenBy { it.adjustedCalories }
            )
            .take(3)

        val dishIds = scoredCandidates.map { it.dish.id }
        val recommendationsPayload = scoredCandidates.map { item ->
            linkedMapOf(
                "dishId" to item.dish.id,
                "name" to item.dish.name,
                "category" to item.dish.category.label,
                "servingLabel" to item.dish.servingLabel,
                "suggestedServingsMultiplier" to item.suggestedServings,
                "caloriesKcal" to item.adjustedCalories,
                "proteinGrams" to item.adjustedProtein,
                "carbsGrams" to item.adjustedCarbs,
                "fatGrams" to item.adjustedFat,
                "fiberGrams" to round1(item.dish.fiberGrams * item.suggestedServings),
                "fitBadge" to item.fitBadge,
                "budgetTier" to estimatedCostTier(item.dish.id),
                "fitsRemainingCalories" to item.fitsRemainingCalories,
                "pairingTip" to item.dish.pairingTip,
                "whyRecommended" to item.goalReason
            )
        }

        return ToolExecutionOutcome(
            payload = linkedMapOf(
                "remainingCaloriesTodayKcal" to remainingToday,
                "budgetFilterApplied" to wantsBudgetFriendly,
                "calorieCapAppliedKcal" to effectiveCalorieCap,
                "mealSlot" to (mealSlot?.label ?: "Any"),
                "recommendations" to recommendationsPayload
            ),
            recommendedDishIds = dishIds
        )
    }

    fun calculateNutritionProgress(
        snapshot: KaloAiUserSnapshot,
        lookbackDays: Int = 7
    ): ToolExecutionOutcome {
        val safeLookback = lookbackDays.coerceIn(3, 30)
        val today = snapshot.todayEpochDay
        val targetCalories = snapshot.dailyCalorieTarget
        val proteinGoal = snapshot.preferences.proteinGoalGrams

        val mealsLastWindow = snapshot.allMeals.filter {
            it.dateEpochDay in (today - (safeLookback - 1).toLong())..today
        }
        val dailyGrouped = mealsLastWindow.groupBy { it.dateEpochDay }
        val loggedDaysCount = dailyGrouped.size

        val avgDailyCalories = if (loggedDaysCount > 0) {
            dailyGrouped.values.map { day -> day.sumOf { it.totalCalories } }.average().roundToInt()
        } else 0

        val avgDailyProtein = if (loggedDaysCount > 0) {
            round1(dailyGrouped.values.map { day -> day.sumOf { it.totalProtein } }.average())
        } else 0.0

        val daysWithinTarget = dailyGrouped.count { (_, dayMeals) ->
            val cal = dayMeals.sumOf { it.totalCalories }
            cal in (targetCalories - 300).coerceAtLeast(800)..(targetCalories + 200)
        }
        val daysOverTarget = dailyGrouped.count { (_, dayMeals) ->
            dayMeals.sumOf { it.totalCalories } > targetCalories + 200
        }
        val daysUnderProtein = dailyGrouped.count { (_, dayMeals) ->
            dayMeals.sumOf { it.totalProtein } < proteinGoal * 0.8
        }

        // Streak
        val allLoggedDays = snapshot.allMeals.map { it.dateEpochDay }.toSet()
        var streak = 0
        var cursor = if (today in allLoggedDays) today else today - 1L
        while (cursor in allLoggedDays) {
            streak++
            cursor -= 1L
        }

        val profile = snapshot.onboardingProfile
        val weightProgressNote = if (profile != null && profile.onboardingCompleted && profile.targetWeightKg != null) {
            val deltaKg = profile.targetWeightKg - profile.currentWeightKg
            val unit = profile.weightInputUnit
            when {
                abs(deltaKg) < 0.3 -> "Current weight matches target weight (${CalorieGoalCalculator.formatWeight(profile.targetWeightKg, unit)})."
                deltaKg < 0 -> "${CalorieGoalCalculator.formatWeight(abs(deltaKg), unit)} to lose toward ${CalorieGoalCalculator.formatWeight(profile.targetWeightKg, unit)} goal."
                else -> "${CalorieGoalCalculator.formatWeight(abs(deltaKg), unit)} to gain toward ${CalorieGoalCalculator.formatWeight(profile.targetWeightKg, unit)} goal."
            }
        } else {
            "Target weight not configured yet."
        }

        return ToolExecutionOutcome(
            payload = linkedMapOf(
                "lookbackDays" to safeLookback,
                "sevenDayLoggedDays" to loggedDaysCount,
                "currentStreakDays" to streak,
                "sevenDayAverageCaloriesKcal" to avgDailyCalories,
                "dailyCalorieTargetKcal" to targetCalories,
                "sevenDayAverageProteinGrams" to avgDailyProtein,
                "dailyProteinGoalGrams" to proteinGoal,
                "daysWithinTargetWindow" to daysWithinTarget,
                "daysOverTarget" to daysOverTarget,
                "daysLowProtein" to daysUnderProtein,
                "weightGoalSummary" to weightProgressNote
            )
        )
    }

    fun prepareMealLogConfirmation(
        snapshot: KaloAiUserSnapshot,
        dishId: String,
        mealSlotRaw: String?,
        servingsMultiplier: Double
    ): ToolExecutionOutcome {
        val dish = FilipinoFoodCatalog.findById(dishId.trim())
            ?: FilipinoFoodCatalog.allDishes.firstOrNull {
                it.name.contains(dishId.trim(), ignoreCase = true)
            }

        if (dish == null) {
            return ToolExecutionOutcome(
                payload = mapOf(
                    "staged" to false,
                    "error" to "Dish '$dishId' was not found in the KaloTracker catalog. Call GetFoodRecommendations first to obtain a valid dishId."
                )
            )
        }

        val safeMult = servingsMultiplier.coerceIn(0.5, 3.0)
        val scaled = dish.scaledNutrition(safeMult)
        val mealType = mealSlotRaw?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
            MealType.entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            }
        } ?: MealType.defaultForCurrentTime()

        val action = PendingMealLogAction(
            dishId = dish.id,
            dishName = dish.name,
            mealType = mealType,
            servingsMultiplier = safeMult,
            calories = scaled.calories,
            proteinGrams = scaled.proteinGrams,
            carbsGrams = scaled.carbsGrams,
            fatGrams = scaled.fatGrams,
            servingLabel = dish.servingLabel,
            isCompleted = false
        )

        return ToolExecutionOutcome(
            payload = linkedMapOf(
                "staged" to true,
                "requiresUserConfirmation" to true,
                "dishId" to dish.id,
                "dishName" to dish.name,
                "mealType" to mealType.label,
                "caloriesKcal" to scaled.calories,
                "proteinGrams" to scaled.proteinGrams,
                "message" to "A confirmation card for logging ${dish.name} (${scaled.calories} kcal) as ${mealType.label} is now shown to the user. Remind the user to tap Confirm & Log."
            ),
            recommendedDishIds = listOf(dish.id),
            pendingAction = action
        )
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
