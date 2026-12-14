package com.example.ui.recommendations

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.FilipinoFoodCategory
import com.example.domain.model.MealSlotRecommendation
import com.example.domain.model.MealType
import com.example.domain.model.NutritionFormatter
import com.example.domain.model.RecommendedDishItem
import com.example.domain.model.UserPreferences
import com.example.ui.components.KaloCard
import com.example.ui.components.KaloGlassIconButton
import com.example.ui.components.KaloGlassPillButton
import com.example.ui.components.KaloSearchBar
import com.example.ui.components.MacroChip
import com.example.ui.components.glassBorderBrush
import com.example.ui.components.mealTypeIcon
import com.example.ui.theme.LocalKaloColors
import com.example.viewmodel.RecommendationsUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecommendationsScreen(
    uiState: RecommendationsUiState,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSelectCategory: (FilipinoFoodCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onToggleFavoriteDish: (String) -> Unit,
    onOpenDishDetail: (foodId: String, defaultMealType: MealType?) -> Unit,
    onAskKaloAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("recommendations_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Header with Back Button, Title & Favorites Toggle (full-width subtitle below so narrow screens never truncate)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KaloGlassIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        size = 44.dp,
                        modifier = Modifier.testTag("recommendations_back_button")
                    )

                    Text(
                        text = stringResource(R.string.recommendations_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (uiState.favoritesOnly) MaterialTheme.colorScheme.primaryContainer else kaloColors.glassSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (uiState.favoritesOnly) MaterialTheme.colorScheme.primary else kaloColors.glassBorderTop.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onToggleFavoritesOnly)
                            .testTag("recommendations_favorites_filter_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.favoritesOnly) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Filter favorites",
                                tint = if (uiState.favoritesOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = uiState.favoriteCount.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (uiState.favoritesOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.recommendations_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Daily Calorie Overview + Active Goal Pill
        item {
            DailyBudgetOverviewCard(
                uiState = uiState,
                preferences = preferences,
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }

        // 2b. Ask Kalo AI Banner
        item {
            KaloGlassPillButton(
                text = "Ask Kalo AI for Swaps",
                icon = Icons.Outlined.AutoAwesome,
                onClick = onAskKaloAi,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("recommendations_ask_kalo_ai_button")
            )
        }

        // 3. Search Bar
        item {
            KaloSearchBar(
                query = uiState.searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Search Filipino dishes (Tinola, Bangus…)",
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .testTag("recommendations_search_bar")
            )
        }

        // 4. Recommended for Your Goal Carousel
        if (uiState.topRecommended.isNotEmpty() && uiState.searchQuery.isBlank() && !uiState.favoritesOnly) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.CenterVertically),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.recommendations_goal_section),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            modifier = Modifier.align(Alignment.CenterVertically),
                            shape = RoundedCornerShape(50),
                            color = kaloColors.glassSurfaceElevated,
                            border = BorderStroke(1.dp, glassBorderBrush())
                        ) {
                            Text(
                                text = uiState.goalLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(uiState.topRecommended, key = { "top_${it.dish.id}" }) { item ->
                            FeaturedRecommendationCard(
                                item = item,
                                preferences = preferences,
                                onToggleFavorite = { onToggleFavoriteDish(item.dish.id) },
                                onClick = { onOpenDishDetail(item.dish.id, null) }
                            )
                        }
                    }
                }
            }
        }

        // 5. Recommended Meals Today (Breakfast, Lunch, Dinner, Snacks)
        if (uiState.mealPlanSlots.isNotEmpty() && uiState.searchQuery.isBlank() && !uiState.favoritesOnly) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.recommendations_meals_section),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.mealPlanSlots.forEach { slot ->
                            MealSlotCard(
                                slot = slot,
                                preferences = preferences,
                                onClick = { onOpenDishDetail(slot.recommendation.dish.id, slot.mealType) }
                            )
                        }
                    }
                }
            }
        }

        // 6. Browse Filipino Dishes Section + Category Chips
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (uiState.favoritesOnly) "Saved Favorite Dishes" else stringResource(R.string.recommendations_browse_section),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${uiState.browseDishes.size} dishes",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilipinoFoodCategory.entries.forEach { category ->
                        val selected = uiState.selectedCategory == category
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) MaterialTheme.colorScheme.primary else kaloColors.glassSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else kaloColors.cardBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectCategory(category) }
                                .testTag("category_chip_${category.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.browseDishes.isEmpty()) {
            item {
                KaloCard(modifier = Modifier.widthIn(max = 680.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestaurantMenu,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (uiState.favoritesOnly) "No saved favorite dishes yet" else "No matching dishes found",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (uiState.favoritesOnly) {
                                "Tap the heart icon on any Lutong Bahay meal to bookmark your favorites."
                            } else {
                                "Try clearing your search or switching back to All Foods."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                if (uiState.favoritesOnly) onToggleFavoritesOnly()
                                onSelectCategory(FilipinoFoodCategory.ALL)
                                onSearchQueryChange("")
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, kaloColors.cardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("recommendations_reset_filters_button")
                        ) {
                            Text("Show All Dishes")
                        }
                    }
                }
            }
        } else {
            items(uiState.browseDishes, key = { "browse_${it.dish.id}" }) { item ->
                FilipinoDishBrowseCard(
                    item = item,
                    preferences = preferences,
                    onToggleFavorite = { onToggleFavoriteDish(item.dish.id) },
                    onClick = { onOpenDishDetail(item.dish.id, null) },
                    modifier = Modifier.widthIn(max = 680.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyBudgetOverviewCard(
    uiState: RecommendationsUiState,
    preferences: UserPreferences,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    val progress = (uiState.caloriesConsumed.toFloat() / uiState.dailyCalorieTarget.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    KaloCard(modifier = modifier.testTag("recommendations_calorie_overview_card")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Goal: ${uiState.goalLabel}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = kaloColors.glassSurfaceElevated,
                    border = BorderStroke(1.dp, glassBorderBrush())
                ) {
                    Text(
                        text = uiState.eatingPreference.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BudgetMetricColumn(
                    label = "Daily Target",
                    value = NutritionFormatter.formatEnergy(uiState.dailyCalorieTarget, preferences.energyUnit),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                BudgetMetricColumn(
                    label = "Consumed",
                    value = NutritionFormatter.formatEnergy(uiState.caloriesConsumed, preferences.energyUnit),
                    accent = kaloColors.warning,
                    modifier = Modifier.weight(1f)
                )
                BudgetMetricColumn(
                    label = "Remaining",
                    value = NutritionFormatter.formatEnergy(uiState.remainingCalories, preferences.energyUnit),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(kaloColors.ringTrack)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (uiState.caloriesConsumed > uiState.dailyCalorieTarget) kaloColors.warning
                            else MaterialTheme.colorScheme.primary
                        )
                )
            }
        }
    }
}

@Composable
private fun BudgetMetricColumn(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.LocalFireDepartment,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun FeaturedRecommendationCard(
    item: RecommendedDishItem,
    preferences: UserPreferences,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val kaloColors = LocalKaloColors.current
    val dish = item.dish

    Card(
        modifier = Modifier
            .width(276.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("featured_dish_card_${dish.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = kaloColors.glassSurface),
        border = BorderStroke(1.dp, glassBorderBrush())
    ) {
        Column {
            DishPhotoBox(
                imageResId = dish.imageResId,
                dishName = dish.name,
                fitBadge = item.fitBadge,
                isFavorite = item.isFavorite,
                onToggleFavorite = onToggleFavorite,
                favoriteTestTag = "featured_fav_${dish.id}",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            )

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dish.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = NutritionFormatter.formatEnergy(item.adjustedCalories, preferences.energyUnit),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = dish.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MacroChip("P", item.adjustedProtein, kaloColors.protein, preferences.weightUnit)
                    MacroChip("C", item.adjustedCarbs, kaloColors.carbs, preferences.weightUnit)
                    MacroChip("F", item.adjustedFat, kaloColors.fat, preferences.weightUnit)
                }

                Text(
                    text = if (item.suggestedServings != 1.0) {
                        "Suggested: ${formatServingsLabel(item.suggestedServings)} • ${dish.category.label}"
                    } else {
                        "${dish.servingLabel} • ${dish.category.label}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MealSlotCard(
    slot: MealSlotRecommendation,
    preferences: UserPreferences,
    onClick: () -> Unit
) {
    val kaloColors = LocalKaloColors.current
    val dish = slot.recommendation.dish

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("meal_slot_card_${slot.mealType.name.lowercase()}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = kaloColors.glassSurface),
        border = BorderStroke(1.dp, glassBorderBrush())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = dish.imageResId,
                placeholder = ColorPainter(kaloColors.secondarySurface),
                error = ColorPainter(kaloColors.secondarySurface),
                contentDescription = dish.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(14.dp))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = mealTypeIcon(slot.mealType),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = slot.mealType.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "• ${NutritionFormatter.formatEnergy(slot.recommendation.adjustedCalories, preferences.energyUnit)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = dish.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = slot.pairingNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FilipinoDishBrowseCard(
    item: RecommendedDishItem,
    preferences: UserPreferences,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    val dish = item.dish

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("browse_dish_card_${dish.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = kaloColors.glassSurface),
        border = BorderStroke(1.dp, glassBorderBrush())
    ) {
        Column {
            DishPhotoBox(
                imageResId = dish.imageResId,
                dishName = dish.name,
                fitBadge = item.fitBadge,
                isFavorite = item.isFavorite,
                onToggleFavorite = onToggleFavorite,
                favoriteTestTag = "browse_fav_${dish.id}",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            )

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dish.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${dish.category.label} • ${dish.servingLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = NutritionFormatter.formatEnergy(dish.calories, preferences.energyUnit),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Text(
                    text = dish.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MacroChip("P", dish.proteinGrams, kaloColors.protein, preferences.weightUnit)
                    MacroChip("C", dish.carbsGrams, kaloColors.carbs, preferences.weightUnit)
                    MacroChip("F", dish.fatGrams, kaloColors.fat, preferences.weightUnit)
                }

                Text(
                    text = item.goalReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DishPhotoBox(
    imageResId: Int,
    dishName: String,
    fitBadge: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    favoriteTestTag: String,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    Box(modifier = modifier) {
        AsyncImage(
            model = imageResId,
            placeholder = ColorPainter(kaloColors.secondarySurface),
            error = ColorPainter(kaloColors.secondarySurface),
            contentDescription = dishName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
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
                .padding(10.dp)
        ) {
            Text(
                text = fitBadge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.48f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
        ) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(favoriteTestTag)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove $dishName from favorites" else "Save $dishName to favorites",
                    tint = if (isFavorite) Color(0xFFFF6B81) else Color.White
                )
            }
        }
    }
}

internal fun formatServingsLabel(multiplier: Double): String {
    val clean = if (multiplier % 1.0 == 0.0) {
        multiplier.toInt().toString()
    } else {
        "%.2f".format(multiplier).trimEnd('0').trimEnd('.')
    }
    return "$clean serving${if (multiplier == 1.0) "" else "s"}"
}
