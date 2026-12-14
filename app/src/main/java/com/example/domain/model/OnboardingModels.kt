package com.example.domain.model

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

enum class BiologicalSex(val label: String) {
    MALE("Male"),
    FEMALE("Female");

    companion object {
        fun fromStored(raw: String?): BiologicalSex =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MALE
    }
}

enum class WeightInputUnit(val label: String, val symbol: String) {
    KG("Kilograms (kg)", "kg"),
    LBS("Pounds (lbs)", "lbs");

    companion object {
        fun fromStored(raw: String?): WeightInputUnit =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: KG
    }
}

enum class HeightInputUnit(val label: String) {
    CM("cm"),
    FT_IN("ft / in");

    companion object {
        fun fromStored(raw: String?): HeightInputUnit =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CM
    }
}

enum class FitnessGoal(val label: String, val description: String) {
    LOSE_WEIGHT(
        label = "Lose Weight",
        description = "Create a steady, sustainable calorie deficit to reduce body weight"
    ),
    MAINTAIN_WEIGHT(
        label = "Maintain Weight",
        description = "Balance daily energy intake to maintain your current weight"
    ),
    GAIN_WEIGHT(
        label = "Gain Weight",
        description = "Add healthy weight gradually with a controlled calorie surplus"
    ),
    BUILD_MUSCLE(
        label = "Build Muscle",
        description = "Support strength training with a lean surplus and protein focus"
    );

    companion object {
        fun fromStored(raw: String?): FitnessGoal =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MAINTAIN_WEIGHT
    }
}

enum class ActivityLevel(
    val label: String,
    val description: String,
    val multiplier: Double
) {
    SEDENTARY(
        label = "Sedentary",
        description = "Little to no exercise",
        multiplier = 1.2
    ),
    LIGHTLY_ACTIVE(
        label = "Lightly Active",
        description = "Light exercise 1–3 days per week",
        multiplier = 1.375
    ),
    MODERATELY_ACTIVE(
        label = "Moderately Active",
        description = "Moderate exercise 3–5 days per week",
        multiplier = 1.55
    ),
    VERY_ACTIVE(
        label = "Very Active",
        description = "Intense exercise 6–7 days per week",
        multiplier = 1.725
    ),
    EXTREMELY_ACTIVE(
        label = "Extremely Active",
        description = "Very intense physical activity or physically demanding work",
        multiplier = 1.9
    );

    companion object {
        fun fromStored(raw: String?): ActivityLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LIGHTLY_ACTIVE
    }
}

enum class WorkoutFrequency(val label: String, val detail: String) {
    RARELY("Rarely or Never", "Focus on daily movement habits"),
    ONE_TO_TWO("1–2 times per week", "Light weekly training schedule"),
    THREE_TO_FOUR("3–4 times per week", "Consistent balanced training"),
    FIVE_TO_SIX("5–6 times per week", "High-frequency workout routine"),
    EVERY_DAY("Every day", "Daily structured exercise or sport");

    companion object {
        fun fromStored(raw: String?): WorkoutFrequency =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ONE_TO_TWO
    }
}

