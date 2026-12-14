package com.example.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibleForward
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ActivityLevel
import com.example.domain.model.CalorieCalculationResult
import com.example.domain.model.CalorieGoalCalculator
import com.example.domain.model.DailyLifestyle
import com.example.domain.model.EatingPreference
import com.example.domain.model.OnboardingProfile
import com.example.domain.model.WorkoutFrequency
import com.example.ui.components.KaloCard
import com.example.ui.theme.LocalKaloColors
import kotlin.math.roundToInt

@Composable
fun OnboardingStepHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun OnboardingOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    trailingBadge: String? = null,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    } else {
        kaloColors.glassSurface
    }
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else kaloColors.cardBorder

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else kaloColors.glassSurfaceElevated,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!trailingBadge.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = kaloColors.glassSurfaceElevated,
                            border = BorderStroke(1.dp, kaloColors.cardBorder)
                        ) {
                            Text(
                                text = trailingBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun OnboardingSegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = kaloColors.secondarySurface,
        border = BorderStroke(1.dp, kaloColors.cardBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(index) }
                        .testTag("${testTagPrefix}_$index")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingBanner(
    message: String,
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    val bgColor = if (isError) MaterialTheme.colorScheme.errorContainer else kaloColors.warning.copy(alpha = 0.14f)
    val borderColor = if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else kaloColors.warning.copy(alpha = 0.45f)
    val iconTint = if (isError) MaterialTheme.colorScheme.error else kaloColors.warning
    val textColor = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = textColor
            )
        }
    }
}

// Step 5: Activity Level
@Composable
fun OnboardingActivityStep(
    selected: ActivityLevel,
    onSelect: (ActivityLevel) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OnboardingStepHeader(
            title = "How active are you throughout the day?",
            subtitle = "This determines your activity multiplier when estimating daily calorie burn (TDEE)."
        )
        Spacer(modifier = Modifier.height(4.dp))
        ActivityLevel.entries.forEach { level ->
            val icon = when (level) {
                ActivityLevel.SEDENTARY -> Icons.Outlined.Weekend
                ActivityLevel.LIGHTLY_ACTIVE -> Icons.Outlined.DirectionsWalk
                ActivityLevel.MODERATELY_ACTIVE -> Icons.Outlined.DirectionsRun
                ActivityLevel.VERY_ACTIVE -> Icons.Outlined.FitnessCenter
                ActivityLevel.EXTREMELY_ACTIVE -> Icons.Outlined.Bolt
            }
            OnboardingOptionCard(
                title = level.label,
                subtitle = level.description,
                icon = icon,
                trailingBadge = "×${level.multiplier}",
                selected = selected == level,
                onClick = { onSelect(level) },
                testTag = "onboarding_activity_${level.name.lowercase()}"
            )
        }
    }
}

// Step 6: Workout Frequency
@Composable
fun OnboardingWorkoutStep(
    selected: WorkoutFrequency,
    onSelect: (WorkoutFrequency) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OnboardingStepHeader(
            title = "How often do you exercise?",
            subtitle = "Helps tailor recovery and nutrition recommendations to your training rhythm."
        )
        Spacer(modifier = Modifier.height(4.dp))
        WorkoutFrequency.entries.forEach { freq ->
            val icon = when (freq) {
                WorkoutFrequency.RARELY -> Icons.Outlined.SelfImprovement
                WorkoutFrequency.ONE_TO_TWO -> Icons.Outlined.CalendarToday
                WorkoutFrequency.THREE_TO_FOUR -> Icons.Outlined.Speed
                WorkoutFrequency.FIVE_TO_SIX -> Icons.Outlined.FitnessCenter
                WorkoutFrequency.EVERY_DAY -> Icons.Outlined.LocalFireDepartment
            }
            OnboardingOptionCard(
                title = freq.label,
                subtitle = freq.detail,
                icon = icon,
                selected = selected == freq,
                onClick = { onSelect(freq) },
                testTag = "onboarding_workout_${freq.name.lowercase()}"
            )
        }
    }
}

// Step 7: Eating Preferences
@Composable
fun OnboardingEatingStep(
    selected: EatingPreference,
    onSelect: (EatingPreference) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OnboardingStepHeader(
            title = "Do you follow a specific eating preference?",
            subtitle = "We'll align your default protein, carb, and fat targets—or you can skip this step."
        )
        Spacer(modifier = Modifier.height(4.dp))
        EatingPreference.entries.forEach { pref ->
            val icon = when (pref) {
                EatingPreference.NONE -> Icons.Outlined.RestaurantMenu
                EatingPreference.BALANCED -> Icons.Outlined.TrackChanges
                EatingPreference.HIGH_PROTEIN -> Icons.Outlined.Bolt
                EatingPreference.LOW_CARB -> Icons.Outlined.Speed
                EatingPreference.VEGETARIAN -> Icons.Outlined.Spa
                EatingPreference.VEGAN -> Icons.Outlined.Eco
            }
            val macroBadge = "${pref.proteinPercent}P / ${pref.carbsPercent}C / ${pref.fatPercent}F"
            OnboardingOptionCard(
                title = pref.label,
                subtitle = pref.detail,
                icon = icon,
                trailingBadge = macroBadge,
                selected = selected == pref,
                onClick = { onSelect(pref) },
                testTag = "onboarding_eating_${pref.name.lowercase()}"
            )
        }
    }
}

