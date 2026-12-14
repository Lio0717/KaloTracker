package com.example.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Female
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Male
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.ActivityLevel
import com.example.domain.model.BiologicalSex
import com.example.domain.model.CalorieGoalCalculator
import com.example.domain.model.DailyLifestyle
import com.example.domain.model.EatingPreference
import com.example.domain.model.FitnessGoal
import com.example.domain.model.HeightInputUnit
import com.example.domain.model.WeightInputUnit
import com.example.domain.model.WorkoutFrequency
import androidx.compose.ui.graphics.Color
import com.example.ui.components.KaloCard
import com.example.ui.components.KaloGlassBackground
import com.example.ui.components.KaloGlassIconButton
import com.example.ui.components.KaloPrimaryButton
import com.example.ui.components.glassBorderBrush
import com.example.ui.theme.LocalKaloColors
import com.example.viewmodel.OnboardingInterviewState
import kotlin.math.abs

@Composable
fun OnboardingScreen(
    state: OnboardingInterviewState,
    onBack: () -> Unit,
    onSignOutRequested: () -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    onSelectSex: (BiologicalSex) -> Unit,
    onAgeInputChange: (String) -> Unit,
    onStepAge: (Int) -> Unit,
    onSelectWeightUnit: (WeightInputUnit) -> Unit,
    onWeightInputChange: (String) -> Unit,
    onSelectHeightUnit: (HeightInputUnit) -> Unit,
    onHeightCmChange: (String) -> Unit,
    onHeightFtInChange: (String, String) -> Unit,
    onSelectFitnessGoal: (FitnessGoal) -> Unit,
    onTargetWeightInputChange: (String) -> Unit,
    onStepTargetWeight: (Double) -> Unit,
    onSelectActivityLevel: (ActivityLevel) -> Unit,
    onSelectWorkoutFrequency: (WorkoutFrequency) -> Unit,
    onSelectEatingPreference: (EatingPreference) -> Unit,
    onSelectDailyLifestyle: (DailyLifestyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    val totalSteps = OnboardingInterviewState.TOTAL_STEPS
    val step = state.currentStep.coerceIn(1, totalSteps)
    val canSkip = step == 7 || (step == 4 && state.draft.fitnessGoal == FitnessGoal.MAINTAIN_WEIGHT)

    val animatedProgress by animateFloatAsState(
        targetValue = step.toFloat() / totalSteps.toFloat(),
        animationSpec = tween(durationMillis = 280),
        label = "onboarding_progress"
    )

    BackHandler(enabled = step > 1 || state.isEditingExisting) {
        onBack()
    }

    KaloGlassBackground(modifier = modifier) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (step > 1 || state.isEditingExisting) {
                            KaloGlassIconButton(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                onClick = onBack,
                                size = 42.dp,
                                modifier = Modifier.testTag("onboarding_back_button")
                            )
                        } else {
                            TextButton(
                                onClick = onSignOutRequested,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("onboarding_switch_account_button")
                            ) {
                                Text(
                                    text = "Switch Account",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = kaloColors.glassSurface,
                            border = BorderStroke(1.dp, glassBorderBrush())
                        ) {
                            Text(
                                text = "Step $step of $totalSteps",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                    .testTag("onboarding_step_badge")
                            )
                        }

                        if (canSkip) {
                            TextButton(
                                onClick = onSkip,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("onboarding_skip_button")
                            ) {
                                Text(
                                    text = "Skip",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(64.dp))
                        }
                    }

                    // Smooth Progress Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(kaloColors.ringTrack)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = kaloColors.navBarGlass,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = kaloColors.glassBorderTop.copy(alpha = 0.22f), thickness = 1.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val ctaText = when {
                            step == 1 -> "Get Started"
                            step == totalSteps && state.isEditingExisting -> "Save Updated Plan"
                            step == totalSteps -> "Start Tracking"
                            else -> "Continue"
                        }
                        KaloPrimaryButton(
                            text = ctaText,
                            icon = if (step == totalSteps) Icons.Outlined.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                            onClick = if (step == totalSteps) onFinish else onContinue,
                            isLoading = state.isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                                .testTag("onboarding_primary_cta")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState >= initialState
                    val slideIn = slideInHorizontally(animationSpec = tween(250)) { width ->
                        if (forward) width / 3 else -width / 3
                    } + fadeIn(animationSpec = tween(220))
                    val slideOut = slideOutHorizontally(animationSpec = tween(250)) { width ->
                        if (forward) -width / 3 else width / 3
                    } + fadeOut(animationSpec = tween(180))
                    slideIn togetherWith slideOut
                },
                label = "onboarding_step_content",
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
            ) { activeStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!state.errorMessage.isNullOrBlank()) {
                        OnboardingBanner(message = state.errorMessage, isError = true)
                    } else if (!state.warningMessage.isNullOrBlank() && activeStep != 9) {
                        OnboardingBanner(message = state.warningMessage, isError = false)
                    }

                    when (activeStep) {
                        1 -> OnboardingWelcomeStep(userName = state.draft.displayName)
                        2 -> OnboardingBasicInfoStep(
                            state = state,
                            onSelectSex = onSelectSex,
                            onAgeInputChange = onAgeInputChange,
                            onStepAge = onStepAge,
                            onSelectWeightUnit = onSelectWeightUnit,
                            onWeightInputChange = onWeightInputChange,
                            onSelectHeightUnit = onSelectHeightUnit,
                            onHeightCmChange = onHeightCmChange,
                            onHeightFtInChange = onHeightFtInChange
                        )
                        3 -> OnboardingGoalStep(
                            selectedGoal = state.draft.fitnessGoal,
                            age = state.draft.age,
                            onSelectGoal = onSelectFitnessGoal
                        )
                        4 -> OnboardingTargetWeightStep(
                            state = state,
                            onTargetWeightInputChange = onTargetWeightInputChange,
                            onStepTargetWeight = onStepTargetWeight
                        )
                        5 -> OnboardingActivityStep(
                            selected = state.draft.activityLevel,
                            onSelect = onSelectActivityLevel
                        )
                        6 -> OnboardingWorkoutStep(
                            selected = state.draft.workoutFrequency,
                            onSelect = onSelectWorkoutFrequency
                        )
                        7 -> OnboardingEatingStep(
                            selected = state.draft.eatingPreference,
                            onSelect = onSelectEatingPreference
                        )
                        8 -> OnboardingLifestyleStep(
                            selected = state.draft.dailyLifestyle,
                            onSelect = onSelectDailyLifestyle
                        )
                        9 -> OnboardingSummaryStep(
                            profile = state.draft,
                            calculation = state.calculation
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
    }
}

// Step 1: Welcome Screen
@Composable
private fun OnboardingWelcomeStep(userName: String) {
    val kaloColors = LocalKaloColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 4.dp,
            modifier = Modifier.size(82.dp)
        ) {
            AsyncImage(
                model = R.drawable.kalotracker_icon_clean,
                placeholder = ColorPainter(MaterialTheme.colorScheme.primaryContainer),
                error = ColorPainter(MaterialTheme.colorScheme.primaryContainer),
                contentDescription = "KaloTracker",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, kaloColors.cardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Takes about 2 minutes",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Text(
            text = "Welcome, $userName!",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Let's personalize your journey!",
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Text(
            text = "KaloTracker helps you track daily calories, understand meal nutrition with Gemini AI, and stay consistent. Answer a few quick questions so we can tailor a science-backed daily calorie target for you.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        KaloCard {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                WelcomeChecklistItem(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Science-backed calorie calculation",
                    subtitle = "Uses the Mifflin-St Jeor equation and your activity profile"
                )
                WelcomeChecklistItem(
                    icon = Icons.Outlined.TrackChanges,
                    title = "Tailored to your goal & eating style",
                    subtitle = "Supports weight loss, maintenance, weight gain, or muscle building"
                )
                WelcomeChecklistItem(
                    icon = Icons.Outlined.Shield,
                    title = "Safe, adjustable & private",
                    subtitle = "Saved to your account on-device and editable anytime in Profile"
                )
            }
        }
    }
}

