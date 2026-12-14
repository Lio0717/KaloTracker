package com.example.domain.model

import androidx.annotation.DrawableRes
import kotlin.math.abs
import kotlin.math.roundToInt

enum class FilipinoFoodCategory(val label: String) {
    ALL("All Foods"),
    CHICKEN("Chicken"),
    SEAFOOD("Seafood"),
    VEGETABLES("Vegetables"),
    PORK_BEEF("Pork & Beef"),
    BREAKFAST("Breakfast"),
    SOUPS("Soups")
}

enum class DietarySuitability {
    OMNIVORE,
    PESCATARIAN,
    VEGETARIAN,
    VEGAN
}

data class FilipinoDish(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: FilipinoFoodCategory,
    val isSoup: Boolean,
    @DrawableRes val imageResId: Int,
    val servingLabel: String,
    val servingGrams: Double,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val fiberGrams: Double,
    val sodiumMg: Int,
    val dietarySuitability: DietarySuitability,
    val preferredGoals: Set<FitnessGoal>,
    val recommendedMeals: Set<MealType>,
    val keyIngredients: List<String>,
    val pairingTip: String,
    val nutritionHighlight: String
) {
    fun scaledNutrition(multiplier: Double): ScaledDishNutrition {
        val safeMult = multiplier.coerceIn(0.5, 3.0)
        return ScaledDishNutrition(
            servingsMultiplier = safeMult,
            servingGrams = ((servingGrams * safeMult) * 10.0).roundToInt() / 10.0,
            calories = (calories * safeMult).roundToInt().coerceAtLeast(1),
            proteinGrams = ((proteinGrams * safeMult) * 10.0).roundToInt() / 10.0,
            carbsGrams = ((carbsGrams * safeMult) * 10.0).roundToInt() / 10.0,
            fatGrams = ((fatGrams * safeMult) * 10.0).roundToInt() / 10.0,
            fiberGrams = ((fiberGrams * safeMult) * 10.0).roundToInt() / 10.0,
            sodiumMg = (sodiumMg * safeMult).roundToInt().coerceAtLeast(0)
        )
    }

    val proteinCalorieShare: Double
        get() = if (calories <= 0) 0.0 else (proteinGrams * 4.0) / calories.toDouble()
}

data class ScaledDishNutrition(
    val servingsMultiplier: Double,
    val servingGrams: Double,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val fiberGrams: Double,
    val sodiumMg: Int
)

data class RecommendedDishItem(
    val dish: FilipinoDish,
    val matchScore: Int,
    val suggestedServings: Double,
    val adjustedCalories: Int,
    val adjustedProtein: Double,
    val adjustedCarbs: Double,
    val adjustedFat: Double,
    val fitBadge: String,
    val goalReason: String,
    val fitsRemainingCalories: Boolean,
    val isFavorite: Boolean
)

data class MealSlotRecommendation(
    val mealType: MealType,
    val targetCalories: Int,
    val recommendation: RecommendedDishItem,
    val pairingNote: String
)

object FilipinoFoodRecommendationEngine {

    fun goalDisplayLabel(goal: FitnessGoal): String = when (goal) {
        FitnessGoal.LOSE_WEIGHT -> "Weight Loss"
        FitnessGoal.MAINTAIN_WEIGHT -> "Weight Maintenance"
        FitnessGoal.GAIN_WEIGHT -> "Weight Gain"
        FitnessGoal.BUILD_MUSCLE -> "Muscle Building"
    }

    fun inferGoal(profile: OnboardingProfile?, dailyCalorieTarget: Int): FitnessGoal {
        if (profile != null) return profile.fitnessGoal
        return when {
            dailyCalorieTarget <= 1750 -> FitnessGoal.LOSE_WEIGHT
            dailyCalorieTarget >= 2500 -> FitnessGoal.GAIN_WEIGHT
            else -> FitnessGoal.MAINTAIN_WEIGHT
        }
    }

