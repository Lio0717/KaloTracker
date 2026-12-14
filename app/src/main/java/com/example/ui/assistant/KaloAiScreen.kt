package com.example.ui.assistant

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatRole
import com.example.domain.model.ChatSessionSummary
import com.example.domain.model.KaloDate
import com.example.domain.model.MealType
import com.example.domain.model.NutritionFormatter
import com.example.domain.model.PendingMealLogAction
import com.example.domain.model.RecommendedDishItem
import com.example.domain.model.UserPreferences
import com.example.ui.components.KaloGlassIconButton
import com.example.ui.components.MacroChip
import com.example.ui.components.glassBorderBrush
import com.example.ui.theme.LocalKaloColors
import com.example.viewmodel.KaloAiUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaloAiScreen(
    uiState: KaloAiUiState,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onInputTextChange: (String) -> Unit,
    onSendMessage: (String?) -> Unit,
    onRetryMessage: (Long) -> Unit,
    onNewChat: () -> Unit,
    onSelectSession: (Long) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    onOpenDishDetail: (foodId: String) -> Unit,
    onConfirmDishLogFromCard: (item: RecommendedDishItem, mealType: MealType) -> Unit,
    onConfirmPendingAction: (messageId: Long, action: PendingMealLogAction) -> Unit,
    onVoiceError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current
    val listState = rememberLazyListState()
    var showHistorySheet by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var dishPendingConfirm by remember { mutableStateOf<RecommendedDishItem?>(null) }
    var selectedConfirmMealType by remember { mutableStateOf(MealType.defaultForCurrentTime()) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spokenText.isNullOrBlank()) {
                val combined = if (uiState.inputText.isBlank()) {
                    spokenText
                } else {
                    "${uiState.inputText.trim()} $spokenText"
                }
                onInputTextChange(combined)
            }
        }
    }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val totalListItems = uiState.messages.size +
        (if (uiState.isSending) 1 else 0) +
        (if (uiState.messages.isNotEmpty() || uiState.isSending) 1 else 0)

    LaunchedEffect(uiState.messages.size, uiState.isSending) {
        if (totalListItems > 0) {
            listState.animateScrollToItem(totalListItems - 1)
        }
    }

    LaunchedEffect(isImeVisible) {
        if (isImeVisible && totalListItems > 0) {
            listState.animateScrollToItem(totalListItems - 1)
        }
    }

    // Confirmation dialog before logging a recommended dish from a chat card
    val activeDishConfirm = dishPendingConfirm
    if (activeDishConfirm != null) {
        AlertDialog(
            onDismissRequest = { dishPendingConfirm = null },
            title = {
                Text(
                    text = "Confirm Meal Log",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Add ${activeDishConfirm.dish.name} (${NutritionFormatter.formatEnergy(activeDishConfirm.adjustedCalories, preferences.energyUnit)}) to today's diary?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Select meal slot:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MealType.entries.forEach { slot ->
                            val selected = selectedConfirmMealType == slot
                            FilterChip(
                                selected = selected,
                                onClick = { selectedConfirmMealType = slot },
                                label = { Text(slot.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmDishLogFromCard(activeDishConfirm, selectedConfirmMealType)
                        dishPendingConfirm = null
                    },
                    modifier = Modifier.testTag("kalo_ai_dialog_confirm_log")
                ) {
                    Text("Confirm & Log")
                }
            },
            dismissButton = {
                TextButton(onClick = { dishPendingConfirm = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear all Kalo AI chats?") },
            text = {
                Text("This removes all saved Kalo AI conversation history from your device. Your logged meals and goals stay untouched.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearAllDialog = false
                        showHistorySheet = false
                        onClearAllHistory()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("kalo_ai_confirm_clear_all")
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ChatHistorySheetContent(
                sessions = uiState.sessions,
                activeSessionId = uiState.activeSessionId,
                onStartNewChat = {
                    showHistorySheet = false
                    onNewChat()
                },
                onSelectSession = { sessionId ->
                    showHistorySheet = false
                    onSelectSession(sessionId)
                },
                onDeleteSession = onDeleteSession,
                onRequestClearAll = { showClearAllDialog = true }
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .testTag("kalo_ai_screen")
    ) {
        // Top Bar
        Surface(
            color = kaloColors.navBarGlass,
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KaloGlassIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        size = 42.dp,
                        modifier = Modifier.testTag("kalo_ai_back_button")
                    )

                    KaloAiAvatarBadge(size = 40.dp)

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kalo AI",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.goalLabel} · ${
                                NutritionFormatter.formatEnergy(
                                    uiState.remainingCalories,
                                    preferences.energyUnit
                                )
                            } left",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onNewChat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("kalo_ai_new_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddComment,
                            contentDescription = "New conversation",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = { showHistorySheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("kalo_ai_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = "Conversation history",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                HorizontalDivider(color = kaloColors.cardBorder)
            }
        }

        // Chat Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (uiState.messages.isEmpty() && !uiState.isSending) {
                KaloAiWelcomeEmptyState(
                    userName = preferences.userName,
                    remainingCaloriesText = NutritionFormatter.formatEnergy(
                        uiState.remainingCalories,
                        preferences.energyUnit
                    ),
                    suggestedQuestions = uiState.suggestedQuestions,
                    onQuestionClick = { question -> onSendMessage(question) },
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .testTag("kalo_ai_message_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.messages, key = { it.id }) { msg ->
                        ChatMessageRow(
                            message = msg,
                            dishMap = uiState.dishMap,
                            preferences = preferences,
                            onRetry = { onRetryMessage(msg.id) },
                            onOpenDishDetail = onOpenDishDetail,
                            onRequestLogDish = { item ->
                                selectedConfirmMealType = MealType.defaultForCurrentTime()
                                dishPendingConfirm = item
                            },
                            onConfirmPendingAction = { action ->
                                onConfirmPendingAction(msg.id, action)
                            }
                        )
                    }

                    if (uiState.isSending) {
                        item(key = "typing_indicator") {
                            KaloAiTypingBubble()
                        }
                    }

                    if (uiState.messages.isNotEmpty() || uiState.isSending) {
                        item(key = "chat_bottom_anchor") {
                            Spacer(modifier = Modifier.height(1.dp))
                        }
                    }
                }
            }
        }

        // Contextual Quick Prompts + Sticky Input Composer
        Surface(
            color = kaloColors.navBarGlass,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                HorizontalDivider(color = kaloColors.cardBorder)

                AnimatedVisibility(
                    visible = uiState.messages.isNotEmpty() &&
                        !uiState.isSending &&
                        !isImeVisible &&
                        uiState.inputText.isBlank()
                ) {
                    val quickFollowUps = listOf(
                        "How about something cheaper?",
                        "High-protein Filipino options?",
                        "Analyze my eating habits today."
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickFollowUps.forEach { prompt ->
                            FilterChip(
                                selected = false,
                                onClick = { onSendMessage(prompt) },
                                label = {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = kaloColors.secondarySurface,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = kaloColors.cardBorder
                                )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.inputText,
                        onValueChange = onInputTextChange,
                        placeholder = {
                            Text(
                                text = "Message Kalo AI...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (uiState.inputText.isNotBlank() && !uiState.isSending) {
                                    onSendMessage(null)
                                }
                            }
                        ),
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = kaloColors.cardBorder,
                            focusedContainerColor = kaloColors.secondarySurface,
                            unfocusedContainerColor = kaloColors.secondarySurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kalo_ai_input_field")
                    )

                    Surface(
                        shape = CircleShape,
                        color = kaloColors.secondarySurface,
                        border = BorderStroke(1.dp, kaloColors.cardBorder)
                    ) {
                        IconButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                    )
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask Kalo AI...")
                                }
                                try {
                                    speechLauncher.launch(intent)
                                } catch (_: ActivityNotFoundException) {
                                    onVoiceError("Voice input is unavailable on this device. Please type or tap a quick question.")
                                }
                            },
                            enabled = !uiState.isSending,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("kalo_ai_mic_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = "Voice input",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    val canSend = uiState.inputText.isNotBlank() && !uiState.isSending
                    Surface(
                        shape = CircleShape,
                        color = if (canSend) MaterialTheme.colorScheme.primary else kaloColors.secondarySurface
                    ) {
                        IconButton(
                            onClick = { onSendMessage(null) },
                            enabled = canSend,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("kalo_ai_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message",
                                tint = if (canSend) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KaloAiWelcomeEmptyState(
    userName: String,
    remainingCaloriesText: String,
    suggestedQuestions: List<String>,
    onQuestionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val kaloColors = LocalKaloColors.current

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = kaloColors.glassSurface),
                border = BorderStroke(1.dp, glassBorderBrush())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KaloAiAvatarBadge(size = 48.dp)
                        Column {
                            Text(
                                text = "Hi $userName, I'm Kalo AI",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Personal Nutrition Coach · $remainingCaloriesText left today",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = "Chat naturally with me anytime—ask everyday questions, talk through your habits, or get tailored Filipino meal ideas from your diary.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Text(
                text = "Suggested Questions",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(suggestedQuestions.indices.toList(), key = { "suggested_$it" }) { idx ->
            val question = suggestedQuestions[idx]
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = kaloColors.glassSurface,
                border = BorderStroke(1.dp, glassBorderBrush()),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onQuestionClick(question) }
                    .testTag("kalo_ai_suggested_question_$idx")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = question,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageRow(
    message: ChatMessage,
    dishMap: Map<String, RecommendedDishItem>,
    preferences: UserPreferences,
    onRetry: () -> Unit,
    onOpenDishDetail: (String) -> Unit,
    onRequestLogDish: (RecommendedDishItem) -> Unit,
    onConfirmPendingAction: (PendingMealLogAction) -> Unit
) {
    val kaloColors = LocalKaloColors.current
    val isUser = message.role == ChatRole.USER

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isUser) {
            Surface(
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = KaloDate.formatTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        } else if (message.isError) {
            Surface(
                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                modifier = Modifier.widthIn(max = 360.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Kalo AI couldn't respond",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("kalo_ai_retry_button_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry")
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                color = kaloColors.glassSurfaceElevated,
                border = BorderStroke(1.dp, glassBorderBrush()),
                modifier = Modifier.fillMaxWidth(0.92f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            KaloAiAvatarBadge(size = 22.dp)
                            Text(
                                text = "Kalo AI",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = KaloDate.formatTime(message.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = formatAssistantText(message.content),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Explicit pending meal log confirmation card (never auto-logs without confirmation)
            val pending = message.pendingAction
            if (pending != null) {
                PendingMealLogConfirmationCard(
                    action = pending,
                    preferences = preferences,
                    onConfirm = { onConfirmPendingAction(pending) },
                    onOpenDetails = { onOpenDishDetail(pending.dishId) }
                )
            }

            // Recommended Filipino dish cards retrieved via GetFoodRecommendations
            val matchedDishes = message.recommendedDishIds.mapNotNull { dishMap[it] }
            if (matchedDishes.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(0.95f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    matchedDishes.forEach { item ->
                        AiRecommendedDishCard(
                            item = item,
                            preferences = preferences,
                            onViewDetails = { onOpenDishDetail(item.dish.id) },
                            onRequestLog = { onRequestLogDish(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingMealLogConfirmationCard(
    action: PendingMealLogAction,
    preferences: UserPreferences,
    onConfirm: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val kaloColors = LocalKaloColors.current
    Card(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .testTag("kalo_ai_pending_action_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = kaloColors.secondarySurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (action.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RestaurantMenu,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (action.isCompleted) "Logged to Food Diary" else "Confirm Meal Log (${action.mealType.label})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = "${action.dishName} · ${NutritionFormatter.formatEnergy(action.calories, preferences.energyUnit)}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "P ${action.proteinGrams.toInt()}g · C ${action.carbsGrams.toInt()}g · F ${action.fatGrams.toInt()}g · ${action.servingLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!action.isCompleted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenDetails,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Details")
                    }
                    Button(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("kalo_ai_confirm_pending_log")
                    ) {
                        Text("Confirm & Log")
                    }
                }
            }
        }
    }
}

@Composable
private fun AiRecommendedDishCard(
    item: RecommendedDishItem,
    preferences: UserPreferences,
    onViewDetails: () -> Unit,
    onRequestLog: () -> Unit
) {
    val kaloColors = LocalKaloColors.current
    val dish = item.dish

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onViewDetails)
            .testTag("kalo_ai_dish_card_${dish.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = kaloColors.glassSurface),
        border = BorderStroke(1.dp, glassBorderBrush())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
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
                    .clip(RoundedCornerShape(12.dp))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dish.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = NutritionFormatter.formatEnergy(item.adjustedCalories, preferences.energyUnit),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "${dish.servingLabel} · ${item.fitBadge}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MacroChip("P", item.adjustedProtein, kaloColors.protein, preferences.weightUnit)
                    MacroChip("C", item.adjustedCarbs, kaloColors.carbs, preferences.weightUnit)
                    MacroChip("F", item.adjustedFat, kaloColors.fat, preferences.weightUnit)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onViewDetails,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Details", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onRequestLog,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("kalo_ai_dish_log_${dish.id}")
                    ) {
                        Text(
                            text = "+ Log Meal",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KaloAiTypingBubble() {
    val kaloColors = LocalKaloColors.current
    Surface(
        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
        color = kaloColors.glassSurfaceElevated,
        border = BorderStroke(1.dp, glassBorderBrush()),
        modifier = Modifier.testTag("kalo_ai_typing_indicator")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Kalo AI is typing...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChatHistorySheetContent(
    sessions: List<ChatSessionSummary>,
    activeSessionId: Long?,
    onStartNewChat: () -> Unit,
    onSelectSession: (Long) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onRequestClearAll: () -> Unit
) {
    val kaloColors = LocalKaloColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Conversations",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = onStartNewChat,
                    modifier = Modifier.testTag("kalo_ai_sheet_new_chat")
                ) {
                    Text("+ New Chat")
                }
                if (sessions.isNotEmpty()) {
                    TextButton(
                        onClick = onRequestClearAll,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("kalo_ai_sheet_clear_all")
                    ) {
                        Text("Clear All")
                    }
                }
            }
        }

        if (sessions.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = kaloColors.secondarySurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No saved conversations yet. Start chatting with Kalo AI and your history will be stored privately here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sessions, key = { it.id }) { session ->
                    val isActive = session.id == activeSessionId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isActive) MaterialTheme.colorScheme.primaryContainer else kaloColors.secondarySurface,
                        border = BorderStroke(
                            1.dp,
                            if (isActive) MaterialTheme.colorScheme.primary else kaloColors.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectSession(session.id) }
                            .testTag("kalo_ai_session_item_${session.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = session.lastMessagePreview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDeleteSession(session.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("kalo_ai_delete_session_${session.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete conversation",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KaloAiAvatarBadge(
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.AutoAwesome,
            contentDescription = "Kalo AI",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

private fun formatAssistantText(raw: String): AnnotatedString {
    val normalized = raw
        .replace(Regex("(?m)^\\s*[-*]\\s+"), "• ")
        .trim()
    return buildAnnotatedString {
        var index = 0
        while (index < normalized.length) {
            val boldStart = normalized.indexOf("**", index)
            if (boldStart == -1) {
                append(normalized.substring(index))
                break
            }
            if (boldStart > index) {
                append(normalized.substring(index, boldStart))
            }
            val boldEnd = normalized.indexOf("**", boldStart + 2)
            if (boldEnd == -1) {
                append(normalized.substring(boldStart))
                break
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(normalized.substring(boldStart + 2, boldEnd))
            }
            index = boldEnd + 2
        }
    }
}