@Composable
private fun WelcomeChecklistItem(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val kaloColors = LocalKaloColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = kaloColors.secondarySurface,
            border = BorderStroke(1.dp, kaloColors.cardBorder),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Step 2: Basic Information
@Composable
private fun OnboardingBasicInfoStep(
    state: OnboardingInterviewState,
    onSelectSex: (BiologicalSex) -> Unit,
    onAgeInputChange: (String) -> Unit,
    onStepAge: (Int) -> Unit,
    onSelectWeightUnit: (WeightInputUnit) -> Unit,
    onWeightInputChange: (String) -> Unit,
    onSelectHeightUnit: (HeightInputUnit) -> Unit,
    onHeightCmChange: (String) -> Unit,
    onHeightFtInChange: (String, String) -> Unit
) {
    val kaloColors = LocalKaloColors.current
    val draft = state.draft

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OnboardingStepHeader(
            title = "Tell us about yourself",
            subtitle = "We use your biological sex, age, weight, and height to estimate your resting energy needs."
        )

        // Biological Sex
        KaloCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Biological Sex",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BiologicalSex.entries.forEach { sex ->
                        val selected = draft.biologicalSex == sex
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else kaloColors.secondarySurface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else kaloColors.cardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectSex(sex) }
                                .testTag("onboarding_sex_${sex.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (sex == BiologicalSex.MALE) Icons.Outlined.Male else Icons.Outlined.Female,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = sex.label,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Age
        KaloCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "How old are you?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StepperIconButton(
                        icon = Icons.Outlined.Remove,
                        contentDescription = "Decrease age",
                        onClick = { onStepAge(-1) },
                        testTag = "onboarding_age_minus"
                    )
                    OutlinedTextField(
                        value = state.ageInput,
                        onValueChange = onAgeInputChange,
                        suffix = { Text("yrs") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = kaloColors.cardBorder
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_age_input")
                    )
                    StepperIconButton(
                        icon = Icons.Outlined.Add,
                        contentDescription = "Increase age",
                        onClick = { onStepAge(1) },
                        testTag = "onboarding_age_plus"
                    )
                }
            }
        }

        // Current Weight
        KaloCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Current Weight",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OnboardingSegmentedToggle(
                        options = listOf("kg", "lbs"),
                        selectedIndex = if (draft.weightInputUnit == WeightInputUnit.KG) 0 else 1,
                        onSelect = { index ->
                            onSelectWeightUnit(if (index == 0) WeightInputUnit.KG else WeightInputUnit.LBS)
                        },
                        testTagPrefix = "onboarding_weight_unit",
                        modifier = Modifier.width(140.dp)
                    )
                }

                OutlinedTextField(
                    value = state.weightInput,
                    onValueChange = onWeightInputChange,
                    label = { Text("Weight (${draft.weightInputUnit.symbol})") },
                    suffix = { Text(draft.weightInputUnit.symbol) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = kaloColors.cardBorder
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_weight_input")
                )
            }
        }

        // Height
        KaloCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Height",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OnboardingSegmentedToggle(
                        options = listOf("cm", "ft / in"),
                        selectedIndex = if (draft.heightInputUnit == HeightInputUnit.CM) 0 else 1,
                        onSelect = { index ->
                            onSelectHeightUnit(if (index == 0) HeightInputUnit.CM else HeightInputUnit.FT_IN)
                        },
                        testTagPrefix = "onboarding_height_unit",
                        modifier = Modifier.width(156.dp)
                    )
                }

                if (draft.heightInputUnit == HeightInputUnit.CM) {
                    OutlinedTextField(
                        value = state.heightCmInput,
                        onValueChange = onHeightCmChange,
                        label = { Text("Height (cm)") },
                        suffix = { Text("cm") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = kaloColors.cardBorder
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_height_cm_input")
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = state.heightFtInput,
                            onValueChange = { ft -> onHeightFtInChange(ft, state.heightInInput) },
                            label = { Text("Feet") },
                            suffix = { Text("ft") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = kaloColors.cardBorder
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_height_ft_input")
                        )
                        OutlinedTextField(
                            value = state.heightInInput,
                            onValueChange = { inches -> onHeightFtInChange(state.heightFtInput, inches) },
                            label = { Text("Inches") },
                            suffix = { Text("in") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = kaloColors.cardBorder
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_height_in_input")
                        )
                    }
                }
            }
        }
    }
}

