package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DinnerDining
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.FreeBreakfast
import androidx.compose.material.icons.outlined.Grass
import androidx.compose.material.icons.outlined.LunchDining
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.EnergyUnit
import com.example.domain.model.KaloDate
import com.example.domain.model.MealRecord
import com.example.domain.model.MealType
import com.example.domain.model.NutritionFormatter
import com.example.domain.model.WeightUnit
import com.example.ui.theme.LocalKaloColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun glassBorderBrush(
    topAlpha: Float? = null,
    bottomAlpha: Float? = null
): Brush {
    val kaloColors = LocalKaloColors.current
    val top = if (topAlpha != null) Color.White.copy(alpha = topAlpha) else kaloColors.glassBorderTop
    val bottom = if (bottomAlpha != null) kaloColors.glassBorderBottom.copy(alpha = bottomAlpha) else kaloColors.glassBorderBottom
    return Brush.linearGradient(
        colors = listOf(top, bottom)
    )
}

@Composable
fun KaloGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val kaloColors = LocalKaloColors.current
    val baseBg = MaterialTheme.colorScheme.background
    val bgGlow = kaloColors.backgroundGlow
    val beam = kaloColors.beamGlow
    val isDark = kaloColors.isDark

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                // Deep obsidian-emerald gradient base (or soft sage mist in Light mode)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(baseBg, bgGlow, baseBg)
                    )
                )

                val w = size.width
                val h = size.height

                // Broad upper-left curved ambient glow behind the calorie ring
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            beam.copy(alpha = if (isDark) 0.30f else 0.36f),
                            beam.copy(alpha = if (isDark) 0.12f else 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.24f, h * 0.36f),
                        radius = w * 0.72f
                    ),
                    center = Offset(w * 0.24f, h * 0.36f),
                    radius = w * 0.72f
                )

                // Diagonal sweeping luminous emerald light beam (top-left to bottom-right)
                val primaryBeamPath = Path().apply {
                    moveTo(w * 0.08f, -h * 0.05f)
                    lineTo(w * 0.34f, -h * 0.05f)
                    cubicTo(
                        w * 0.48f, h * 0.35f,
                        w * 0.74f, h * 0.66f,
                        w * 1.12f, h * 0.96f
                    )
                    lineTo(w * 0.86f, h * 1.06f)
                    cubicTo(
                        w * 0.56f, h * 0.72f,
                        w * 0.34f, h * 0.40f,
                        w * 0.08f, -h * 0.05f
                    )
                    close()
                }
                drawPath(
                    path = primaryBeamPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            beam.copy(alpha = if (isDark) 0.28f else 0.32f),
                            beam.copy(alpha = if (isDark) 0.14f else 0.16f),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )

                // Crisp luminous specular edge cutting along the diagonal light beam
                val rimPath = Path().apply {
                    moveTo(w * 0.16f, -h * 0.02f)
                    cubicTo(
                        w * 0.36f, h * 0.34f,
                        w * 0.64f, h * 0.68f,
                        w * 1.02f, h * 0.96f
                    )
                }
                drawPath(
                    path = rimPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (isDark) 0.32f else 0.55f),
                            beam.copy(alpha = if (isDark) 0.42f else 0.40f),
                            Color.Transparent
                        ),
                        start = Offset(w * 0.12f, h * 0.08f),
                        end = Offset(w * 0.96f, h * 0.92f)
                    ),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Subtle lower-right deep forest / emerald ambient glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            beam.copy(alpha = if (isDark) 0.22f else 0.26f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.92f, h * 0.80f),
                        radius = w * 0.68f
                    ),
                    center = Offset(w * 0.92f, h * 0.80f),
                    radius = w * 0.68f
                )
            },
        content = content
    )
}

@Composable
fun KaloCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LocalKaloColors.current.glassSurface,
    borderColor: Color = Color.Unspecified,
    cornerRadius: Dp = 22.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderBrush = if (borderColor == Color.Unspecified) {
        glassBorderBrush()
    } else {
        SolidColor(borderColor)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderBrush),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = content
    )
}