    fun rankRecommendations(
        dishes: List<FilipinoDish>,
        profile: OnboardingProfile?,
        dailyCalorieTarget: Int,
        consumedCaloriesToday: Int,
        favoriteIds: Set<String>
    ): List<RecommendedDishItem> {
        val safeTarget = dailyCalorieTarget.coerceIn(800, 10000)
        val remainingCalories = (safeTarget - consumedCaloriesToday).coerceAtLeast(0)
        val goal = inferGoal(profile, safeTarget)
        val eatingPreference = profile?.eatingPreference ?: EatingPreference.BALANCED

        return dishes.map { dish ->
            val suggestedServings = computeSuggestedServings(
                dish = dish,
                goal = goal,
                remainingCalories = remainingCalories,
                consumedCaloriesToday = consumedCaloriesToday
            )
            val scaled = dish.scaledNutrition(suggestedServings)
            val fitsRemaining = if (consumedCaloriesToday > 0) {
                scaled.calories <= remainingCalories + 40
            } else {
                scaled.calories <= safeTarget
            }

            var score = 50

            // 1. Eating preference compatibility
            score += when (eatingPreference) {
                EatingPreference.VEGAN -> when (dish.dietarySuitability) {
                    DietarySuitability.VEGAN -> 40
                    DietarySuitability.VEGETARIAN -> 8
                    else -> -55
                }
                EatingPreference.VEGETARIAN -> when (dish.dietarySuitability) {
                    DietarySuitability.VEGAN, DietarySuitability.VEGETARIAN -> 35
                    DietarySuitability.PESCATARIAN -> -15
                    DietarySuitability.OMNIVORE -> -50
                }
                EatingPreference.HIGH_PROTEIN -> when {
                    dish.proteinGrams >= 24.0 || dish.proteinCalorieShare >= 0.30 -> 26
                    dish.proteinGrams >= 16.0 -> 12
                    else -> -6
                }
                EatingPreference.LOW_CARB -> when {
                    dish.carbsGrams <= 12.0 -> 26
                    dish.carbsGrams <= 22.0 -> 10
                    else -> -18
                }
                EatingPreference.BALANCED, EatingPreference.NONE -> 6
            }

            // 2. Fitness goal alignment
            score += when (goal) {
                FitnessGoal.LOSE_WEIGHT -> {
                    var delta = 0
                    if (dish.calories <= 240) delta += 24
                    else if (dish.calories <= 330) delta += 16
                    else if (dish.calories >= 420) delta -= 12

                    if (dish.proteinCalorieShare >= 0.28) delta += 14
                    if (dish.fiberGrams >= 3.5) delta += 10
                    if (dish.isSoup) delta += 10
                    if (FitnessGoal.LOSE_WEIGHT in dish.preferredGoals) delta += 12
                    delta
                }
                FitnessGoal.MAINTAIN_WEIGHT -> {
                    var delta = 0
                    if (dish.calories in 210..420) delta += 16
                    if (dish.proteinGrams >= 16.0) delta += 12
                    if (dish.fiberGrams >= 2.5) delta += 8
                    if (FitnessGoal.MAINTAIN_WEIGHT in dish.preferredGoals) delta += 14
                    delta
                }
                FitnessGoal.GAIN_WEIGHT -> {
                    var delta = 0
                    if (dish.calories >= 340) delta += 22
                    else if (dish.calories >= 260) delta += 12
                    else if (dish.calories < 180) delta -= 10
                    if (dish.proteinGrams >= 18.0) delta += 12
                    if (FitnessGoal.GAIN_WEIGHT in dish.preferredGoals) delta += 14
                    delta
                }
                FitnessGoal.BUILD_MUSCLE -> {
                    var delta = 0
                    if (dish.proteinGrams >= 26.0) delta += 28
                    else if (dish.proteinGrams >= 20.0) delta += 20
                    else if (dish.proteinGrams >= 14.0) delta += 10
                    else delta -= 10
                    if (dish.proteinCalorieShare >= 0.28) delta += 12
                    if (FitnessGoal.BUILD_MUSCLE in dish.preferredGoals) delta += 14
                    delta
                }
            }

            // 3. Daily remaining calorie budget awareness
            if (consumedCaloriesToday > 0) {
                score += when {
                    remainingCalories <= 0 -> if (dish.calories <= 220) 10 else -18
                    scaled.calories <= remainingCalories -> 16
                    scaled.calories <= remainingCalories + 80 -> 4
                    else -> -16
                }
            }

            // 4. Gentle bump if already saved to favorites
            val isFavorite = dish.id in favoriteIds
            if (isFavorite) score += 2

            val fitBadge = computeFitBadge(
                dish = dish,
                goal = goal,
                eatingPreference = eatingPreference
            )
            val goalReason = buildGoalReason(
                dish = dish,
                scaled = scaled,
                goal = goal,
                profile = profile,
                dailyCalorieTarget = safeTarget,
                remainingCalories = remainingCalories,
                consumedCaloriesToday = consumedCaloriesToday
            )

            RecommendedDishItem(
                dish = dish,
                matchScore = score,
                suggestedServings = suggestedServings,
                adjustedCalories = scaled.calories,
                adjustedProtein = scaled.proteinGrams,
                adjustedCarbs = scaled.carbsGrams,
                adjustedFat = scaled.fatGrams,
                fitBadge = fitBadge,
                goalReason = goalReason,
                fitsRemainingCalories = fitsRemaining,
                isFavorite = isFavorite
            )
        }.sortedWith(
            compareByDescending<RecommendedDishItem> { it.matchScore }
                .thenByDescending { it.dish.proteinGrams }
                .thenBy { it.dish.name }
        )
    }

