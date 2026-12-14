package com.example.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.CalorieGoalCalculator
import com.example.domain.model.EnergyUnit
import com.example.domain.model.NutritionFormatter
import com.example.domain.model.OnboardingProfile
import com.example.domain.model.ReminderSchedule
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPreferences
import com.example.domain.model.WeightUnit
import com.example.ui.components.KaloCard
import com.example.ui.components.KaloPrimaryButton
import com.example.ui.components.glassBorderBrush
import com.example.ui.theme.LocalKaloColors
import com.example.viewmodel.AuthUserProfile
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    authUser: AuthUserProfile?,
    onboardingProfile: OnboardingProfile?,
    onSaveProfile: (name: String, calorieGoal: Int) -> Unit,
    onEditPersonalGoals: () -> Unit,
    onUpdateMacros: (protein: Int, carbs: Int, fat: Int) -> Unit,
    onUpdateWeightUnit: (WeightUnit) -> Unit,
    onUpdateEnergyUnit: (EnergyUnit) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUpdateRemindersEnabled: (Boolean) -> Unit,
    onUpdateReminderSchedule: (ReminderSchedule) -> Unit,
    onUpdateProactiveInsightsEnabled: (Boolean) -> Unit,
    onClearAllMeals: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val kaloColors = LocalKaloColors.current

    var nameInput by remember(preferences.userName) { mutableStateOf(preferences.userName) }
    var calorieGoal by remember(preferences.dailyCalorieGoal) { mutableIntStateOf(preferences.dailyCalorieGoal) }
    var calorieText by remember(preferences.dailyCalorieGoal) { mutableStateOf(preferences.dailyCalorieGoal.toString()) }
    var showProfileSavedHint by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showClearedBanner by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var notificationPermissionDenied by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notificationPermissionDenied = false
            onUpdateRemindersEnabled(true)
        } else {
            notificationPermissionDenied = true
            onUpdateRemindersEnabled(false)
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear meal history?") },
            text = {
                Text("This permanently deletes all saved meals from your local Room database. Your calorie goal and preferences will remain.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllMeals()
                        showClearDialog = false
                        showClearedBanner = true
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Log out of KaloTracker?") },
            text = {
                Text("You will return to the sign-in screen. Your locally saved meals and preferences stay safe on this device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("settings_confirm_logout_button")
                ) {
                    Text(stringResource(R.string.action_log_out))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Screen Title
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Text(
                    text = "Profile & Goals",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Daily targets, reminders, appearance, and account settings",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Profile Header Card
        item {
            val effectiveName = authUser?.displayName?.ifBlank { preferences.userName } ?: preferences.userName
            val initials = effectiveName
                .trim()
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { "K" }

            KaloCard(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .testTag("settings_account_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier.size(56.dp)
                        ) {
                            if (!authUser?.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = authUser?.photoUrl,
                                    contentDescription = "Account avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = initials,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = effectiveName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (authUser != null && authUser.email.isNotBlank()) {
                                Text(
                                    text = authUser.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = kaloColors.secondarySurface,
                                border = BorderStroke(1.dp, kaloColors.cardBorder)
                            ) {
                                Text(
                                    text = "Goal: ${
                                        NutritionFormatter.formatEnergy(
                                            preferences.dailyCalorieGoal,
                                            preferences.energyUnit
                                        )
                                    }/day",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (authUser != null) {
                        OutlinedButton(
                            onClick = { showSignOutDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = kaloColors.glassSurfaceElevated,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            border = BorderStroke(1.dp, glassBorderBrush()),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_logout_button"),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_log_out),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2b. Personal Health & Fitness Plan Card
        item {
            KaloCard(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .testTag("settings_health_profile_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Personal Health & Fitness Plan",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (onboardingProfile != null && onboardingProfile.onboardingCompleted) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProfileStatPill(
                                label = "Goal",
                                value = onboardingProfile.fitnessGoal.label,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatPill(
                                label = "Activity",
                                value = onboardingProfile.activityLevel.label,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProfileStatPill(
                                label = "Current Weight",
                                value = CalorieGoalCalculator.formatWeight(
                                    onboardingProfile.currentWeightKg,
                                    onboardingProfile.weightInputUnit
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatPill(
                                label = "Target Weight",
                                value = CalorieGoalCalculator.formatWeight(
                                    onboardingProfile.targetWeightKg ?: onboardingProfile.currentWeightKg,
                                    onboardingProfile.weightInputUnit
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProfileStatPill(
                                label = "BMR / TDEE",
                                value = "%,d / %,d kcal".format(
                                    onboardingProfile.calculatedBmr,
                                    onboardingProfile.calculatedTdee
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatPill(
                                label = "Body Stats",
                                value = "${onboardingProfile.biologicalSex.label}, ${onboardingProfile.age}y · ${
                                    CalorieGoalCalculator.formatHeight(
                                        onboardingProfile.heightCm,
                                        onboardingProfile.heightInputUnit
                                    )
                                }",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Text(
                            text = "Complete your personalized interview to calculate your BMR, TDEE, and custom calorie goal.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = onEditPersonalGoals,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = kaloColors.glassSurfaceElevated,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        border = BorderStroke(1.dp, glassBorderBrush()),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_edit_onboarding_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Update Personal Info & Goals",
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // 3. Daily Nutrition Targets Card (Name, Calorie Target, Macro Split, Save CTA)
        item {
            KaloCard(modifier = Modifier.widthIn(max = 640.dp)) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TrackChanges,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Daily Nutrition Targets",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = {
                            nameInput = it
                            showProfileSavedHint = false
                        },
                        label = { Text("Display Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = kaloColors.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_name_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Calorie Goal",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = NutritionFormatter.formatEnergy(calorieGoal, preferences.energyUnit),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Slider(
                        value = calorieGoal.toFloat().coerceIn(1200f, 4000f),
                        onValueChange = { value ->
                            val rounded = (value / 50f).roundToInt() * 50
                            calorieGoal = rounded.coerceIn(1000, 4500)
                            calorieText = calorieGoal.toString()
                            showProfileSavedHint = false
                        },
                        valueRange = 1200f..4000f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = kaloColors.secondarySurface
                        )
                    )

                    OutlinedTextField(
                        value = calorieText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(5)
                            calorieText = digits
                            digits.toIntOrNull()?.let { parsed ->
                                if (parsed in 800..10000) calorieGoal = parsed
                            }
                            showProfileSavedHint = false
                        },
                        label = { Text("Exact Calorie Target (kcal)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = kaloColors.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_calorie_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    HorizontalDivider(color = kaloColors.cardBorder)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Macronutrient Split (${preferences.proteinRatioPercent}/${preferences.carbsRatioPercent}/${preferences.fatRatioPercent})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    val presets = listOf(
                        Triple("Balanced (25/45/30)", Triple(25, 45, 30), "balanced"),
                        Triple("High Protein (35/40/25)", Triple(35, 40, 25), "protein"),
                        Triple("Lower Carb (30/25/45)", Triple(30, 25, 45), "lowcarb"),
                        Triple("Endurance (20/55/25)", Triple(20, 55, 25), "endurance")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { (label, split, key) ->
                            val selected = preferences.proteinRatioPercent == split.first &&
                                preferences.carbsRatioPercent == split.second &&
                                preferences.fatRatioPercent == split.third
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateMacros(split.first, split.second, split.third)
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = kaloColors.secondarySurface,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = kaloColors.cardBorder,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("macro_preset_$key")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = kaloColors.secondarySurface,
                        border = BorderStroke(1.dp, kaloColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Daily gram targets: ${preferences.proteinGoalGrams}g Protein · ${preferences.carbsGoalGrams}g Carbs · ${preferences.fatGoalGrams}g Fat",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    KaloPrimaryButton(
                        text = if (showProfileSavedHint) "Daily Target Saved" else "Save Daily Target",
                        icon = if (showProfileSavedHint) Icons.Outlined.Check else null,
                        onClick = {
                            val finalGoal = calorieText.toIntOrNull()?.coerceIn(800, 10000) ?: calorieGoal
                            calorieGoal = finalGoal
                            calorieText = finalGoal.toString()
                            onSaveProfile(nameInput, finalGoal)
                            showProfileSavedHint = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_save_profile_button")
                    )
                }
            }
        }

        // 4. Appearance / Theme Mode Card
        item {
            KaloCard(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .testTag("settings_appearance_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.appearance_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = stringResource(R.string.appearance_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    ThemeOptionRow(
                        icon = Icons.Outlined.LightMode,
                        title = stringResource(R.string.theme_light_title),
                        subtitle = stringResource(R.string.theme_light_subtitle),
                        selected = preferences.themeMode == ThemeMode.LIGHT,
                        onClick = { onUpdateThemeMode(ThemeMode.LIGHT) },
                        testTag = "theme_option_light"
                    )
                    ThemeOptionRow(
                        icon = Icons.Outlined.DarkMode,
                        title = stringResource(R.string.theme_dark_title),
                        subtitle = stringResource(R.string.theme_dark_subtitle),
                        selected = preferences.themeMode == ThemeMode.DARK,
                        onClick = { onUpdateThemeMode(ThemeMode.DARK) },
                        testTag = "theme_option_dark"
                    )
                    ThemeOptionRow(
                        icon = Icons.Outlined.BrightnessAuto,
                        title = stringResource(R.string.theme_system_title),
                        subtitle = stringResource(R.string.theme_system_subtitle),
                        selected = preferences.themeMode == ThemeMode.SYSTEM,
                        onClick = { onUpdateThemeMode(ThemeMode.SYSTEM) },
                        testTag = "theme_option_system"
                    )
                }
            }
        }

        // 5. Preferences Card (Reminders + Measurement Units)
        item {
            KaloCard(modifier = Modifier.widthIn(max = 640.dp)) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Preferences & Reminders",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = kaloColors.secondarySurface,
                        border = BorderStroke(1.dp, kaloColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Meal Logging Reminders",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (preferences.remindersEnabled) {
                                        "Active · ${preferences.reminderSchedule.detail}"
                                    } else {
                                        "Receive gentle reminders to scan or log meals"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.remindersEnabled,
                                onCheckedChange = { enable ->
                                    if (!enable) {
                                        notificationPermissionDenied = false
                                        onUpdateRemindersEnabled(false)
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            notificationPermissionDenied = false
                                            onUpdateRemindersEnabled(true)
                                        } else {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    } else {
                                        notificationPermissionDenied = false
                                        onUpdateRemindersEnabled(true)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    uncheckedBorderColor = kaloColors.cardBorder
                                ),
                                modifier = Modifier.testTag("settings_reminders_switch")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = kaloColors.secondarySurface,
                        border = BorderStroke(1.dp, kaloColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.kalo_ai_proactive_toggle_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.kalo_ai_proactive_toggle_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.proactiveInsightsEnabled,
                                onCheckedChange = onUpdateProactiveInsightsEnabled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    uncheckedBorderColor = kaloColors.cardBorder
                                ),
                                modifier = Modifier.testTag("settings_proactive_insights_switch")
                            )
                        }
                    }

                    AnimatedVisibility(visible = notificationPermissionDenied) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Allow notifications in system settings to receive meal reminders.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        )
                                        context.startActivity(intent)
                                    }
                                ) {
                                    Text("Settings")
                                }
                            }
                        }
                    }

                    Text(
                        text = "Reminder Schedule",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReminderSchedule.entries.forEach { schedule ->
                            val selected = preferences.reminderSchedule == schedule
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateReminderSchedule(schedule) },
                                label = { Text(schedule.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = kaloColors.secondarySurface,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = kaloColors.cardBorder,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("reminder_schedule_${schedule.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = kaloColors.cardBorder)

                    Text(
                        text = "Energy Display",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EnergyUnit.entries.forEach { unit ->
                            val selected = preferences.energyUnit == unit
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateEnergyUnit(unit) },
                                label = { Text(unit.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = kaloColors.secondarySurface,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = kaloColors.cardBorder,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("unit_energy_${unit.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Macro & Weight Display",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeightUnit.entries.forEach { unit ->
                            val selected = preferences.weightUnit == unit
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateWeightUnit(unit) },
                                label = { Text(unit.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = kaloColors.secondarySurface,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = kaloColors.cardBorder,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("unit_weight_${unit.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // 6. Data Management Card
        item {
            KaloCard(modifier = Modifier.widthIn(max = 640.dp)) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Data Management",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "All meals and preferences are stored locally on your device using Room SQLite and DataStore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (showClearedBanner) {
                        Text(
                            text = "All meal records have been cleared.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = kaloColors.glassSurfaceElevated,
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_clear_meals_button"),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Clear All Meal History",
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // 7. About KaloTracker Card
        item {
            KaloCard(
                modifier = Modifier.widthIn(max = 640.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "About KaloTracker",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = "Version 1.0 · Track smarter. Eat mindfully.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = stringResource(R.string.ai_disclaimer_full),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val kaloColors = LocalKaloColors.current
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else kaloColors.cardBorder
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    } else {
        kaloColors.secondarySurface
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else kaloColors.glassSurfaceElevated,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary,
                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun ProfileStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = kaloColors.secondarySurface,
        border = BorderStroke(1.dp, kaloColors.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