@Composable
fun KaloPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    val kaloColors = LocalKaloColors.current
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (enabled) 0.42f else 0.14f),
                    kaloColors.glassBorderBottom
                )
            )
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = kaloColors.secondarySurface,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun KaloGlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val kaloColors = LocalKaloColors.current
    val shape = RoundedCornerShape(28.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val fillBrush = if (kaloColors.isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0x8C233229),
                Color(0xB315211A),
                Color(0x99354C3E),
                Color(0xA616211A)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xE0FFFFFF),
                Color(0xC9ECF5EF),
                Color(0xF0FFFFFF)
            )
        )
    }

    Box(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(brush = fillBrush, shape = shape)
            .border(
                width = 1.dp,
                brush = glassBorderBrush(
                    topAlpha = if (kaloColors.isDark) 0.42f else 0.95f,
                    bottomAlpha = if (kaloColors.isDark) 0.12f else 0.22f
                ),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = MaterialTheme.colorScheme.primary),
                onClick = onClick
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun KaloGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val kaloColors = LocalKaloColors.current
    val fillBrush = if (kaloColors.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x7332463A),
                Color(0x8C18241D)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xEBFFFFFF),
                Color(0xD4EAF4EE)
            )
        )
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(CircleShape)
            .background(brush = fillBrush, shape = CircleShape)
            .border(
                width = 1.dp,
                brush = glassBorderBrush(
                    topAlpha = if (kaloColors.isDark) 0.45f else 0.95f,
                    bottomAlpha = if (kaloColors.isDark) 0.12f else 0.22f
                ),
                shape = CircleShape
            )
            .clickable(
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun KaloSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(25.dp),
        color = kaloColors.glassSurface,
        border = BorderStroke(1.dp, glassBorderBrush())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("search_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CalorieProgressRing(
    consumedKcal: Int,
    goalKcal: Int,
    energyUnit: EnergyUnit,
    modifier: Modifier = Modifier,
    ringSize: Dp = 186.dp
) {
    val kaloColors = LocalKaloColors.current
    val safeGoal = goalKcal.coerceAtLeast(1)
    val rawRatio = (consumedKcal.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawRatio,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "calorie_ring_progress"
    )
    val isOverGoal = consumedKcal > safeGoal
    val trackColor = kaloColors.ringTrack
    val activeColor = if (isOverGoal) kaloColors.warning else kaloColors.ringActive
    val glowColor = if (isOverGoal) kaloColors.warning else kaloColors.ringGlow
    val dotInnerColor = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val activeStrokeWidth = 6.5.dp.toPx()
            val trackStrokeWidth = 1.6.dp.toPx()
            val inset = activeStrokeWidth / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Thin crisp circular track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = trackStrokeWidth, cap = StrokeCap.Round)
            )

            if (animatedProgress > 0.005f) {
                val sweep = 360f * animatedProgress

                // Soft outer emerald/mint glow behind active arc
                drawArc(
                    color = glowColor.copy(alpha = 0.24f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = activeStrokeWidth * 2.1f, cap = StrokeCap.Round)
                )

                // Crisp bright luminous arc
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = activeStrokeWidth, cap = StrokeCap.Round)
                )

                // Glowing endpoint circle indicator at arc tip
                val angleRad = ((-90f + sweep) * PI / 180.0)
                val radius = arcSize.width / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val tipX = center.x + (radius * cos(angleRad)).toFloat()
                val tipY = center.y + (radius * sin(angleRad)).toFloat()
                val tipCenter = Offset(tipX, tipY)

                drawCircle(
                    color = glowColor.copy(alpha = 0.36f),
                    radius = 9.dp.toPx(),
                    center = tipCenter
                )
                drawCircle(
                    color = activeColor,
                    radius = 5.5.dp.toPx(),
                    center = tipCenter
                )
                drawCircle(
                    color = dotInnerColor,
                    radius = 2.6.dp.toPx(),
                    center = tipCenter
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = null,
                tint = if (isOverGoal) kaloColors.warning else activeColor.copy(alpha = 0.88f),
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = NutritionFormatter.formatEnergy(
                    kcal = consumedKcal,
                    unit = energyUnit,
                    includeUnit = false
                ),
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isOverGoal) {
                    "Over by ${NutritionFormatter.formatEnergy(abs(safeGoal - consumedKcal), energyUnit)}"
                } else {
                    "${energyUnit.symbol.replaceFirstChar { it.uppercase() }} Consumed"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (isOverGoal) kaloColors.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MacroGlassTile(
    label: String,
    icon: ImageVector,
    currentGrams: Double,
    goalGrams: Int,
    accentColor: Color,
    weightUnit: WeightUnit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    val ratio = (currentGrams.toFloat() / goalGrams.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "macro_glass_$label"
    )

    KaloCard(
        modifier = modifier,
        containerColor = kaloColors.glassSurface,
        cornerRadius = 20.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )

            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(kaloColors.ringTrack)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedRatio)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accentColor)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = NutritionFormatter.formatMacroGrams(currentGrams, weightUnit).replace(" ", ""),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "/ ${NutritionFormatter.formatMacroGrams(goalGrams.toDouble(), weightUnit).replace(" ", "")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun MacroProgressBarRow(
    label: String,
    currentGrams: Double,
    goalGrams: Int,
    accentColor: Color,
    weightUnit: WeightUnit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    val ratio = (currentGrams.toFloat() / goalGrams.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "macro_row_$label"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "${NutritionFormatter.formatMacroGrams(currentGrams, weightUnit)} / ${
                    NutritionFormatter.formatMacroGrams(goalGrams.toDouble(), weightUnit)
                }",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(kaloColors.ringTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedRatio)
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accentColor)
            )
        }
    }
}