enum class EatingPreference(
    val label: String,
    val detail: String,
    val proteinPercent: Int,
    val carbsPercent: Int,
    val fatPercent: Int
) {
    NONE("No specific preference", "Flexible everyday nutrition", 25, 45, 30),
    BALANCED("Balanced Diet", "Well-rounded carbs, protein & healthy fats", 25, 45, 30),
    HIGH_PROTEIN("High Protein", "Extra protein to support satiety & muscle", 35, 40, 25),
    LOW_CARB("Low Carb", "Reduced carbs with higher protein & fats", 30, 25, 45),
    VEGETARIAN("Vegetarian", "Plant-forward with dairy or eggs", 25, 45, 30),
    VEGAN("Vegan", "100% plant-based food choices", 22, 50, 28);

    companion object {
        fun fromStored(raw: String?): EatingPreference =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class DailyLifestyle(val label: String, val detail: String) {
    MOSTLY_SITTING("Mostly Sitting", "Desk work, studying, or seated tasks most of the day"),
    MIX_SITTING_STANDING("A Mix of Sitting and Standing", "Alternating seated focus with regular light movement"),
    MOSTLY_STANDING("Mostly Standing", "Retail, teaching, or standing tasks through the day"),
    PHYSICALLY_ACTIVE("Physically Active", "Frequent walking, lifting, or hands-on physical work");

    companion object {
        fun fromStored(raw: String?): DailyLifestyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MIX_SITTING_STANDING
    }
}

data class OnboardingProfile(
    val uid: String = "",
    val displayName: String = "Alex",
    val biologicalSex: BiologicalSex = BiologicalSex.MALE,
    val age: Int = 28,
    val heightCm: Double = 172.0,
    val currentWeightKg: Double = 72.0,
    val targetWeightKg: Double? = 68.0,
    val weightInputUnit: WeightInputUnit = WeightInputUnit.KG,
    val heightInputUnit: HeightInputUnit = HeightInputUnit.CM,
    val fitnessGoal: FitnessGoal = FitnessGoal.MAINTAIN_WEIGHT,
    val activityLevel: ActivityLevel = ActivityLevel.LIGHTLY_ACTIVE,
    val workoutFrequency: WorkoutFrequency = WorkoutFrequency.THREE_TO_FOUR,
    val eatingPreference: EatingPreference = EatingPreference.BALANCED,
    val dailyLifestyle: DailyLifestyle = DailyLifestyle.MIX_SITTING_STANDING,
    val calculatedBmr: Int = 1650,
    val calculatedTdee: Int = 2269,
    val dailyCalorieTarget: Int = 2000,
    val onboardingCompleted: Boolean = false,
    val currentStepIndex: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)

data class CalorieCalculationResult(
    val bmr: Int,
    val tdee: Int,
    val recommendedCalories: Int,
    val calorieDelta: Int,
    val minSafeCalories: Int,
    val minimumFloorApplied: Boolean,
    val isUnder18Safeguard: Boolean,
    val unrealisticGoalWarning: String?,
    val explanationText: String,
    val contextRecommendation: String
)

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val warningMessage: String? = null
)

object CalorieGoalCalculator {
    const val MIN_AGE = 13
    const val MAX_AGE = 100
    const val MIN_WEIGHT_KG = 30.0
    const val MAX_WEIGHT_KG = 300.0
    const val MIN_HEIGHT_CM = 100.0
    const val MAX_HEIGHT_CM = 250.0

    private const val KG_TO_LBS = 2.20462262
    private const val CM_PER_INCH = 2.54

    fun kgToLbs(kg: Double): Double = kg * KG_TO_LBS

    fun lbsToKg(lbs: Double): Double = lbs / KG_TO_LBS

    fun cmToFtIn(cm: Double): Pair<Int, Int> {
        val totalInches = (cm / CM_PER_INCH).roundToInt().coerceAtLeast(1)
        val feet = totalInches / 12
        val inches = totalInches % 12
        return feet to inches
    }

    fun ftInToCm(feet: Int, inches: Int): Double {
        val totalInches = (feet * 12) + inches
        return totalInches * CM_PER_INCH
    }

    fun formatWeight(weightKg: Double, unit: WeightInputUnit): String {
        return when (unit) {
            WeightInputUnit.KG -> "%.1f kg".format(weightKg)
            WeightInputUnit.LBS -> "%.1f lbs".format(kgToLbs(weightKg))
        }
    }

    fun formatHeight(heightCm: Double, unit: HeightInputUnit): String {
        return when (unit) {
            HeightInputUnit.CM -> "${heightCm.roundToInt()} cm"
            HeightInputUnit.FT_IN -> {
                val (ft, inches) = cmToFtIn(heightCm)
                "$ft ft $inches in"
            }
        }
    }

    fun computeBmi(weightKg: Double, heightCm: Double): Double {
        val heightMeters = (heightCm / 100.0).coerceAtLeast(0.5)
        return weightKg / heightMeters.pow(2)
    }

    fun validateBasicInfo(
        age: Int?,
        weightKg: Double?,
        heightCm: Double?
    ): ValidationResult {
        if (age == null || age !in MIN_AGE..MAX_AGE) {
            return ValidationResult(
                isValid = false,
                errorMessage = "Please enter an age between $MIN_AGE and $MAX_AGE years."
            )
        }
        if (weightKg == null || weightKg < MIN_WEIGHT_KG || weightKg > MAX_WEIGHT_KG) {
            return ValidationResult(
                isValid = false,
                errorMessage = "Please enter a weight between ${MIN_WEIGHT_KG.toInt()} kg and ${MAX_WEIGHT_KG.toInt()} kg (${kgToLbs(MIN_WEIGHT_KG).roundToInt()}–${kgToLbs(MAX_WEIGHT_KG).roundToInt()} lbs)."
            )
        }
        if (heightCm == null || heightCm < MIN_HEIGHT_CM || heightCm > MAX_HEIGHT_CM) {
            return ValidationResult(
                isValid = false,
                errorMessage = "Please enter a height between ${MIN_HEIGHT_CM.toInt()} cm and ${MAX_HEIGHT_CM.toInt()} cm."
            )
        }

        val warning = if (age < 18) {
            "Because you are under 18, KaloTracker will not apply adult weight-loss or weight-gain deficits/surpluses and recommends consulting a pediatrician or registered dietitian."
        } else {
            null
        }
        return ValidationResult(isValid = true, warningMessage = warning)
    }

    fun validateTargetWeight(
        currentWeightKg: Double,
        targetWeightKg: Double?,
        heightCm: Double,
        goal: FitnessGoal,
        age: Int
    ): ValidationResult {
        if (targetWeightKg == null) {
            return if (goal == FitnessGoal.MAINTAIN_WEIGHT) {
                ValidationResult(isValid = true)
            } else {
                ValidationResult(
                    isValid = false,
                    errorMessage = "Please enter a target weight to continue."
                )
            }
        }

        if (targetWeightKg < MIN_WEIGHT_KG || targetWeightKg > MAX_WEIGHT_KG) {
            return ValidationResult(
                isValid = false,
                errorMessage = "Target weight must be between ${MIN_WEIGHT_KG.toInt()} kg and ${MAX_WEIGHT_KG.toInt()} kg."
            )
        }

        if (goal == FitnessGoal.LOSE_WEIGHT && targetWeightKg >= currentWeightKg) {
            return ValidationResult(
                isValid = false,
                errorMessage = "For a weight-loss goal, target weight should be lower than your current weight."
            )
        }

        if ((goal == FitnessGoal.GAIN_WEIGHT || goal == FitnessGoal.BUILD_MUSCLE) &&
            targetWeightKg <= currentWeightKg
        ) {
            return ValidationResult(
                isValid = false,
                errorMessage = "For a ${goal.label.lowercase()} goal, target weight should be higher than your current weight."
            )
        }

        val targetBmi = computeBmi(targetWeightKg, heightCm)
        val changeFraction = abs(targetWeightKg - currentWeightKg) / currentWeightKg.coerceAtLeast(1.0)

        val warning = when {
            age < 18 ->
                "For users under 18, weight-change goals require guidance from a healthcare professional."
            targetBmi < 17.5 ->
                "This target corresponds to an underweight BMI (${ "%.1f".format(targetBmi) }). Please consult a healthcare professional before pursuing an aggressive reduction."
            targetBmi > 35.0 && goal == FitnessGoal.GAIN_WEIGHT ->
                "This target corresponds to a high BMI (${ "%.1f".format(targetBmi) }). Consider discussing healthy mass goals with a professional."
            changeFraction > 0.30 ->
                "Your target represents a change over 30% of body weight. KaloTracker uses a conservative daily pace and recommends medical guidance for large transformations."
            else -> null
        }

        return ValidationResult(isValid = true, warningMessage = warning)
    }

    /**
     * Estimates BMR via Mifflin-St Jeor, calculates TDEE using the ActivityLevel multiplier
     * (without double-counting DailyLifestyle), and applies conservative goal adjustments with
     * minimum calorie floor and under-18 safeguards.
     */
    fun calculate(profile: OnboardingProfile): CalorieCalculationResult {
        val safeAge = profile.age.coerceIn(MIN_AGE, MAX_AGE)
        val safeWeightKg = profile.currentWeightKg.coerceIn(MIN_WEIGHT_KG, MAX_WEIGHT_KG)
        val safeHeightCm = profile.heightCm.coerceIn(MIN_HEIGHT_CM, MAX_HEIGHT_CM)

        // Mifflin-St Jeor Equation
        val baseBmr = (10.0 * safeWeightKg) + (6.25 * safeHeightCm) - (5.0 * safeAge)
        val sexOffset = if (profile.biologicalSex == BiologicalSex.MALE) 5.0 else -161.0
        val bmr = (baseBmr + sexOffset).roundToInt().coerceAtLeast(800)

        // TDEE = BMR * Activity Multiplier (lifestyle is used strictly for contextual guidance)
        val tdee = (bmr * profile.activityLevel.multiplier).roundToInt().coerceAtLeast(bmr)

        val isUnder18 = safeAge < 18
        val minAdultFloor = if (profile.biologicalSex == BiologicalSex.FEMALE) 1200 else 1500
        val minSafeFloor = if (isUnder18) 1400 else minAdultFloor

        val weightDiffKg = (profile.targetWeightKg ?: safeWeightKg) - safeWeightKg

        val rawTarget = if (isUnder18) {
            // Do not generate adult weight-loss or weight-gain deficits/surpluses for users under 18.
            tdee
        } else {
            when (profile.fitnessGoal) {
                FitnessGoal.LOSE_WEIGHT -> {
                    val conservativeDeficit = when {
                        abs(weightDiffKg) <= 3.0 -> 300
                        else -> 450
                    }
                    tdee - conservativeDeficit
                }
                FitnessGoal.MAINTAIN_WEIGHT -> tdee
                FitnessGoal.GAIN_WEIGHT -> tdee + 300
                FitnessGoal.BUILD_MUSCLE -> tdee + 200
            }
        }

        val finalTarget = rawTarget.coerceAtLeast(minSafeFloor).coerceAtMost(6000)
        val minimumFloorApplied = !isUnder18 && rawTarget < minSafeFloor
        val actualDelta = finalTarget - tdee

        val targetValidation = validateTargetWeight(
            currentWeightKg = safeWeightKg,
            targetWeightKg = profile.targetWeightKg,
            heightCm = safeHeightCm,
            goal = profile.fitnessGoal,
            age = safeAge
        )

        val explanation = buildString {
            append("Your resting energy (BMR) is estimated at %,d kcal/day using the Mifflin-St Jeor equation. ".format(bmr))
            append("Applying your ${profile.activityLevel.label.lowercase()} multiplier (×${profile.activityLevel.multiplier}) yields an estimated TDEE of %,d kcal/day. ".format(tdee))
            when {
                isUnder18 -> append("Because you are under 18, no adult calorie deficit or surplus was applied—your target reflects estimated maintenance needs for informational awareness only.")
                profile.fitnessGoal == FitnessGoal.MAINTAIN_WEIGHT -> append("To support weight maintenance, your daily target matches your estimated TDEE.")
                actualDelta < 0 -> append("A conservative ${abs(actualDelta)} kcal/day deficit was applied for steady weight loss.")
                actualDelta > 0 -> append("A controlled +$actualDelta kcal/day surplus was applied to support ${profile.fitnessGoal.label.lowercase()}.")
                else -> append("Safe minimum calorie safeguards kept your target at %,d kcal/day.".format(finalTarget))
            }
        }

        val contextRecommendation = when {
            isUnder18 ->
                "Growing bodies need consistent nourishment. Share your nutrition goals with a parent, guardian, pediatrician, or registered dietitian."
            profile.dailyLifestyle == DailyLifestyle.MOSTLY_SITTING &&
                (profile.workoutFrequency == WorkoutFrequency.RARELY || profile.workoutFrequency == WorkoutFrequency.ONE_TO_TWO) ->
                "Since your daily routine is mostly seated, adding short 10-minute walking breaks can boost energy without overtraining."
            profile.fitnessGoal == FitnessGoal.BUILD_MUSCLE || profile.eatingPreference == EatingPreference.HIGH_PROTEIN ->
                "With ${profile.workoutFrequency.label.lowercase()} training, spreading protein evenly across meals supports recovery and muscle retention."
            profile.dailyLifestyle == DailyLifestyle.PHYSICALLY_ACTIVE ->
                "Your physically active daily routine increases fluid and recovery needs—keep hydration steady alongside whole-food meals."
            else ->
                "Consistency matters more than perfection. Track your meals for 2 weeks and adjust gradually based on real progress."
        }

        return CalorieCalculationResult(
            bmr = bmr,
            tdee = tdee,
            recommendedCalories = finalTarget,
            calorieDelta = actualDelta,
            minSafeCalories = minSafeFloor,
            minimumFloorApplied = minimumFloorApplied,
            isUnder18Safeguard = isUnder18,
            unrealisticGoalWarning = targetValidation.warningMessage,
            explanationText = explanation,
            contextRecommendation = contextRecommendation
        )
    }
}