// Step 3: Main Fitness Goal
@Composable
private fun OnboardingGoalStep(
    selectedGoal: FitnessGoal,
    age: Int,
    onSelectGoal: (FitnessGoal) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OnboardingStepHeader(
            title = "What is your main goal?",
            subtitle = "Choose one primary fitness objective to calibrate your calorie target."
        )

        if (age < 18) {
            OnboardingBanner(
                message = "Note: For users under 18, KaloTracker provides informational maintenance guidance rather than adult weight-loss or weight-gain calorie targets.",
                isError = false
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        FitnessGoal.entries.forEach { goal ->
            val icon = when (goal) {
                FitnessGoal.LOSE_WEIGHT -> Icons.Outlined.TrendingDown
                FitnessGoal.MAINTAIN_WEIGHT -> Icons.Outlined.Balance
                FitnessGoal.GAIN_WEIGHT -> Icons.Outlined.TrendingUp
                FitnessGoal.BUILD_MUSCLE -> Icons.Outlined.FitnessCenter
            }
            OnboardingOptionCard(
                title = goal.label,
                subtitle = goal.description,
                icon = icon,
                selected = selectedGoal == goal,
                onClick = { onSelectGoal(goal) },
                testTag = "onboarding_goal_${goal.name.lowercase()}"
            )
        }
    }
}

// Step 4: Target Weight
@Composable
private fun OnboardingTargetWeightStep(
    state: OnboardingInterviewState,
    onTargetWeightInputChange: (String) -> Unit,
    onStepTargetWeight: (Double) -> Unit
) {
    val kaloColors = LocalKaloColors.current
    val draft = state.draft
    val unit = draft.weightInputUnit
    val isMaintenance = draft.fitnessGoal == FitnessGoal.MAINTAIN_WEIGHT

    val currentKg = draft.currentWeightKg
    val targetKg = draft.targetWeightKg ?: currentKg
    val diffKg = targetKg - currentKg
    val diffInDisplayUnit = when (unit) {
        WeightInputUnit.KG -> diffKg
        WeightInputUnit.LBS -> CalorieGoalCalculator.kgToLbs(diffKg)
    }

    val diffLabel = when {
        abs(diffKg) < 0.2 -> "Same as current weight (Maintain)"
        diffKg < 0 -> "%.1f %s to lose".format(abs(diffInDisplayUnit), unit.symbol)
        else -> "+%.1f %s to gain".format(diffInDisplayUnit, unit.symbol)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OnboardingStepHeader(
            title = "What is your target weight?",
            subtitle = if (isMaintenance) {
                "Optional for weight maintenance—you can skip or keep your current weight as your anchor."
            } else {
                "Set a realistic goal weight so we can plan a steady, healthy pace."
            }
        )

        // Current Weight Reference Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = kaloColors.secondarySurface,
            border = BorderStroke(1.dp, kaloColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your Current Weight",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = CalorieGoalCalculator.formatWeight(currentKg, unit),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Target Weight Input & Stepper Card
        KaloCard {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Target Weight (${unit.symbol})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StepperIconButton(
                        icon = Icons.Outlined.Remove,
                        contentDescription = "Decrease target weight",
                        onClick = { onStepTargetWeight(-1.0) },
                        testTag = "onboarding_target_weight_minus"
                    )
                    OutlinedTextField(
                        value = state.targetWeightInput,
                        onValueChange = onTargetWeightInputChange,
                        suffix = { Text(unit.symbol) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = kaloColors.cardBorder
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_target_weight_input")
                    )
                    StepperIconButton(
                        icon = Icons.Outlined.Add,
                        contentDescription = "Increase target weight",
                        onClick = { onStepTargetWeight(1.0) },
                        testTag = "onboarding_target_weight_plus"
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, kaloColors.cardBorder)
                ) {
                    Text(
                        text = diffLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .testTag("onboarding_target_diff_badge")
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    val kaloColors = LocalKaloColors.current
    Surface(
        shape = CircleShape,
        color = kaloColors.secondarySurface,
        border = BorderStroke(1.dp, kaloColors.cardBorder)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