@Composable
fun MacroProgressTile(
    label: String,
    currentGrams: Double,
    goalGrams: Int,
    accentColor: Color,
    weightUnit: WeightUnit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    val ratio = (currentGrams.toFloat() / goalGrams.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "macro_bar_$label"
    )

    KaloCard(
        modifier = modifier,
        containerColor = kaloColors.glassSurface,
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = NutritionFormatter.formatMacroGrams(currentGrams, weightUnit),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(kaloColors.ringTrack)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedRatio)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accentColor)
                )
            }
            Text(
                text = "Goal ${NutritionFormatter.formatMacroGrams(goalGrams.toDouble(), weightUnit)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MacroChip(
    label: String,
    grams: Double,
    color: Color,
    weightUnit: WeightUnit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = "$label ${NutritionFormatter.formatMacroGrams(grams, weightUnit)}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

fun mealTypeIcon(mealType: MealType): ImageVector = when (mealType) {
    MealType.BREAKFAST -> Icons.Outlined.FreeBreakfast
    MealType.LUNCH -> Icons.Outlined.LunchDining
    MealType.DINNER -> Icons.Outlined.DinnerDining
    MealType.SNACKS -> Icons.Outlined.Cookie
}

@Composable
fun MealEntryCard(
    meal: MealRecord,
    energyUnit: EnergyUnit,
    weightUnit: WeightUnit,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    val itemsSummary = meal.items.joinToString(", ") { it.name }.ifBlank { meal.mealType.label }
    val loggedTime = KaloDate.formatTime(meal.timestamp)

    KaloCard(
        modifier = modifier
            .testTag("meal_card_${meal.id}")
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        containerColor = kaloColors.glassSurface,
        cornerRadius = 22.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!meal.imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = meal.imageUri,
                    placeholder = ColorPainter(kaloColors.secondarySurface),
                    error = ColorPainter(kaloColors.secondarySurface),
                    contentDescription = "${meal.mealType.label} photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .border(1.dp, glassBorderBrush(), CircleShape)
                )
            } else {
                Surface(
                    modifier = Modifier.size(58.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, glassBorderBrush())
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = mealTypeIcon(meal.mealType),
                            contentDescription = meal.mealType.label,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = NutritionFormatter.formatEnergy(meal.totalCalories, energyUnit),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "· ${meal.mealType.label} · $loggedTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = itemsSummary,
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
                        value = NutritionFormatter.formatMacroGrams(meal.totalCarbs, weightUnit).replace(" ", "")
                    )
                    CompactMacroIconStat(
                        icon = Icons.Outlined.WaterDrop,
                        value = NutritionFormatter.formatMacroGrams(meal.totalFat, weightUnit).replace(" ", "")
                    )
                    CompactMacroIconStat(
                        icon = Icons.Outlined.FitnessCenter,
                        value = NutritionFormatter.formatMacroGrams(meal.totalProtein, weightUnit).replace(" ", "")
                    )
                }
            }

            if (onDelete != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 6.dp)
                ) {
                    IconButton(
                        onClick = onClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_meal_${meal.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit meal",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_meal_${meal.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete meal",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(8.dp))
                KaloGlassIconButton(
                    icon = Icons.Outlined.Check,
                    contentDescription = "View or edit ${meal.mealType.label}",
                    onClick = onClick,
                    size = 42.dp
                )
            }
        }
    }
}

@Composable
fun CompactMacroIconStat(
    icon: ImageVector,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun EmptyMealsCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    KaloCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, glassBorderBrush())
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Restaurant,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
