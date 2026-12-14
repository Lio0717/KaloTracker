package com.example.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Grass
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.EnergyUnit
import com.example.domain.model.KaloDate
import com.example.domain.model.MealRecord
import com.example.domain.model.MealSlotRecommendation
import com.example.domain.model.MealType
import com.example.domain.model.NutritionFormatter
import com.example.domain.model.NutritionTotals
import com.example.domain.model.ProactiveInsight
import com.example.domain.model.RecommendedDishItem
import com.example.domain.model.UserPreferences
import com.example.ui.components.CalorieProgressRing
import com.example.ui.components.CompactMacroIconStat
import com.example.ui.components.KaloCard
import com.example.ui.components.KaloGlassIconButton
import com.example.ui.components.KaloGlassPillButton
import com.example.ui.components.KaloPrimaryButton
import com.example.ui.components.MacroGlassTile
import com.example.ui.components.MealEntryCard
import com.example.ui.components.glassBorderBrush
import com.example.ui.theme.LocalKaloColors
import com.example.viewmodel.RecommendationsUiState
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@Composable
fun DashboardScreen(
    preferences: UserPreferences,
    selectedDate: KaloDate,
    loggedEpochDays: Set<Long>,
    todayTotals: NutritionTotals,
    todayMeals: List<MealRecord>,
    recommendationsState: RecommendationsUiState,
    proactiveInsight: ProactiveInsight?,
    onSelectDate: (KaloDate) -> Unit,
    onProfileClick: () -> Unit,
    onMealClick: (Long) -> Unit,
    onScanFoodClick: () -> Unit,
    onManualEntryClick: (MealType) -> Unit,
    onQuickLogDish: (RecommendedDishItem, MealType) -> Unit,
    onViewHistoryClick: () -> Unit,
    onExploreRecommendationsClick: () -> Unit,
    onRecommendedDishClick: (String) -> Unit,
    onOpenKaloAi: (initialPrompt: String?) -> Unit,
    onDismissInsight: (String) -> Unit,
    onSaveCalorieGoal: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    val greeting = when (KaloDate.currentHourOfDay()) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
    val today = remember { KaloDate.today() }
    val weekDates = remember(today) { buildCurrentWeekDates(today) }
    var showTargetDetails by rememberSaveable { mutableStateOf(false) }

    val safeGoal = preferences.dailyCalorieGoal.coerceAtLeast(1)
    val deltaCalories = safeGoal - todayTotals.calories
    val isOverGoal = deltaCalories < 0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Header: Greeting + Circular Frosted Glass Profile Button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$greeting, ${preferences.userName}!",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val dateSummary = if (selectedDate == today) {
                        "Today · ${todayMeals.size} logged"
                    } else {
                        "${selectedDate.format("EEE, MMM d", Locale.getDefault())} · ${todayMeals.size} logged"
                    }
                    Text(
                        text = dateSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                KaloGlassIconButton(
                    icon = Icons.Outlined.Person,
                    contentDescription = stringResource(R.string.nav_profile),
                    onClick = onProfileClick,
                    size = 46.dp,
                    modifier = Modifier.testTag("dashboard_profile_button")
                )
            }
        }

        // 2. Interactive Weekly Calendar Strip (Sun..Sat with frosted glass selected capsule)
        item {
            WeeklyCalendarStrip(
                weekDates = weekDates,
                selectedDate = selectedDate,
                today = today,
                loggedEpochDays = loggedEpochDays,
                onSelectDate = onSelectDate,
                modifier = Modifier.widthIn(max = 640.dp)
            )
        }

        // 3. Hero Calorie Section: Planned | Glowing Ring (Consumed) | Left
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(vertical = 4.dp)
                    .testTag("dashboard_calorie_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showTargetDetails = !showTargetDetails }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = NutritionFormatter.formatEnergy(
                            kcal = safeGoal,
                            unit = preferences.energyUnit,
                            includeUnit = false
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Planned",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                CalorieProgressRing(
                    consumedKcal = todayTotals.calories,
                    goalKcal = safeGoal,
                    energyUnit = preferences.energyUnit,
                    ringSize = 184.dp
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = NutritionFormatter.formatEnergy(
                            kcal = abs(deltaCalories),
                            unit = preferences.energyUnit,
                            includeUnit = false
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isOverGoal) kaloColors.warning else MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isOverGoal) "Over" else "Left",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOverGoal) kaloColors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4. 3-Column Macronutrient Glass Tiles (Carbs, Fat, Protein)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MacroGlassTile(
                    label = "Carbs",
                    icon = Icons.Outlined.Grass,
                    currentGrams = todayTotals.carbs,
                    goalGrams = preferences.carbsGoalGrams,
                    accentColor = kaloColors.carbs,
                    weightUnit = preferences.weightUnit,
                    modifier = Modifier.weight(1f)
                )
                MacroGlassTile(
                    label = "Fat",
                    icon = Icons.Outlined.WaterDrop,
                    currentGrams = todayTotals.fat,
                    goalGrams = preferences.fatGoalGrams,
                    accentColor = kaloColors.fat,
                    weightUnit = preferences.weightUnit,
                    modifier = Modifier.weight(1f)
                )
                MacroGlassTile(
                    label = "Protein",
                    icon = Icons.Outlined.FitnessCenter,
                    currentGrams = todayTotals.protein,
                    goalGrams = preferences.proteinGoalGrams,
                    accentColor = kaloColors.protein,
                    weightUnit = preferences.weightUnit,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. Full-Width Frosted Glass Pill CTA ("Learn More" -> Expands Daily Target & Macro Breakdown)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KaloGlassPillButton(
                    text = if (showTargetDetails) "Hide Goal Details" else "Learn More",
                    onClick = { showTargetDetails = !showTargetDetails },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_learn_more_button")
                )

                AnimatedVisibility(
                    visible = showTargetDetails,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DailyCalorieTargetCard(
                            preferences = preferences,
                            onSaveGoal = onSaveCalorieGoal
                        )
                    }
                }
            }
        }

        // 6. Proactive Kalo AI Nutrition Insight Banner (when active)
        if (proactiveInsight != null) {
            item(key = "proactive_insight_${proactiveInsight.dismissKey}") {
                ProactiveInsightBanner(
                    insight = proactiveInsight,
                    onAskKaloAi = { onOpenKaloAi(proactiveInsight.suggestedPrompt) },
                    onDismiss = { onDismissInsight(proactiveInsight.dismissKey) },
                    modifier = Modifier.widthIn(max = 640.dp)
                )
            }
        }

        // 7. Coming Up / Today's Meals Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (todayMeals.isEmpty()) "Coming Up" else if (selectedDate == today) "Today's Meals" else "Logged Meals",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = onViewHistoryClick,
                    modifier = Modifier.testTag("dashboard_view_history_button")
                ) {
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (todayMeals.isEmpty()) {
            val nextSuggestion = selectNextMealSlotSuggestion(recommendationsState.mealPlanSlots)
            if (nextSuggestion != null) {
                item(key = "coming_up_${nextSuggestion.recommendation.dish.id}") {
                    ComingUpDishCard(
                        slot = nextSuggestion,
                        preferences = preferences,
                        onCardClick = { onRecommendedDishClick(nextSuggestion.recommendation.dish.id) },
                        onQuickLog = {
                            onQuickLogDish(nextSuggestion.recommendation, nextSuggestion.mealType)
                        },
                        modifier = Modifier.widthIn(max = 640.dp)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MealType.entries.forEach { category ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = kaloColors.glassSurface,
                            border = BorderStroke(1.dp, glassBorderBrush()),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onManualEntryClick(category) }
                                .testTag("add_${category.name.lowercase()}_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = "+ ${category.label}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        } else {
            items(todayMeals, key = { it.id }) { meal ->
                MealEntryCard(
                    meal = meal,
                    energyUnit = preferences.energyUnit,
                    weightUnit = preferences.weightUnit,
                    onClick = { onMealClick(meal.id) },
                    modifier = Modifier.widthIn(max = 640.dp)
                )
            }
        }

        // 8. Quick Actions (Centered Glass & Primary Pill Buttons)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KaloPrimaryButton(
                    text = stringResource(R.string.action_scan_food),
                    icon = Icons.Outlined.CameraAlt,
                    onClick = onScanFoodClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_scan_food_button")
                )

                KaloGlassPillButton(
                    text = stringResource(R.string.action_add_food),
                    icon = Icons.Outlined.Add,
                    onClick = { onManualEntryClick(MealType.defaultForCurrentTime()) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_manual_add_button")
                )
            }
        }

        // 9. Kalo AI Personal Nutrition Assistant Glass Card
        item {
            KaloAiDashboardCard(
                onOpenKaloAi = { onOpenKaloAi(null) },
                modifier = Modifier.widthIn(max = 640.dp)
            )
        }

        // 10. Personalized Filipino Lutong Bahay Food Recommendations Preview
        item {
            LutongBahayDashboardSection(
                recommendationsState = recommendationsState,
                preferences = preferences,
                onExploreAll = onExploreRecommendationsClick,
                onDishClick = onRecommendedDishClick,
                modifier = Modifier.widthIn(max = 640.dp)
            )
        }
    }
}

@Composable
private fun WeeklyCalendarStrip(
    weekDates: List<KaloDate>,
    selectedDate: KaloDate,
    today: KaloDate,
    loggedEpochDays: Set<Long>,
    onSelectDate: (KaloDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        weekDates.forEach { date ->
            val isSelected = date == selectedDate
            val isToday = date == today
            val hasMeals = loggedEpochDays.contains(date.toEpochDay())
            val weekdayLabel = date.shortDayOfWeek(Locale.ENGLISH)

            val pillBrush = if (isSelected) {
                if (kaloColors.isDark) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x52FFFFFF),
                            Color(0x1CFFFFFF),
                            Color(0x3DFFFFFF)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xF2FFFFFF),
                            Color(0xD9DCF1E5)
                        )
                    )
                }
            } else {
                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(24.dp))
                    .then(
                        if (isSelected) {
                            Modifier
                                .background(brush = pillBrush, shape = RoundedCornerShape(24.dp))
                                .border(
                                    width = 1.dp,
                                    brush = glassBorderBrush(
                                        topAlpha = if (kaloColors.isDark) 0.62f else 0.95f,
                                        bottomAlpha = if (kaloColors.isDark) 0.16f else 0.28f
                                    ),
                                    shape = RoundedCornerShape(24.dp)
                                )
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelectDate(date) }
                    .padding(vertical = 10.dp)
                    .testTag("dashboard_day_${date.toEpochDay()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = weekdayLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.onBackground
                        isToday -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.onBackground
                        isToday -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSelected -> MaterialTheme.colorScheme.onBackground
                                hasMeals -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                else -> Color.Transparent
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun ComingUpDishCard(
    slot: MealSlotRecommendation,
    preferences: UserPreferences,
    onCardClick: () -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    val item = slot.recommendation
    val dish = item.dish

    KaloCard(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onCardClick)
            .testTag("dashboard_coming_up_card"),
        containerColor = kaloColors.glassSurface,
        cornerRadius = 22.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = dish.imageResId,
                placeholder = ColorPainter(kaloColors.secondarySurface),
                error = ColorPainter(kaloColors.secondarySurface),
                contentDescription = dish.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .border(1.dp, glassBorderBrush(), CircleShape)
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${NutritionFormatter.formatEnergy(item.adjustedCalories, preferences.energyUnit)} · ${slot.mealType.label} pick",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dish.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactMacroIconStat(
                        icon = Icons.Outlined.Grass,
                        value = NutritionFormatter.formatMacroGrams(item.adjustedCarbs, preferences.weightUnit).replace(" ", "")
                    )
                    CompactMacroIconStat(
                        icon = Icons.Outlined.WaterDrop,
                        value = NutritionFormatter.formatMacroGrams(item.adjustedFat, preferences.weightUnit).replace(" ", "")
                    )
                    CompactMacroIconStat(
                        icon = Icons.Outlined.FitnessCenter,
                        value = NutritionFormatter.formatMacroGrams(item.adjustedProtein, preferences.weightUnit).replace(" ", "")
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            KaloGlassIconButton(
                icon = Icons.Outlined.Check,
                contentDescription = "Quick log ${dish.name}",
                onClick = onQuickLog,
                size = 44.dp,
                modifier = Modifier.testTag("dashboard_coming_up_quick_log")
            )
        }
    }
}