    fun buildDailyMealSuggestions(
        ranked: List<RecommendedDishItem>,
        dailyCalorieTarget: Int,
        fitnessGoal: FitnessGoal
    ): List<MealSlotRecommendation> {
        if (ranked.isEmpty()) return emptyList()
        val safeTarget = dailyCalorieTarget.coerceIn(800, 10000)

        val slotBudgets = listOf(
            MealType.BREAKFAST to (safeTarget * 0.25).roundToInt(),
            MealType.LUNCH to (safeTarget * 0.35).roundToInt(),
            MealType.DINNER to (safeTarget * 0.30).roundToInt(),
            MealType.SNACKS to (safeTarget * 0.10).roundToInt().coerceAtLeast(150)
        )

        val usedIds = mutableSetOf<String>()
        return slotBudgets.mapNotNull { (mealType, budget) ->
            val candidates = ranked.filter { it.dish.id !in usedIds }
                .ifEmpty { ranked }

            val picked = candidates.maxByOrNull { item ->
                val mealFitBonus = if (mealType in item.dish.recommendedMeals) 30 else 0
                val calorieDeltaPenalty = (abs(item.adjustedCalories - budget) / 25.0).roundToInt()
                item.matchScore + mealFitBonus - calorieDeltaPenalty
            } ?: return@mapNotNull null

            usedIds.add(picked.dish.id)

            val pairingNote = when (mealType) {
                MealType.BREAKFAST -> when (fitnessGoal) {
                    FitnessGoal.LOSE_WEIGHT -> "Light morning start with warm broth or boiled egg."
                    FitnessGoal.GAIN_WEIGHT, FitnessGoal.BUILD_MUSCLE -> "Pair with 1 cup steamed or garlic rice for morning fuel."
                    FitnessGoal.MAINTAIN_WEIGHT -> "Balanced morning portion within your calorie pace."
                }
                MealType.LUNCH -> when (fitnessGoal) {
                    FitnessGoal.LOSE_WEIGHT -> "Pair with ½ cup brown or white rice to stay on target."
                    FitnessGoal.GAIN_WEIGHT, FitnessGoal.BUILD_MUSCLE -> "Add 1–1½ cups rice for sustained training energy."
                    FitnessGoal.MAINTAIN_WEIGHT -> "Pair with ¾–1 cup steamed rice for midday balance."
                }
                MealType.DINNER -> when (fitnessGoal) {
                    FitnessGoal.LOSE_WEIGHT -> "Enjoy lighter on rice or extra gulay for evening satiety."
                    FitnessGoal.GAIN_WEIGHT, FitnessGoal.BUILD_MUSCLE -> "Protein-rich evening main to support overnight recovery."
                    FitnessGoal.MAINTAIN_WEIGHT -> "Comforting home-cooked ulam that keeps your day balanced."
                }
                MealType.SNACKS -> "Light Filipino merienda or vegetable side between meals."
            }

            MealSlotRecommendation(
                mealType = mealType,
                targetCalories = budget,
                recommendation = picked,
                pairingNote = pairingNote
            )
        }
    }

    fun filterDishes(
        ranked: List<RecommendedDishItem>,
        category: FilipinoFoodCategory,
        query: String,
        favoritesOnly: Boolean
    ): List<RecommendedDishItem> {
        val cleanQuery = query.trim()
        return ranked.filter { item ->
            val matchesCategory = when (category) {
                FilipinoFoodCategory.ALL -> true
                FilipinoFoodCategory.SOUPS -> item.dish.isSoup
                else -> item.dish.category == category
            }
            val matchesFavorite = !favoritesOnly || item.isFavorite
            val matchesQuery = cleanQuery.isEmpty() ||
                item.dish.name.contains(cleanQuery, ignoreCase = true) ||
                item.dish.subtitle.contains(cleanQuery, ignoreCase = true) ||
                item.dish.category.label.contains(cleanQuery, ignoreCase = true) ||
                item.dish.keyIngredients.any { it.contains(cleanQuery, ignoreCase = true) }

            matchesCategory && matchesFavorite && matchesQuery
        }
    }

