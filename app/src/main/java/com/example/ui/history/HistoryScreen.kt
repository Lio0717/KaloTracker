package com.example.ui.history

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.KaloDate
import com.example.domain.model.MealRecord
import com.example.domain.model.MealType
import com.example.domain.model.NutritionFormatter
import com.example.domain.model.UserPreferences
import com.example.ui.components.EmptyMealsCard
import com.example.ui.components.KaloCard
import com.example.ui.components.KaloGlassIconButton
import com.example.ui.components.KaloSearchBar
import com.example.ui.components.MacroChip
import com.example.ui.components.MealEntryCard
import com.example.ui.components.glassBorderBrush
import com.example.ui.components.mealTypeIcon
import com.example.ui.theme.LocalKaloColors
import com.example.viewmodel.HistoryStats
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    selectedDate: KaloDate,
    meals: List<MealRecord>,
    loggedEpochDays: Set<Long>,
    historyStats: HistoryStats,
    searchQuery: String,
    preferences: UserPreferences,
    onSelectDate: (KaloDate) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onEditMeal: (Long) -> Unit,
    onDeleteMeal: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    var showDatePicker by remember { mutableStateOf(false) }
    var mealPendingDelete by remember { mutableStateOf<MealRecord?>(null) }

    val today = KaloDate.today()
    val isSearching = searchQuery.isNotBlank()
    val totalCalories = meals.sumOf { it.totalCalories }
    val totalProtein = meals.sumOf { it.totalProtein }
    val totalCarbs = meals.sumOf { it.totalCarbs }
    val totalFat = meals.sumOf { it.totalFat }

    val weekDays = remember(selectedDate) {
        (-3..3).map { offset -> selectedDate.plusDays(offset) }
    }

    if (showDatePicker) {
        val initialMillis = selectedDate.toUtcStartOfDayMillis()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onSelectDate(KaloDate.fromUtcMillis(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    mealPendingDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { mealPendingDelete = null },
            title = { Text("Delete meal?") },
            text = {
                Text("Remove this ${pending.mealType.label.lowercase()} entry from your meal history?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMeal(pending.id)
                        mealPendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { mealPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Header & Calendar Picker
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
                        text = "Meal History",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Review daily totals, streaks, and logged meals",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedDate != today && !isSearching) {
                        TextButton(onClick = { onSelectDate(today) }) {
                            Text(
                                text = "Today",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    KaloGlassIconButton(
                        icon = Icons.Outlined.CalendarMonth,
                        contentDescription = "Pick date",
                        onClick = { showDatePicker = true },
                        size = 44.dp,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("history_calendar_button")
                    )
                }
            }
        }

        // 2. Weekly Analytics Metric Cards (7-Day Average & Current Streak)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HistoryStatCard(
                    icon = Icons.Outlined.ShowChart,
                    label = "7-Day Average",
                    value = NutritionFormatter.formatEnergy(
                        historyStats.sevenDayAverageCalories,
                        preferences.energyUnit
                    ),
                    subtitle = if (historyStats.sevenDayAverageCalories > 0) "per logged day" else "no recent logs",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("history_avg_card")
                )
                HistoryStatCard(
                    icon = Icons.Outlined.LocalFireDepartment,
                    label = "Current Streak",
                    value = "${historyStats.currentStreakDays} day${if (historyStats.currentStreakDays == 1) "" else "s"}",
                    subtitle = if (historyStats.currentStreakDays > 0) "consecutive logging" else "log today to start",
                    accentColor = kaloColors.warning,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("history_streak_card")
                )
            }
        }

        // 3. Search Bar
        item {
            KaloSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Search logged meals or foods...",
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .testTag("history_search_bar")
            )
        }

        // 4. Weekly Calendar Strip
        if (!isSearching) {
            item {
                KaloCard(modifier = Modifier.widthIn(max = 640.dp)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onSelectDate(selectedDate.minusDays(1)) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("history_prev_day_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous day",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Text(
                                text = when (selectedDate) {
                                    today -> "Today · ${selectedDate.format("MMM d, yyyy")}"
                                    today.minusDays(1) -> "Yesterday · ${selectedDate.format("MMM d, yyyy")}"
                                    else -> selectedDate.format("EEE, MMM d, yyyy")
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            IconButton(
                                onClick = { onSelectDate(selectedDate.plusDays(1)) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("history_next_day_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next day",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weekDays.forEach { day ->
                                val isSelected = day == selectedDate
                                val hasMeals = loggedEpochDays.contains(day.toEpochDay())
                                val pillBrush = if (isSelected) {
                                    if (kaloColors.isDark) {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0x8A31473A),
                                                Color(0x991C2A22)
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
                                        .clip(RoundedCornerShape(22.dp))
                                        .then(
                                            if (isSelected) {
                                                Modifier
                                                    .background(brush = pillBrush, shape = RoundedCornerShape(22.dp))
                                                    .border(
                                                        width = 1.dp,
                                                        brush = glassBorderBrush(
                                                            topAlpha = if (kaloColors.isDark) 0.62f else 0.95f,
                                                            bottomAlpha = if (kaloColors.isDark) 0.16f else 0.28f
                                                        ),
                                                        shape = RoundedCornerShape(22.dp)
                                                    )
                                            } else {
                                                Modifier.background(kaloColors.glassSurface.copy(alpha = 0.45f))
                                            }
                                        )
                                        .clickable { onSelectDate(day) }
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = day.shortDayOfWeek(Locale.getDefault()),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.onBackground
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = day.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) MaterialTheme.colorScheme.onBackground
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    hasMeals && isSelected -> MaterialTheme.colorScheme.primary
                                                    isSelected -> MaterialTheme.colorScheme.onBackground
                                                    hasMeals -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Daily / Search Summary Card
        item {
            val goal = preferences.dailyCalorieGoal.coerceAtLeast(1)
            val ratio = (totalCalories.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
            val pct = ((totalCalories.toFloat() / goal.toFloat()) * 100).toInt().coerceAtLeast(0)
            val isOverGoal = !isSearching && totalCalories > goal

            KaloCard(modifier = Modifier.widthIn(max = 640.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isSearching) "Matching Meals (${meals.size})" else "Daily Summary",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = NutritionFormatter.formatEnergy(totalCalories, preferences.energyUnit),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isOverGoal) kaloColors.warning else MaterialTheme.colorScheme.primary
                            )
                            if (!isSearching) {
                                Text(
                                    text = "Target: ${
                                        NutritionFormatter.formatEnergy(
                                            preferences.dailyCalorieGoal,
                                            preferences.energyUnit
                                        )
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!isSearching) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = kaloColors.glassSurfaceElevated,
                                border = BorderStroke(1.dp, glassBorderBrush())
                            ) {
                                Text(
                                    text = "$pct% of target",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isOverGoal) kaloColors.warning else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (!isSearching) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(kaloColors.ringTrack)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isOverGoal) kaloColors.warning else MaterialTheme.colorScheme.primary)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MacroChip("P", totalProtein, kaloColors.protein, preferences.weightUnit)
                        MacroChip("C", totalCarbs, kaloColors.carbs, preferences.weightUnit)
                        MacroChip("F", totalFat, kaloColors.fat, preferences.weightUnit)
                    }
                }
            }
        }

        // 6. Meal History List
        if (meals.isEmpty()) {
            item {
                EmptyMealsCard(
                    title = if (isSearching) "No matching meals" else "No meals recorded",
                    subtitle = if (isSearching) {
                        "Try another food name or clear your search query."
                    } else {
                        "No meals were saved for this date. Scan a meal or choose another day above."
                    },
                    modifier = Modifier.widthIn(max = 640.dp)
                )
            }
        } else if (isSearching) {
            val groupedByDay = meals.groupBy { it.dateEpochDay }.toSortedMap(compareByDescending { it })
            groupedByDay.forEach { (epochDay, dayMeals) ->
                val dayDate = KaloDate.fromEpochDay(epochDay)
                val dayLabel = when (dayDate) {
                    today -> "Today · ${dayDate.format("MMM d, yyyy")}"
                    today.minusDays(1) -> "Yesterday · ${dayDate.format("MMM d, yyyy")}"
                    else -> dayDate.format("EEE, MMM d, yyyy")
                }
                val dayKcal = dayMeals.sumOf { it.totalCalories }

                item(key = "search_day_$epochDay") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = NutritionFormatter.formatEnergy(dayKcal, preferences.energyUnit),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                items(dayMeals, key = { it.id }) { meal ->
                    MealEntryCard(
                        meal = meal,
                        energyUnit = preferences.energyUnit,
                        weightUnit = preferences.weightUnit,
                        onClick = { onEditMeal(meal.id) },
                        onDelete = { mealPendingDelete = meal },
                        modifier = Modifier.widthIn(max = 640.dp)
                    )
                }
            }
        } else {
            MealType.entries.forEach { category ->
                val categoryMeals = meals.filter { it.mealType == category }
                if (categoryMeals.isNotEmpty()) {
                    val categoryKcal = categoryMeals.sumOf { it.totalCalories }
                    item(key = "header_${category.name}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = mealTypeIcon(category),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Text(
                                text = NutritionFormatter.formatEnergy(categoryKcal, preferences.energyUnit),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    items(categoryMeals, key = { it.id }) { meal ->
                        MealEntryCard(
                            meal = meal,
                            energyUnit = preferences.energyUnit,
                            weightUnit = preferences.weightUnit,
                            onClick = { onEditMeal(meal.id) },
                            onDelete = { mealPendingDelete = meal },
                            modifier = Modifier.widthIn(max = 640.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryStatCard(
    icon: ImageVector,
    label: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    KaloCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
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