// Step 8: Daily Lifestyle
@Composable
fun OnboardingLifestyleStep(
    selected: DailyLifestyle,
    onSelect: (DailyLifestyle) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OnboardingStepHeader(
            title = "What best describes your daily routine?",
            subtitle = "Used as lifestyle context for coaching guidance without double-counting your activity multiplier."
        )
        Spacer(modifier = Modifier.height(4.dp))
        DailyLifestyle.entries.forEach { lifestyle ->
            val icon = when (lifestyle) {
                DailyLifestyle.MOSTLY_SITTING -> Icons.Outlined.Chair
                DailyLifestyle.MIX_SITTING_STANDING -> Icons.Outlined.SwapVert
                DailyLifestyle.MOSTLY_STANDING -> Icons.Outlined.WorkOutline
                DailyLifestyle.PHYSICALLY_ACTIVE -> Icons.Outlined.AccessibleForward
            }
            OnboardingOptionCard(
                title = lifestyle.label,
                subtitle = lifestyle.detail,
                icon = icon,
                selected = selected == lifestyle,
                onClick = { onSelect(lifestyle) },
                testTag = "onboarding_lifestyle_${lifestyle.name.lowercase()}"
            )
        }
    }
}

// Step 9: Personalized Calorie Goal Summary
@Composable
fun OnboardingSummaryStep(
    profile: OnboardingProfile,
    calculation: CalorieCalculationResult
) {
    val kaloColors = LocalKaloColors.current
    val proteinGrams = ((calculation.recommendedCalories * (profile.eatingPreference.proteinPercent / 100.0)) / 4.0)
        .roundToInt().coerceAtLeast(1)
    val carbsGrams = ((calculation.recommendedCalories * (profile.eatingPreference.carbsPercent / 100.0)) / 4.0)
        .roundToInt().coerceAtLeast(1)
    val fatGrams = ((calculation.recommendedCalories * (profile.eatingPreference.fatPercent / 100.0)) / 9.0)
        .roundToInt().coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OnboardingStepHeader(
            title = "Your personalized daily plan",
            subtitle = "Built from your measurements, lifestyle, and fitness goal."
        )

        // Hero Calorie Target Card
        KaloCard(
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            modifier = Modifier.testTag("onboarding_summary_hero_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = profile.fitnessGoal.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Text(
                    text = "Recommended Daily Calorie Intake",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "%,d".format(calculation.recommendedCalories),
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("onboarding_summary_calories")
                    )
                    Text(
                        text = "kcal / day",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                HorizontalDivider(color = kaloColors.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MacroPreviewColumn("Protein", "${proteinGrams}g", kaloColors.protein)
                    MacroPreviewColumn("Carbs", "${carbsGrams}g", kaloColors.carbs)
                    MacroPreviewColumn("Fat", "${fatGrams}g", kaloColors.fat)
                }
            }
        }

        // Key Metrics Grid (2x2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryMetricCard(
                label = "Current Weight",
                value = CalorieGoalCalculator.formatWeight(profile.currentWeightKg, profile.weightInputUnit),
                modifier = Modifier.weight(1f)
            )
            SummaryMetricCard(
                label = "Target Weight",
                value = profile.targetWeightKg?.let {
                    CalorieGoalCalculator.formatWeight(it, profile.weightInputUnit)
                } ?: CalorieGoalCalculator.formatWeight(profile.currentWeightKg, profile.weightInputUnit),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryMetricCard(
                label = "Estimated TDEE",
                value = "%,d kcal".format(calculation.tdee),
                modifier = Modifier.weight(1f)
            )
            SummaryMetricCard(
                label = "Resting BMR",
                value = "%,d kcal".format(calculation.bmr),
                modifier = Modifier.weight(1f)
            )
        }

        // Safety & Special Case Advisories
        if (calculation.isUnder18Safeguard) {
            OnboardingBanner(
                message = "Youth safeguard applied: KaloTracker does not calculate weight-loss or weight-gain deficits/surpluses for users under 18. Your target reflects estimated maintenance needs only—please consult a healthcare professional or registered dietitian.",
                isError = false
            )
        } else if (calculation.minimumFloorApplied) {
            OnboardingBanner(
                message = "Safe minimum floor applied: Your daily target was kept at %,d kcal/day to avoid an overly restrictive calorie deficit.".format(
                    calculation.minSafeCalories
                ),
                isError = false
            )
        }

        if (!calculation.unrealisticGoalWarning.isNullOrBlank()) {
            OnboardingBanner(
                message = calculation.unrealisticGoalWarning,
                isError = false
            )
        }

        // How it was calculated Card
        KaloCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "How your calorie target was determined",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = calculation.explanationText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = kaloColors.secondarySurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = calculation.contextRecommendation,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    text = "For informational and educational tracking only—not a medical prescription.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MacroPreviewColumn(
    label: String,
    value: String,
    accentColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = kaloColors.secondarySurface,
        border = BorderStroke(1.dp, kaloColors.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
