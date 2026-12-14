package com.example.domain.model

import kotlin.math.abs
import kotlin.math.roundToInt

enum class ProactiveInsightKind {
    LOW_CALORIES_REMAINING,
    END_OF_DAY_SUMMARY,
    AFTER_MEAL_CHECKIN,
    MULTI_DAY_TREND
}

data class ProactiveInsight(
    val dismissKey: String,
    val kind: ProactiveInsightKind,
    val title: String,
    val message: String,
    val suggestedPrompt: String,
    val suggestedDishId: String? = null
)

object ProactiveInsightEngine {

    fun evaluate(
        snapshot: KaloAiUserSnapshot,
        dismissedKeys: Set<String> = emptySet()
    ): ProactiveInsight? {
        if (!snapshot.preferences.proactiveInsightsEnabled) return null

        val today = snapshot.todayEpochDay
        val target = snapshot.dailyCalorieTarget
        val todayMeals = snapshot.todayMeals
        val consumedToday = todayMeals.sumOf { it.totalCalories }
        val remainingToday = (target - consumedToday).coerceAtLeast(0)
        val proteinToday = todayMeals.sumOf { it.totalProtein }
        val proteinGoal = snapshot.preferences.proteinGoalGrams

        // 1. Low calories remaining after logging meals today (1..380 kcal left)
        if (todayMeals.isNotEmpty() && remainingToday in 1..380) {
            val key = "${today}_${ProactiveInsightKind.LOW_CALORIES_REMAINING.name}"
            if (key !in dismissedKeys) {
                val lightPick = FilipinoFoodRecommendationEngine.rankRecommendations(
                    dishes = FilipinoFoodCatalog.allDishes,
                    profile = snapshot.onboardingProfile,
                    dailyCalorieTarget = target,
                    consumedCaloriesToday = consumedToday,
                    favoriteIds = snapshot.favoriteFoodIds
                ).firstOrNull { it.adjustedCalories <= remainingToday + 30 }

                val dishTip = if (lightPick != null) {
                    " Try ${lightPick.dish.name} (${lightPick.adjustedCalories} kcal) to stay on target."
                } else {
                    " Stick to broth-based ulam or light veggies."
                }
                return ProactiveInsight(
                    dismissKey = key,
                    kind = ProactiveInsightKind.LOW_CALORIES_REMAINING,
                    title = "Only %,d kcal left today".format(remainingToday),
                    message = "You've logged %,d of %,d kcal so far.%s".format(consumedToday, target, dishTip),
                    suggestedPrompt = "Recommend a Filipino meal within my remaining calories.",
                    suggestedDishId = lightPick?.dish?.id
                )
            }
        }

        // 2. End-of-day nutrition summary (evening >= 19:00 with at least 1 logged meal)
        if (snapshot.currentHourOfDay >= 19 && todayMeals.isNotEmpty()) {
            val key = "${today}_${ProactiveInsightKind.END_OF_DAY_SUMMARY.name}"
            if (key !in dismissedKeys) {
                val proteinPct = ((proteinToday / proteinGoal.coerceAtLeast(1)) * 100.0).roundToInt()
                val summaryMsg = if (consumedToday > target + 120) {
                    "Today's intake is %,d kcal (+%d over goal) with %.0fg protein (%d%% of goal). Ask Kalo AI for a gentle tomorrow reset."
                        .format(consumedToday, consumedToday - target, proteinToday, proteinPct)
                } else {
                    "Today's check-in: %,d / %,d kcal logged and %.0fg / %dg protein (%d%%). Ask Kalo AI to review your day."
                        .format(consumedToday, target, proteinToday, proteinGoal, proteinPct)
                }
                return ProactiveInsight(
                    dismissKey = key,
                    kind = ProactiveInsightKind.END_OF_DAY_SUMMARY,
                    title = "Evening Nutrition Summary",
                    message = summaryMsg,
                    suggestedPrompt = "Analyze my eating habits today."
                )
            }
        }

        // 3. Multi-day trend insight (3+ logged days in past 7 days showing consistent protein gap or goal drift)
        val pastMeals = snapshot.allMeals.filter { it.dateEpochDay in (today - 6L)..today }
        val dailyTotals = pastMeals.groupBy { it.dateEpochDay }
        if (dailyTotals.size >= 3) {
            val key = "${today}_${ProactiveInsightKind.MULTI_DAY_TREND.name}"
            if (key !in dismissedKeys) {
                val lowProteinDays = dailyTotals.count { (_, list) ->
                    list.sumOf { it.totalProtein } < proteinGoal * 0.75
                }
                val overCalorieDays = dailyTotals.count { (_, list) ->
                    list.sumOf { it.totalCalories } > target + 250
                }
                if (lowProteinDays >= 3) {
                    return ProactiveInsight(
                        dismissKey = key,
                        kind = ProactiveInsightKind.MULTI_DAY_TREND,
                        title = "Protein Trend Insight",
                        message = "You fell short of your %dg protein target on %d recent days. Ask Kalo AI for high-protein Filipino ulam swaps."
                            .format(proteinGoal, lowProteinDays),
                        suggestedPrompt = "Am I reaching my daily protein goal?"
                    )
                }
                if (overCalorieDays >= 3) {
                    val avgCal = dailyTotals.values.map { list -> list.sumOf { it.totalCalories } }.average().roundToInt()
                    return ProactiveInsight(
                        dismissKey = key,
                        kind = ProactiveInsightKind.MULTI_DAY_TREND,
                        title = "Weekly Calorie Pace",
                        message = "Your recent average is %,d kcal/day vs %,d kcal target (+%d kcal). Ask Kalo AI for sustainable adjustments."
                            .format(avgCal, target, abs(avgCal - target)),
                        suggestedPrompt = "How can I achieve my target weight?"
                    )
                }
            }
        }

        // 4. Contextual check-in right after logging at least one meal today
        if (todayMeals.isNotEmpty()) {
            val key = "${today}_${ProactiveInsightKind.AFTER_MEAL_CHECKIN.name}_${todayMeals.size}"
            if (key !in dismissedKeys) {
                val latestMeal = todayMeals.maxByOrNull { it.timestamp }
                val latestName = latestMeal?.items?.firstOrNull()?.name ?: latestMeal?.mealType?.label ?: "your meal"
                return ProactiveInsight(
                    dismissKey = key,
                    kind = ProactiveInsightKind.AFTER_MEAL_CHECKIN,
                    title = "Kalo AI Meal Check-In",
                    message = "Nice job logging $latestName! You have %,d kcal and %.0fg protein left to hit today's target."
                        .format(remainingToday, (proteinGoal - proteinToday).coerceAtLeast(0.0)),
                    suggestedPrompt = if (snapshot.currentHourOfDay >= 15) {
                        "What should I eat for dinner?"
                    } else {
                        "Analyze my eating habits today."
                    }
                )
            }
        }

        return null
    }
}
