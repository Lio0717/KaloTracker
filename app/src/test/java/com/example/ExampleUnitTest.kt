package com.example

import com.example.domain.model.EnergyUnit
import com.example.domain.model.MealType
import com.example.domain.model.NutritionFormatter
import com.example.domain.model.UserPreferences
import com.example.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun userPreferences_calculatesMacroGramGoalsCorrectly() {
        val prefs = UserPreferences(
            dailyCalorieGoal = 2000,
            proteinRatioPercent = 25,
            carbsRatioPercent = 45,
            fatRatioPercent = 30
        )
        // 2000 * 0.25 / 4 = 125g protein
        // 2000 * 0.45 / 4 = 225g carbs
        // 2000 * 0.30 / 9 = 66.67 -> 67g fat
        assertEquals(125, prefs.proteinGoalGrams)
        assertEquals(225, prefs.carbsGoalGrams)
        assertEquals(67, prefs.fatGoalGrams)
    }

    @Test
    fun nutritionFormatter_convertsEnergyAndWeightUnits() {
        assertEquals("2,000 kcal", NutritionFormatter.formatEnergy(2000, EnergyUnit.KCAL))
        assertEquals("8,368 kJ", NutritionFormatter.formatEnergy(2000, EnergyUnit.KJ))
        assertEquals("41 g", NutritionFormatter.formatMacroGrams(41.0, WeightUnit.GRAMS))
        assertEquals("4.7 g", NutritionFormatter.formatMacroGrams(4.7, WeightUnit.GRAMS))
        assertEquals("1.0 oz", NutritionFormatter.formatServingWeight(28.35, WeightUnit.OUNCES))
    }

    @Test
    fun mealType_parsesLabelsSafely() {
        assertEquals(MealType.BREAKFAST, MealType.fromLabel("breakfast"))
        assertEquals(MealType.LUNCH, MealType.fromLabel("Lunch"))
        assertEquals(MealType.DINNER, MealType.fromLabel("DINNER"))
        assertEquals(MealType.SNACKS, MealType.fromLabel("unknown"))
    }

    @Test
    fun kaloDate_dateArithmeticAndEpochDayAreConsistent() {
        val date = com.example.domain.model.KaloDate(2026, 11, 27)
        val nextDay = date.plusDays(1)
        assertEquals(2026, nextDay.year)
        assertEquals(11, nextDay.month)
        assertEquals(28, nextDay.dayOfMonth)
        assertEquals(date.toEpochDay() + 1L, nextDay.toEpochDay())
        assertEquals(date, nextDay.minusDays(1))
    }

    @Test
    fun themeMode_parsesStoredNamesWithSystemFallback() {
        assertEquals(com.example.domain.model.ThemeMode.LIGHT, com.example.domain.model.ThemeMode.fromStoredName("LIGHT"))
        assertEquals(com.example.domain.model.ThemeMode.DARK, com.example.domain.model.ThemeMode.fromStoredName("dark"))
        assertEquals(com.example.domain.model.ThemeMode.SYSTEM, com.example.domain.model.ThemeMode.fromStoredName("SYSTEM"))
        assertEquals(com.example.domain.model.ThemeMode.SYSTEM, com.example.domain.model.ThemeMode.fromStoredName(null))
        assertEquals(com.example.domain.model.ThemeMode.SYSTEM, com.example.domain.model.ThemeMode.fromStoredName("unexpected"))
    }

    @Test
    fun reminderSchedule_parsesStoredNamesSafely() {
        assertEquals(
            com.example.domain.model.ReminderSchedule.THREE_MEALS,
            com.example.domain.model.ReminderSchedule.fromStoredName("THREE_MEALS")
        )
        assertEquals(
            com.example.domain.model.ReminderSchedule.MORNING_EVENING,
            com.example.domain.model.ReminderSchedule.fromStoredName("morning_evening")
        )
        assertEquals(
            com.example.domain.model.ReminderSchedule.EVENING_CHECKIN,
            com.example.domain.model.ReminderSchedule.fromStoredName("EVENING_CHECKIN")
        )
        assertEquals(
            com.example.domain.model.ReminderSchedule.THREE_MEALS,
            com.example.domain.model.ReminderSchedule.fromStoredName("unknown")
        )
    }

    @Test
    fun historyStats_calculatesSevenDayAverageAndConsecutiveStreak() {
        val today = 20_500L
        val meals = listOf(
            sampleMeal(id = 1L, epochDay = today, calories = 600),
            sampleMeal(id = 2L, epochDay = today, calories = 1400),
            sampleMeal(id = 3L, epochDay = today - 1L, calories = 1800),
            sampleMeal(id = 4L, epochDay = today - 2L, calories = 2200),
            sampleMeal(id = 5L, epochDay = today - 4L, calories = 1500)
        )
        val stats = com.example.viewmodel.KaloViewModel.computeHistoryStats(meals, today)
        // Logged days in 7-day window: today=2000, today-1=1800, today-2=2200, today-4=1500 -> avg = 7500 / 4 = 1875
        assertEquals(1875, stats.sevenDayAverageCalories)
        // Consecutive days from today: today, today-1, today-2 -> 3 days
        assertEquals(3, stats.currentStreakDays)
    }

    @Test
    fun kaloDate_roundTripsEpochDayAndFormatsTime() {
        val date = com.example.domain.model.KaloDate(2026, 11, 27)
        val roundTripped = com.example.domain.model.KaloDate.fromEpochDay(date.toEpochDay())
        assertEquals(date, roundTripped)
        val formattedTime = com.example.domain.model.KaloDate.formatTime(1_700_000_000_000L)
        org.junit.Assert.assertTrue(formattedTime.isNotBlank())
    }

    @Test
    fun calorieGoalCalculator_computesMifflinStJeorAndTdeeAccurately() {
        val maleProfile = com.example.domain.model.OnboardingProfile(
            biologicalSex = com.example.domain.model.BiologicalSex.MALE,
            age = 30,
            heightCm = 175.0,
            currentWeightKg = 75.0,
            targetWeightKg = 70.0,
            fitnessGoal = com.example.domain.model.FitnessGoal.LOSE_WEIGHT,
            activityLevel = com.example.domain.model.ActivityLevel.MODERATELY_ACTIVE,
            dailyLifestyle = com.example.domain.model.DailyLifestyle.MOSTLY_SITTING
        )
        // BMR = 10*75 + 6.25*175 - 5*30 + 5 = 750 + 1093.75 - 150 + 5 = 1698.75 -> 1699
        // TDEE = 1699 * 1.55 = 2633.45 -> 2633
        // Lose Weight (-450 kcal) -> 2183
        val result = com.example.domain.model.CalorieGoalCalculator.calculate(maleProfile)
        assertEquals(1699, result.bmr)
        assertEquals(2633, result.tdee)
        assertEquals(2183, result.recommendedCalories)
        assertEquals(false, result.isUnder18Safeguard)
        assertEquals(false, result.minimumFloorApplied)

        // Changing lifestyle alone should NOT double-count TDEE
        val activeLifestyleProfile = maleProfile.copy(
            dailyLifestyle = com.example.domain.model.DailyLifestyle.PHYSICALLY_ACTIVE
        )
        val resultActiveLifestyle = com.example.domain.model.CalorieGoalCalculator.calculate(activeLifestyleProfile)
        assertEquals(result.tdee, resultActiveLifestyle.tdee)
        assertEquals(result.recommendedCalories, resultActiveLifestyle.recommendedCalories)
    }

    @Test
    fun calorieGoalCalculator_enforcesMinimumFloorAndUnder18Safeguard() {
        val petiteFemale = com.example.domain.model.OnboardingProfile(
            biologicalSex = com.example.domain.model.BiologicalSex.FEMALE,
            age = 35,
            heightCm = 152.0,
            currentWeightKg = 48.0,
            targetWeightKg = 44.0,
            fitnessGoal = com.example.domain.model.FitnessGoal.LOSE_WEIGHT,
            activityLevel = com.example.domain.model.ActivityLevel.SEDENTARY
        )
        val femaleResult = com.example.domain.model.CalorieGoalCalculator.calculate(petiteFemale)
        org.junit.Assert.assertTrue(femaleResult.recommendedCalories >= 1200)
        org.junit.Assert.assertTrue(femaleResult.minimumFloorApplied)

        val teenUser = com.example.domain.model.OnboardingProfile(
            biologicalSex = com.example.domain.model.BiologicalSex.MALE,
            age = 16,
            heightCm = 170.0,
            currentWeightKg = 68.0,
            targetWeightKg = 62.0,
            fitnessGoal = com.example.domain.model.FitnessGoal.LOSE_WEIGHT,
            activityLevel = com.example.domain.model.ActivityLevel.MODERATELY_ACTIVE
        )
        val teenResult = com.example.domain.model.CalorieGoalCalculator.calculate(teenUser)
        org.junit.Assert.assertTrue(teenResult.isUnder18Safeguard)
        // No adult deficit applied for under-18 users
        assertEquals(teenResult.tdee, teenResult.recommendedCalories)
    }

    @Test
    fun calorieGoalCalculator_validatesBasicInfoTargetWeightAndUnitConversions() {
        val invalidAge = com.example.domain.model.CalorieGoalCalculator.validateBasicInfo(
            age = 10,
            weightKg = 65.0,
            heightCm = 170.0
        )
        org.junit.Assert.assertFalse(invalidAge.isValid)

        val invalidDirection = com.example.domain.model.CalorieGoalCalculator.validateTargetWeight(
            currentWeightKg = 70.0,
            targetWeightKg = 75.0,
            heightCm = 175.0,
            goal = com.example.domain.model.FitnessGoal.LOSE_WEIGHT,
            age = 25
        )
        org.junit.Assert.assertFalse(invalidDirection.isValid)

        val cm = com.example.domain.model.CalorieGoalCalculator.ftInToCm(5, 10)
        val (ft, inches) = com.example.domain.model.CalorieGoalCalculator.cmToFtIn(cm)
        assertEquals(5, ft)
        assertEquals(10, inches)

        val lbs = com.example.domain.model.CalorieGoalCalculator.kgToLbs(70.0)
        val roundTripKg = com.example.domain.model.CalorieGoalCalculator.lbsToKg(lbs)
        assertEquals(70.0, roundTripKg, 0.01)
    }

    @Test
    fun filipinoFoodCatalog_containsAllRequestedCategoriesAndUniqueIds() {
        val dishes = com.example.domain.model.FilipinoFoodCatalog.allDishes
        val ids = dishes.map { it.id }.toSet()
        assertEquals(dishes.size, ids.size)
        org.junit.Assert.assertTrue(dishes.any { it.id == "chicken_tinola" })
        org.junit.Assert.assertTrue(dishes.any { it.id == "sinigang_bangus" })
        org.junit.Assert.assertTrue(dishes.any { it.id == "pinakbet" })
        org.junit.Assert.assertTrue(dishes.any { it.id == "pork_adobo" })
        org.junit.Assert.assertTrue(dishes.any { it.id == "arroz_caldo" })
        org.junit.Assert.assertTrue(dishes.all { it.calories > 0 && it.servingGrams > 0.0 })
    }

    @Test
    fun filipinoRecommendationEngine_ranksDishesAccordingToGoalAndPreferences() {
        val dishes = com.example.domain.model.FilipinoFoodCatalog.allDishes

        val weightLossProfile = com.example.domain.model.OnboardingProfile(
            fitnessGoal = com.example.domain.model.FitnessGoal.LOSE_WEIGHT,
            currentWeightKg = 80.0,
            targetWeightKg = 70.0,
            eatingPreference = com.example.domain.model.EatingPreference.BALANCED,
            dailyCalorieTarget = 1600
        )
        val lossRanked = com.example.domain.model.FilipinoFoodRecommendationEngine.rankRecommendations(
            dishes = dishes,
            profile = weightLossProfile,
            dailyCalorieTarget = 1600,
            consumedCaloriesToday = 1350,
            favoriteIds = setOf("chicken_tinola")
        )
        // Top picks for Weight Loss with 250 kcal remaining should favor light, high-protein or soup dishes
        val topLoss = lossRanked.take(5)
        org.junit.Assert.assertTrue(topLoss.all { it.adjustedCalories <= 290 })
        org.junit.Assert.assertTrue(topLoss.first().isFavorite || topLoss.any { it.dish.id == "inihaw_tilapia" || it.dish.id == "tinolang_isda" || it.dish.id == "chicken_tinola" })

        val veganProfile = com.example.domain.model.OnboardingProfile(
            fitnessGoal = com.example.domain.model.FitnessGoal.MAINTAIN_WEIGHT,
            eatingPreference = com.example.domain.model.EatingPreference.VEGAN,
            dailyCalorieTarget = 2000
        )
        val veganRanked = com.example.domain.model.FilipinoFoodRecommendationEngine.rankRecommendations(
            dishes = dishes,
            profile = veganProfile,
            dailyCalorieTarget = 2000,
            consumedCaloriesToday = 0,
            favoriteIds = emptySet()
        )
        // Top ranked dishes for vegan users must be plant-based (e.g., Ginisang Monggo, Ginisang Sayote, Laing)
        assertEquals(com.example.domain.model.DietarySuitability.VEGAN, veganRanked.first().dish.dietarySuitability)
    }

    @Test
    fun filipinoRecommendationEngine_buildsDistinctMealSlotsAndFiltersCategories() {
        val dishes = com.example.domain.model.FilipinoFoodCatalog.allDishes
        val muscleProfile = com.example.domain.model.OnboardingProfile(
            fitnessGoal = com.example.domain.model.FitnessGoal.BUILD_MUSCLE,
            currentWeightKg = 68.0,
            targetWeightKg = 74.0,
            eatingPreference = com.example.domain.model.EatingPreference.HIGH_PROTEIN,
            dailyCalorieTarget = 2600
        )
        val ranked = com.example.domain.model.FilipinoFoodRecommendationEngine.rankRecommendations(
            dishes = dishes,
            profile = muscleProfile,
            dailyCalorieTarget = 2600,
            consumedCaloriesToday = 0,
            favoriteIds = setOf("chicken_inasal")
        )

        val slots = com.example.domain.model.FilipinoFoodRecommendationEngine.buildDailyMealSuggestions(
            ranked = ranked,
            dailyCalorieTarget = 2600,
            fitnessGoal = com.example.domain.model.FitnessGoal.BUILD_MUSCLE
        )
        assertEquals(4, slots.size)
        assertEquals(4, slots.map { it.recommendation.dish.id }.toSet().size)

        val soups = com.example.domain.model.FilipinoFoodRecommendationEngine.filterDishes(
            ranked = ranked,
            category = com.example.domain.model.FilipinoFoodCategory.SOUPS,
            query = "",
            favoritesOnly = false
        )
        org.junit.Assert.assertTrue(soups.isNotEmpty() && soups.all { it.dish.isSoup })

        val favOnly = com.example.domain.model.FilipinoFoodRecommendationEngine.filterDishes(
            ranked = ranked,
            category = com.example.domain.model.FilipinoFoodCategory.ALL,
            query = "inasal",
            favoritesOnly = true
        )
        assertEquals(1, favOnly.size)
        assertEquals("chicken_inasal", favOnly.first().dish.id)

        val scaled = favOnly.first().dish.scaledNutrition(1.5)
        assertEquals(kotlin.math.round(favOnly.first().dish.calories * 1.5).toInt(), scaled.calories)
    }

    @Test
    fun kaloAiToolExecutor_reportsDailySummaryAndRemainingCaloriesAccurately() {
        val today = 20_600L
        val snapshot = sampleSnapshot(
            todayEpochDay = today,
            dailyGoal = 2000,
            meals = listOf(
                sampleMeal(id = 1L, epochDay = today, calories = 650, protein = 35.0, mealType = MealType.BREAKFAST),
                sampleMeal(id = 2L, epochDay = today, calories = 850, protein = 45.0, mealType = MealType.LUNCH)
            )
        )

        val summary = com.example.domain.model.KaloAiToolExecutor.getDailyNutritionSummary(snapshot, dayOffset = 0).payload
        assertEquals(2, summary["loggedMealCount"])
        assertEquals(1500, summary["caloriesConsumedKcal"])
        assertEquals(500, summary["remainingCaloriesKcal"])
        assertEquals(0, summary["overGoalByKcal"])

        val remaining = com.example.domain.model.KaloAiToolExecutor.getRemainingCalories(snapshot).payload
        assertEquals(500, remaining["remainingCaloriesKcal"])
        assertEquals(1500, remaining["caloriesConsumedTodayKcal"])

        // Over-goal case
        val overSnapshot = snapshot.copy(
            allMeals = snapshot.allMeals + sampleMeal(id = 3L, epochDay = today, calories = 800, mealType = MealType.DINNER)
        )
        val overRemaining = com.example.domain.model.KaloAiToolExecutor.getRemainingCalories(overSnapshot).payload
        assertEquals(0, overRemaining["remainingCaloriesKcal"])
        assertEquals(300, overRemaining["overGoalByKcal"])
    }

    @Test
    fun kaloAiToolExecutor_handlesIncompleteAndCompleteUserProfilesWithoutHallucinating() {
        val incompleteSnapshot = sampleSnapshot(
            todayEpochDay = 20_600L,
            dailyGoal = 2000,
            onboardingProfile = null
        )
        val incompletePayload = com.example.domain.model.KaloAiToolExecutor.getUserNutritionProfile(incompleteSnapshot).payload
        assertEquals(false, incompletePayload["profileComplete"])
        val missingFields = incompletePayload["missingProfileFields"] as List<*>
        org.junit.Assert.assertTrue(missingFields.contains("currentWeight"))
        org.junit.Assert.assertTrue(missingFields.contains("age"))

        val completeSnapshot = sampleSnapshot(
            todayEpochDay = 20_600L,
            dailyGoal = 1950,
            onboardingProfile = com.example.domain.model.OnboardingProfile(
                displayName = "Marco",
                biologicalSex = com.example.domain.model.BiologicalSex.MALE,
                age = 29,
                heightCm = 172.0,
                currentWeightKg = 76.0,
                targetWeightKg = 70.0,
                fitnessGoal = com.example.domain.model.FitnessGoal.LOSE_WEIGHT,
                activityLevel = com.example.domain.model.ActivityLevel.MODERATELY_ACTIVE,
                eatingPreference = com.example.domain.model.EatingPreference.BALANCED,
                dailyCalorieTarget = 1950,
                calculatedBmr = 1670,
                calculatedTdee = 2400,
                onboardingCompleted = true
            )
        )
        val completePayload = com.example.domain.model.KaloAiToolExecutor.getUserNutritionProfile(completeSnapshot).payload
        assertEquals(true, completePayload["profileComplete"])
        assertEquals("Marco", completePayload["displayName"])
        assertEquals(29, completePayload["age"])
        assertEquals("Lose Weight", completePayload["fitnessGoal"])
        assertEquals(1950, completePayload["activeDailyCalorieGoalKcal"])
    }

    @Test
    fun kaloAiToolExecutor_retrievesMultiDayMealsAndCalculatesProgressStats() {
        val today = 20_600L
        val meals = listOf(
            sampleMeal(id = 1L, epochDay = today, calories = 1900, protein = 110.0),
            sampleMeal(id = 2L, epochDay = today - 1L, calories = 2050, protein = 120.0),
            sampleMeal(id = 3L, epochDay = today - 2L, calories = 2450, protein = 60.0),
            sampleMeal(id = 4L, epochDay = today - 5L, calories = 1750, protein = 70.0)
        )
        val snapshot = sampleSnapshot(todayEpochDay = today, dailyGoal = 2000, meals = meals)

        val recentMeals = com.example.domain.model.KaloAiToolExecutor.getLoggedMeals(snapshot, daysBack = 3).payload
        assertEquals(3, recentMeals["totalMealsFound"])

        val progress = com.example.domain.model.KaloAiToolExecutor.calculateNutritionProgress(snapshot).payload
        assertEquals(4, progress["sevenDayLoggedDays"])
        assertEquals(3, progress["currentStreakDays"])
        assertEquals(1, progress["daysOverTarget"])
        assertEquals(2, progress["daysLowProtein"])
    }

    @Test
    fun kaloAiToolExecutor_filtersAffordableFilipinoRecommendationsAndStagesConfirmation() {
        val today = 20_600L
        val snapshot = sampleSnapshot(
            todayEpochDay = today,
            dailyGoal = 1800,
            meals = listOf(sampleMeal(id = 1L, epochDay = today, calories = 1350, mealType = MealType.LUNCH))
        )

        val budgetRecs = com.example.domain.model.KaloAiToolExecutor.getFoodRecommendations(
            snapshot = snapshot,
            mealSlotRaw = "Dinner",
            budgetStyle = "cheaper budget",
            maxCalories = 480
        )
        org.junit.Assert.assertTrue(budgetRecs.recommendedDishIds.isNotEmpty())
        org.junit.Assert.assertTrue(
            budgetRecs.recommendedDishIds.all { com.example.domain.model.KaloAiToolExecutor.isBudgetFriendlyDish(it) }
        )

        val staged = com.example.domain.model.KaloAiToolExecutor.prepareMealLogConfirmation(
            snapshot = snapshot,
            dishId = "chicken_tinola",
            mealSlotRaw = "Dinner",
            servingsMultiplier = 1.0
        )
        val action = staged.pendingAction
        org.junit.Assert.assertNotNull(action)
        assertEquals("chicken_tinola", action!!.dishId)
        assertEquals(MealType.DINNER, action.mealType)
        assertEquals(false, action.isCompleted)

        val serialized = action.serialize()
        val restored = com.example.domain.model.PendingMealLogAction.deserialize(serialized)
        assertEquals(action, restored)

        val missingDish = com.example.domain.model.KaloAiToolExecutor.prepareMealLogConfirmation(
            snapshot = snapshot,
            dishId = "non_existent_dish",
            mealSlotRaw = "Lunch",
            servingsMultiplier = 1.0
        )
        org.junit.Assert.assertNull(missingDish.pendingAction)
        assertEquals(false, missingDish.payload["staged"])
    }

    @Test
    fun proactiveInsightEngine_evaluatesContextualSignalsAndRespectsDismissalAndToggle() {
        val today = 20_600L
        val lowRemainingSnapshot = sampleSnapshot(
            todayEpochDay = today,
            dailyGoal = 2000,
            currentHour = 17,
            meals = listOf(sampleMeal(id = 1L, epochDay = today, calories = 1750, protein = 90.0))
        )
        val lowInsight = com.example.domain.model.ProactiveInsightEngine.evaluate(lowRemainingSnapshot)
        org.junit.Assert.assertNotNull(lowInsight)
        assertEquals(
            com.example.domain.model.ProactiveInsightKind.LOW_CALORIES_REMAINING,
            lowInsight!!.kind
        )

        // Dismissed key moves to next applicable insight (after-meal check-in)
        val afterDismiss = com.example.domain.model.ProactiveInsightEngine.evaluate(
            snapshot = lowRemainingSnapshot,
            dismissedKeys = setOf(lowInsight.dismissKey)
        )
        org.junit.Assert.assertNotNull(afterDismiss)
        assertEquals(
            com.example.domain.model.ProactiveInsightKind.AFTER_MEAL_CHECKIN,
            afterDismiss!!.kind
        )

        // Evening summary when >= 19:00 and calorie headroom is still > 380
        val eveningSnapshot = sampleSnapshot(
            todayEpochDay = today,
            dailyGoal = 2000,
            currentHour = 20,
            meals = listOf(sampleMeal(id = 1L, epochDay = today, calories = 1400, protein = 95.0))
        )
        val eveningInsight = com.example.domain.model.ProactiveInsightEngine.evaluate(eveningSnapshot)
        org.junit.Assert.assertNotNull(eveningInsight)
        assertEquals(
            com.example.domain.model.ProactiveInsightKind.END_OF_DAY_SUMMARY,
            eveningInsight!!.kind
        )

        // Multi-day protein trend
        val multiDayLowProtein = sampleSnapshot(
            todayEpochDay = today,
            dailyGoal = 2000,
            currentHour = 11,
            meals = listOf(
                sampleMeal(id = 1L, epochDay = today - 1L, calories = 1500, protein = 40.0),
                sampleMeal(id = 2L, epochDay = today - 2L, calories = 1600, protein = 45.0),
                sampleMeal(id = 3L, epochDay = today - 3L, calories = 1550, protein = 35.0)
            )
        )
        val trendInsight = com.example.domain.model.ProactiveInsightEngine.evaluate(multiDayLowProtein)
        org.junit.Assert.assertNotNull(trendInsight)
        assertEquals(
            com.example.domain.model.ProactiveInsightKind.MULTI_DAY_TREND,
            trendInsight!!.kind
        )

        // Disabled setting suppresses all insights
        val disabledSnapshot = lowRemainingSnapshot.copy(
            preferences = lowRemainingSnapshot.preferences.copy(proactiveInsightsEnabled = false)
        )
        org.junit.Assert.assertNull(
            com.example.domain.model.ProactiveInsightEngine.evaluate(disabledSnapshot)
        )
    }

    private fun sampleSnapshot(
        todayEpochDay: Long,
        dailyGoal: Int,
        meals: List<com.example.domain.model.MealRecord> = emptyList(),
        onboardingProfile: com.example.domain.model.OnboardingProfile? = null,
        currentHour: Int = 14
    ): com.example.domain.model.KaloAiUserSnapshot = com.example.domain.model.KaloAiUserSnapshot(
        preferences = UserPreferences(
            dailyCalorieGoal = dailyGoal,
            proteinRatioPercent = 25,
            carbsRatioPercent = 45,
            fatRatioPercent = 30,
            proactiveInsightsEnabled = true
        ),
        onboardingProfile = onboardingProfile,
        allMeals = meals,
        favoriteFoodIds = emptySet(),
        todayEpochDay = todayEpochDay,
        currentHourOfDay = currentHour
    )

    private fun sampleMeal(
        id: Long,
        epochDay: Long,
        calories: Int,
        protein: Double = 30.0,
        mealType: MealType = MealType.LUNCH
    ): com.example.domain.model.MealRecord = com.example.domain.model.MealRecord(
        id = id,
        mealType = mealType,
        dateEpochDay = epochDay,
        timestamp = 1_700_000_000_000L + id,
        totalCalories = calories,
        totalProtein = protein,
        totalCarbs = 50.0,
        totalFat = 15.0,
        imageUri = null,
        confidenceNote = "",
        assumptions = emptyList(),
        items = listOf(
            com.example.domain.model.FoodItemDraft(
                localId = id * 10,
                name = "Chicken Tinola",
                servingGrams = 300.0,
                calories = calories,
                protein = protein,
                carbs = 50.0,
                fat = 15.0
            )
        )
    )
}