@Composable
private fun DailyCalorieTargetCard(
    preferences: UserPreferences,
    onSaveGoal: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    val currentGoal = preferences.dailyCalorieGoal
    var draftGoal by remember(currentGoal) { mutableIntStateOf(currentGoal) }
    var goalText by remember(currentGoal) { mutableStateOf(currentGoal.toString()) }
    var savedFeedback by remember { mutableStateOf(false) }

    val previewGoal = goalText.toIntOrNull()?.coerceIn(800, 10000) ?: draftGoal
    val previewPrefs = remember(previewGoal, preferences) {
        preferences.copy(dailyCalorieGoal = previewGoal)
    }

    KaloCard(modifier = modifier.testTag("dashboard_goal_card")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.TrackChanges,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily Calorie Target",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Active goal: ${NutritionFormatter.formatEnergy(currentGoal, preferences.energyUnit)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GoalMacroSummaryPill(
                    label = "Carbs",
                    value = NutritionFormatter.formatMacroGrams(previewPrefs.carbsGoalGrams.toDouble(), preferences.weightUnit).replace(" ", ""),
                    accent = kaloColors.carbs,
                    modifier = Modifier.weight(1f)
                )
                GoalMacroSummaryPill(
                    label = "Fat",
                    value = NutritionFormatter.formatMacroGrams(previewPrefs.fatGoalGrams.toDouble(), preferences.weightUnit).replace(" ", ""),
                    accent = kaloColors.fat,
                    modifier = Modifier.weight(1f)
                )
                GoalMacroSummaryPill(
                    label = "Protein",
                    value = NutritionFormatter.formatMacroGrams(previewPrefs.proteinGoalGrams.toDouble(), preferences.weightUnit).replace(" ", ""),
                    accent = kaloColors.protein,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = kaloColors.glassSurfaceElevated,
                    border = BorderStroke(1.dp, glassBorderBrush()),
                    modifier = Modifier.size(52.dp)
                ) {
                    IconButton(
                        onClick = {
                            val updated = (draftGoal - 100).coerceIn(800, 10000)
                            draftGoal = updated
                            goalText = updated.toString()
                            savedFeedback = false
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("dashboard_goal_minus_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Remove,
                            contentDescription = "Decrease calorie goal",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                OutlinedTextField(
                    value = goalText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(5)
                        goalText = digits
                        digits.toIntOrNull()?.let { parsed ->
                            if (parsed in 800..10000) draftGoal = parsed
                        }
                        savedFeedback = false
                    },
                    suffix = {
                        Text(
                            text = "kcal",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = kaloColors.glassBorderTop.copy(alpha = 0.35f),
                        focusedContainerColor = kaloColors.glassSurfaceElevated,
                        unfocusedContainerColor = kaloColors.glassSurfaceElevated
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_goal_input")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = kaloColors.glassSurfaceElevated,
                    border = BorderStroke(1.dp, glassBorderBrush()),
                    modifier = Modifier.size(52.dp)
                ) {
                    IconButton(
                        onClick = {
                            val updated = (draftGoal + 100).coerceIn(800, 10000)
                            draftGoal = updated
                            goalText = updated.toString()
                            savedFeedback = false
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("dashboard_goal_plus_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Increase calorie goal",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            KaloPrimaryButton(
                text = if (savedFeedback) "Goal Saved" else "Save Daily Goal",
                icon = if (savedFeedback) Icons.Outlined.Check else null,
                onClick = {
                    val finalGoal = goalText.toIntOrNull()?.coerceIn(800, 10000) ?: draftGoal
                    draftGoal = finalGoal
                    goalText = finalGoal.toString()
                    onSaveGoal(finalGoal)
                    savedFeedback = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_save_goal_button")
            )
        }
    }
}

@Composable
private fun GoalMacroSummaryPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = kaloColors.glassSurfaceElevated,
        border = BorderStroke(1.dp, glassBorderBrush())
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun LutongBahayDashboardSection(
    recommendationsState: RecommendationsUiState,
    preferences: UserPreferences,
    onExploreAll: () -> Unit,
    onDishClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val previewDishes = recommendationsState.topRecommended.take(4)

    KaloCard(modifier = modifier.testTag("dashboard_recommendations_card")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.RestaurantMenu,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Filipino Food Recommendations",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Lutong Bahay picks for ${recommendationsState.goalLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                TextButton(
                    onClick = onExploreAll,
                    modifier = Modifier.testTag("dashboard_explore_recommendations_button")
                ) {
                    Text(
                        text = "Explore",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (previewDishes.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(previewDishes, key = { "dash_rec_${it.dish.id}" }) { item ->
                        DashboardRecommendedMiniCard(
                            item = item,
                            preferences = preferences,
                            onClick = { onDishClick(item.dish.id) }
                        )
                    }
                }
            }

            KaloGlassPillButton(
                text = "Browse All Lutong Bahay Meals",
                onClick = onExploreAll,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_browse_filipino_meals_button")
            )
        }
    }
}

@Composable
private fun DashboardRecommendedMiniCard(
    item: RecommendedDishItem,
    preferences: UserPreferences,
    onClick: () -> Unit
) {
    val kaloColors = LocalKaloColors.current
    val dish = item.dish

    Card(
        modifier = Modifier
            .width(196.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("dashboard_rec_dish_${dish.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = kaloColors.secondarySurface),
        border = BorderStroke(1.dp, glassBorderBrush())
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            ) {
                AsyncImage(
                    model = dish.imageResId,
                    placeholder = ColorPainter(kaloColors.secondarySurface),
                    error = ColorPainter(kaloColors.secondarySurface),
                    contentDescription = dish.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = item.fitBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = dish.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = NutritionFormatter.formatEnergy(item.adjustedCalories, preferences.energyUnit),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "P ${item.adjustedProtein.toInt()}g",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun KaloAiDashboardCard(
    onOpenKaloAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    KaloCard(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenKaloAi)
            .testTag("dashboard_kalo_ai_card"),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Psychology,
                        contentDescription = stringResource(R.string.kalo_ai_title),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.kalo_ai_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.kalo_ai_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = LocalKaloColors.current.glassSurfaceElevated,
                border = BorderStroke(1.dp, glassBorderBrush())
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Chat",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProactiveInsightBanner(
    insight: ProactiveInsight,
    onAskKaloAi: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    KaloCard(
        modifier = modifier.testTag("dashboard_proactive_insight_card"),
        containerColor = kaloColors.glassSurfaceElevated,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = insight.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("dashboard_insight_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Dismiss insight",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = insight.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onAskKaloAi,
                    modifier = Modifier.testTag("dashboard_insight_cta_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ask Kalo AI",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

private fun buildCurrentWeekDates(today: KaloDate): List<KaloDate> {
    val cal = Calendar.getInstance().apply {
        clear()
        set(today.year, today.month - 1, today.dayOfMonth, 12, 0, 0)
    }
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Calendar.SUNDAY = 1
    val offsetFromSunday = dayOfWeek - Calendar.SUNDAY
    val sunday = today.minusDays(offsetFromSunday)
    return (0..6).map { sunday.plusDays(it) }
}

private fun selectNextMealSlotSuggestion(slots: List<MealSlotRecommendation>): MealSlotRecommendation? {
    if (slots.isEmpty()) return null
    val targetSlot = when (KaloDate.currentHourOfDay()) {
        in 4..10 -> MealType.BREAKFAST
        in 11..15 -> MealType.LUNCH
        in 16..20 -> MealType.DINNER
        else -> MealType.SNACKS
    }
    return slots.firstOrNull { it.mealType == targetSlot } ?: slots.first()
}