    private fun computeSuggestedServings(
        dish: FilipinoDish,
        goal: FitnessGoal,
        remainingCalories: Int,
        consumedCaloriesToday: Int
    ): Double {
        val base = when (goal) {
            FitnessGoal.LOSE_WEIGHT -> if (dish.calories > 410) 0.75 else 1.0
            FitnessGoal.MAINTAIN_WEIGHT -> 1.0
            FitnessGoal.GAIN_WEIGHT -> if (dish.calories < 300) 1.5 else if (dish.calories < 420) 1.25 else 1.0
            FitnessGoal.BUILD_MUSCLE -> if (dish.proteinGrams >= 20.0 && dish.calories < 360) 1.5 else 1.0
        }
        if (consumedCaloriesToday > 0 && remainingCalories in 120..300 && (dish.calories * base) > remainingCalories + 50) {
            if ((dish.calories * 0.75) <= remainingCalories + 40) return 0.75
            if ((dish.calories * 0.5) <= remainingCalories + 40) return 0.5
        }
        return base
    }

    private fun computeFitBadge(
        dish: FilipinoDish,
        goal: FitnessGoal,
        eatingPreference: EatingPreference
    ): String {
        return when {
            eatingPreference == EatingPreference.LOW_CARB && dish.carbsGrams <= 12.0 -> "Low Carb"
            dish.proteinCalorieShare >= 0.34 || dish.proteinGrams >= 26.0 -> "High Protein"
            goal == FitnessGoal.LOSE_WEIGHT && dish.isSoup && dish.calories <= 260 -> "Light & Filling"
            goal == FitnessGoal.LOSE_WEIGHT && dish.calories <= 220 -> "Calorie Smart"
            goal == FitnessGoal.GAIN_WEIGHT && dish.calories >= 380 -> "Calorie-Dense"
            dish.fiberGrams >= 4.0 -> "Fiber Rich"
            else -> "Balanced"
        }
    }

    private fun buildGoalReason(
        dish: FilipinoDish,
        scaled: ScaledDishNutrition,
        goal: FitnessGoal,
        profile: OnboardingProfile?,
        dailyCalorieTarget: Int,
        remainingCalories: Int,
        consumedCaloriesToday: Int
    ): String {
        val weightProgressNote = if (profile?.targetWeightKg != null) {
            val diff = profile.currentWeightKg - profile.targetWeightKg
            when {
                goal == FitnessGoal.LOSE_WEIGHT && diff > 0.5 ->
                    "Supports your ${CalorieGoalCalculator.formatWeight(profile.targetWeightKg, profile.weightInputUnit)} target weight. "
                (goal == FitnessGoal.GAIN_WEIGHT || goal == FitnessGoal.BUILD_MUSCLE) && diff < -0.5 ->
                    "Supports progressing toward ${CalorieGoalCalculator.formatWeight(profile.targetWeightKg, profile.weightInputUnit)}. "
                else -> ""
            }
        } else ""

        val goalCore = when (goal) {
            FitnessGoal.LOSE_WEIGHT -> buildString {
                append("${dish.name} provides ${scaled.calories} kcal with ${scaled.proteinGrams}g protein")
                if (dish.isSoup) append(" in a warm, broth-based serving that promotes fullness")
                else if (dish.fiberGrams >= 3.5) append(" and ${scaled.fiberGrams}g fiber to keep hunger steady")
                else append(" for portion-controlled calorie management")
                append(". ")
            }
            FitnessGoal.MAINTAIN_WEIGHT ->
                "${dish.name} delivers ${scaled.calories} kcal with balanced ${scaled.proteinGrams}g protein, ${scaled.carbsGrams}g carbs, and ${scaled.fatGrams}g fat for your ${"%,d".format(dailyCalorieTarget)} kcal daily target. "
            FitnessGoal.GAIN_WEIGHT ->
                "${dish.name} supplies ${scaled.calories} kcal and ${scaled.proteinGrams}g protein (${dish.pairingTip.replaceFirstChar { it.lowercase() }}), helping you hit your surplus smoothly. "
            FitnessGoal.BUILD_MUSCLE ->
                "${dish.name} offers ${scaled.proteinGrams}g protein and ${scaled.calories} kcal to support muscle repair and lean mass growth. "
        }

        val budgetNote = if (consumedCaloriesToday > 0) {
            if (scaled.calories <= remainingCalories) {
                "Fits comfortably within your ${"%,d".format(remainingCalories)} kcal remaining today."
            } else {
                "At ${"%,d".format(remainingCalories)} kcal remaining today, try a 0.5x–0.75x portion or pair without extra rice."
            }
        } else {
            dish.nutritionHighlight
        }

        return (weightProgressNote + goalCore + budgetNote).trim()
    }
}
