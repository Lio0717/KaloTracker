package com.example.ui.result

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.FoodItemDraft
import com.example.domain.model.MealType
import com.example.domain.model.NutritionFormatter
import com.example.domain.model.UserPreferences
import com.example.ui.components.KaloGlassIconButton
import com.example.ui.components.KaloPrimaryButton
import com.example.ui.components.glassBorderBrush
import com.example.ui.theme.LocalKaloColors
import com.example.viewmodel.MealDraftState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(
    draft: MealDraftState,
    preferences: UserPreferences,
    onMealTypeChange: (MealType) -> Unit,
    onUpdateItem: (FoodItemDraft) -> Unit,
    onScaleItem: (Long, Double) -> Unit,
    onAddItem: () -> Unit,
    onRemoveItem: (Long) -> Unit,
    onSaveMeal: () -> Unit,
    onBack: () -> Unit
) {
    val kaloColors = LocalKaloColors.current
    val isEditingExisting = draft.editingMealId != 0L

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditingExisting) "Edit Meal" else "Nutrition Analysis",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    KaloGlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        size = 42.dp,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .testTag("result_back_button")
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        bottomBar = {
            Surface(
                color = kaloColors.navBarGlass,
                shadowElevation = 0.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    KaloPrimaryButton(
                        text = if (draft.isSaving) {
                            "Saving..."
                        } else if (isEditingExisting) {
                            "Update Meal"
                        } else {
                            stringResource(R.string.action_save_meal)
                        },
                        icon = Icons.Outlined.Check,
                        enabled = draft.items.isNotEmpty(),
                        isLoading = draft.isSaving,
                        onClick = onSaveMeal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .testTag("save_meal_button")
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!draft.imageUri.isNullOrBlank()) {
                item {
                    AsyncImage(
                        model = draft.imageUri,
                        contentDescription = "Analyzed food photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .height(190.dp)
                            .clip(RoundedCornerShape(22.dp))
                    )
                }
            }

            // Total Nutrition Summary Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("result_total_summary_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = kaloColors.glassSurface),
                    border = BorderStroke(1.dp, glassBorderBrush())
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Estimated Meal Total",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = NutritionFormatter.formatEnergy(
                                        draft.totalCalories,
                                        preferences.energyUnit
                                    ),
                                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${draft.items.size} item${if (draft.items.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TotalMacroBox(
                                label = "Protein",
                                value = NutritionFormatter.formatMacroGrams(draft.totalProtein, preferences.weightUnit),
                                color = kaloColors.protein,
                                modifier = Modifier.weight(1f)
                            )
                            TotalMacroBox(
                                label = "Carbs",
                                value = NutritionFormatter.formatMacroGrams(draft.totalCarbs, preferences.weightUnit),
                                color = kaloColors.carbs,
                                modifier = Modifier.weight(1f)
                            )
                            TotalMacroBox(
                                label = "Fat",
                                value = NutritionFormatter.formatMacroGrams(draft.totalFat, preferences.weightUnit),
                                color = kaloColors.fat,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MealType.entries.forEach { mealType ->
                                FilterChip(
                                    selected = draft.mealType == mealType,
                                    onClick = { onMealTypeChange(mealType) },
                                    label = { Text(mealType.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Identified & Editable Food Items
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Identified Food Items",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Tap any value to adjust serving or macros",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            itemsIndexed(draft.items, key = { _, item -> item.localId }) { index, item ->
                EditableFoodItemCard(
                    index = index,
                    item = item,
                    canRemove = draft.items.size > 1,
                    onUpdate = onUpdateItem,
                    onScale = { factor -> onScaleItem(item.localId, factor) },
                    onRemove = { onRemoveItem(item.localId) },
                    modifier = Modifier.widthIn(max = 640.dp)
                )
            }

            item {
                OutlinedButton(
                    onClick = onAddItem,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .height(48.dp)
                        .testTag("add_food_item_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Add Another Food Item")
                }
            }

            // AI Assumptions & Confidence Note
            if (draft.assumptions.isNotEmpty() || draft.confidenceNote.isNotBlank()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .testTag("result_assumptions_card"),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        )
                    ) {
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
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (draft.isAiGenerated) "AI Assumptions & Confidence" else "Meal Note",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            draft.assumptions.forEach { assumption ->
                                Text(
                                    text = "• $assumption",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            if (draft.confidenceNote.isNotBlank()) {
                                Text(
                                    text = draft.confidenceNote,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun TotalMacroBox(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = color.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EditableFoodItemCard(
    index: Int,
    item: FoodItemDraft,
    canRemove: Boolean,
    onUpdate: (FoodItemDraft) -> Unit,
    onScale: (Double) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current

    // Local text states keyed to item.localId + scaleRevision so typing decimals works smoothly
    // while portion scaling buttons immediately refresh all fields.
    var nameText by remember(item.localId) { mutableStateOf(item.name) }
    var servingText by remember(item.localId, item.scaleRevision) {
        mutableStateOf(item.servingGrams.toInt().toString())
    }
    var caloriesText by remember(item.localId, item.scaleRevision) {
        mutableStateOf(item.calories.toString())
    }
    var proteinText by remember(item.localId, item.scaleRevision) {
        mutableStateOf(formatDecimalInput(item.protein))
    }
    var carbsText by remember(item.localId, item.scaleRevision) {
        mutableStateOf(formatDecimalInput(item.carbs))
    }
    var fatText by remember(item.localId, item.scaleRevision) {
        mutableStateOf(formatDecimalInput(item.fat))
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("editable_food_item_$index"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, kaloColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Item #${index + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (canRemove) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("remove_food_item_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove food item",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = nameText,
                onValueChange = {
                    nameText = it
                    onUpdate(item.copy(name = it))
                },
                label = { Text("Food Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("food_name_input_$index"),
                shape = MaterialTheme.shapes.small
            )

            // Quick Portion Scaling Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Portion:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf("0.5x" to 0.5, "1.5x" to 1.5, "2x" to 2.0).forEach { (label, factor) ->
                    Surface(
                        onClick = { onScale(factor) },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = servingText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() }.take(5)
                        servingText = cleaned
                        cleaned.toDoubleOrNull()?.let { grams ->
                            onUpdate(item.copy(servingGrams = grams))
                        }
                    },
                    label = { Text("Serving (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small
                )

                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() }.take(5)
                        caloriesText = cleaned
                        cleaned.toIntOrNull()?.let { kcal ->
                            onUpdate(item.copy(calories = kcal))
                        }
                    },
                    label = { Text("Calories (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("food_calories_input_$index"),
                    shape = MaterialTheme.shapes.small
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = { raw ->
                        val cleaned = filterDecimal(raw)
                        proteinText = cleaned
                        cleaned.toDoubleOrNull()?.let { v ->
                            onUpdate(item.copy(protein = v))
                        }
                    },
                    label = { Text("Protein (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small
                )
                OutlinedTextField(
                    value = carbsText,
                    onValueChange = { raw ->
                        val cleaned = filterDecimal(raw)
                        carbsText = cleaned
                        cleaned.toDoubleOrNull()?.let { v ->
                            onUpdate(item.copy(carbs = v))
                        }
                    },
                    label = { Text("Carbs (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small
                )
                OutlinedTextField(
                    value = fatText,
                    onValueChange = { raw ->
                        val cleaned = filterDecimal(raw)
                        fatText = cleaned
                        cleaned.toDoubleOrNull()?.let { v ->
                            onUpdate(item.copy(fat = v))
                        }
                    },
                    label = { Text("Fat (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small
                )
            }
        }
    }
}

private fun formatDecimalInput(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString()
    else "%.1f".format(value)
}

private fun filterDecimal(raw: String): String {
    val sb = StringBuilder()
    var hasDot = false
    for (c in raw) {
        if (c.isDigit()) {
            sb.append(c)
        } else if (c == '.' && !hasDot) {
            hasDot = true
            sb.append(c)
        }
    }
    return sb.toString().take(6)
}
