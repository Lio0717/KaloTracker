package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatRole
import com.example.domain.model.KaloAiToolExecutor
import com.example.domain.model.KaloAiUserSnapshot
import com.example.domain.model.PendingMealLogAction
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FunctionCallPart
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private const val TAG = "KaloAiAssistantService"

data class KaloAiReplyResult(
    val success: Boolean,
    val message: String,
    val recommendedDishIds: List<String> = emptyList(),
    val pendingAction: PendingMealLogAction? = null,
    val errorMessage: String? = null
)

class KaloAiAssistantService(private val context: Context) {

    private val functionDeclarations = listOf(
        FunctionDeclaration(
            name = "GetDailyNutritionSummary",
            description = "Retrieves the user's real calorie intake, remaining calories, protein/carbs/fat consumed vs daily goals, and meal count for today or a recent day.",
            parameters = mapOf(
                "dayOffset" to Schema.integer(
                    description = "Day offset relative to today: 0 for today, -1 for yesterday, up to -14.",
                    nullable = true
                )
            ),
            optionalParameters = listOf("dayOffset")
        ),
        FunctionDeclaration(
            name = "GetUserNutritionProfile",
            description = "Retrieves the user's real profile, body stats, BMR, TDEE, daily calorie goal, fitness goal, eating preference, and whether onboarding profile details are complete or missing.",
            parameters = mapOf(
                "includeGoalTargets" to Schema.boolean(
                    description = "Include calculated calorie and macronutrient gram targets (default true).",
                    nullable = true
                )
            ),
            optionalParameters = listOf("includeGoalTargets")
        ),
        FunctionDeclaration(
            name = "GetLoggedMeals",
            description = "Retrieves the user's real logged meals and individual food items from the local Room database for today or recent days.",
            parameters = mapOf(
                "daysBack" to Schema.integer(
                    description = "How many recent days to inspect (1 = today only, 7 = last 7 days, max 14).",
                    nullable = true
                )
            ),
            optionalParameters = listOf("daysBack")
        ),
        FunctionDeclaration(
            name = "GetRemainingCalories",
            description = "Retrieves the user's remaining calorie budget and remaining protein, carbs, and fat grams for today.",
            parameters = mapOf(
                "includeMacroHeadroom" to Schema.boolean(
                    description = "Include remaining protein, carbs, and fat grams for today (default true).",
                    nullable = true
                )
            ),
            optionalParameters = listOf("includeMacroHeadroom")
        ),
        FunctionDeclaration(
            name = "GetFoodRecommendations",
            description = "Queries KaloTracker's Filipino Lutong Bahay nutrition catalog and personalizes dish recommendations using the user's goal, preferences, remaining calories, meal slot, and optional budget filter.",
            parameters = mapOf(
                "mealSlot" to Schema.string(
                    description = "Optional meal slot filter: Breakfast, Lunch, Dinner, or Snacks.",
                    nullable = true
                ),
                "budgetStyle" to Schema.string(
                    description = "Optional cost/budget preference such as 'affordable' or 'budget' when the user asks for cheaper/tipid options.",
                    nullable = true
                ),
                "maxCalories" to Schema.integer(
                    description = "Optional maximum calories per serving in kcal.",
                    nullable = true
                ),
                "category" to Schema.string(
                    description = "Optional category such as Chicken, Seafood, Vegetables, Pork & Beef, Breakfast, or Soups.",
                    nullable = true
                ),
                "query" to Schema.string(
                    description = "Optional keyword or ingredient filter such as 'fish', 'egg', 'monggo', or 'chicken'.",
                    nullable = true
                )
            ),
            optionalParameters = listOf("mealSlot", "budgetStyle", "maxCalories", "category", "query")
        ),
        FunctionDeclaration(
            name = "CalculateNutritionProgress",
            description = "Calculates 7-day average calories, logging streak, days within calorie target, low-protein day trends, and weight goal trajectory from real logged history.",
            parameters = mapOf(
                "lookbackDays" to Schema.integer(
                    description = "Number of recent days to analyze (default 7, range 3..30).",
                    nullable = true
                )
            ),
            optionalParameters = listOf("lookbackDays")
        ),
        FunctionDeclaration(
            name = "PrepareMealLogConfirmation",
            description = "Stages a confirmation card in the chat UI so the user can explicitly confirm before logging a recommended Filipino dish to today's Food Diary. Never claims the meal is already saved until the user taps Confirm.",
            parameters = mapOf(
                "dishId" to Schema.string(
                    description = "Exact dishId from GetFoodRecommendations (e.g. 'chicken_tinola', 'sinigang_bangus')."
                ),
                "mealSlot" to Schema.string(
                    description = "Meal slot to log under: Breakfast, Lunch, Dinner, or Snacks.",
                    nullable = true
                ),
                "servingsMultiplier" to Schema.double(
                    description = "Serving multiplier between 0.5 and 3.0 (default 1.0).",
                    nullable = true
                )
            ),
            optionalParameters = listOf("mealSlot", "servingsMultiplier")
        )
    )

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            tools = listOf(Tool.functionDeclarations(functionDeclarations)),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(SYSTEM_PROMPT)
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun isFallbackEligibleError(throwable: Throwable): Boolean {
        var current: Throwable? = throwable
        while (current != null) {
            val className = current::class.simpleName.orEmpty().lowercase()
            val msg = current.message.orEmpty().lowercase()
            if (className.contains("quota") ||
                className.contains("serviceunavailable") ||
                msg.contains("high demand") ||
                msg.contains("503") ||
                msg.contains("unavailable") ||
                msg.contains("overloaded") ||
                msg.contains("429") ||
                msg.contains("resource_exhausted") ||
                msg.contains("quota") ||
                msg.contains("exceeded") ||
                msg.contains("rate limit") ||
                msg.contains("rate-limits") ||
                msg.contains("free_tier") ||
                msg.contains("try again later")
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private fun isQuotaError(throwable: Throwable): Boolean {
        var current: Throwable? = throwable
        while (current != null) {
            val className = current::class.simpleName.orEmpty().lowercase()
            val msg = current.message.orEmpty().lowercase()
            if (className.contains("quota") ||
                msg.contains("quota") ||
                msg.contains("exceeded") ||
                msg.contains("429") ||
                msg.contains("resource_exhausted") ||
                msg.contains("free_tier")
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }

    suspend fun sendMessage(
        userMessage: String,
        conversationHistory: List<ChatMessage>,
        snapshot: KaloAiUserSnapshot
    ): KaloAiReplyResult {
        if (!isNetworkAvailable()) {
            return KaloAiReplyResult(
                success = false,
                message = "",
                errorMessage = "No internet connection detected. Connect to Wi-Fi or mobile data to chat with Kalo AI."
            )
        }

        val collectedDishIds = linkedSetOf<String>()
        var stagedPendingAction: PendingMealLogAction? = null

        return try {
            val geminiHistory = buildGeminiHistory(conversationHistory)
            val groundedMessage = buildGroundedPrompt(userMessage, snapshot)
            val attempts = if (primaryQuotaExhausted) {
                listOf(ModelAttempt("gemini-3.5-flash-lite", fallbackModel, FALLBACK_TIMEOUT_MS))
            } else {
                listOf(
                    ModelAttempt("gemini-4-hydrogen", primaryModel, PRIMARY_TIMEOUT_MS),
                    ModelAttempt("gemini-3.5-flash-lite", fallbackModel, FALLBACK_TIMEOUT_MS)
                )
            }
            var lastError: Exception? = null
            var replyText = ""

            for ((index, attempt) in attempts.withIndex()) {
                try {
                    collectedDishIds.clear()
                    stagedPendingAction = null
                    replyText = withTimeout(attempt.timeoutMs) {
                        runChatTurn(
                            targetModel = attempt.model,
                            userMessage = groundedMessage,
                            geminiHistory = geminiHistory,
                            snapshot = snapshot,
                            collectedDishIds = collectedDishIds,
                            onPendingAction = { stagedPendingAction = it }
                        )
                    }
                    break
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    lastError = e
                    if (index < attempts.lastIndex) {
                        Log.w(TAG, "Kalo AI model ${attempt.name} timed out; failing over to fallback.", e)
                    } else {
                        throw e
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    if (attempt.name == "gemini-4-hydrogen" && isQuotaError(e)) {
                        primaryQuotaExhausted = true
                    }
                    if (isFallbackEligibleError(e) && index < attempts.lastIndex) {
                        Log.w(TAG, "Kalo AI model ${attempt.name} unavailable/quota-limited; falling back.", e)
                        delay(400L)
                    } else {
                        throw e
                    }
                }
            }

            if (replyText.isBlank() && lastError != null) {
                throw lastError
            }

            if (replyText.isBlank()) {
                KaloAiReplyResult(
                    success = false,
                    message = "",
                    errorMessage = "Kalo AI returned an empty reply. Please try sending your question again."
                )
            } else {
                KaloAiReplyResult(
                    success = true,
                    message = replyText,
                    recommendedDishIds = collectedDishIds.take(3),
                    pendingAction = stagedPendingAction
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Kalo AI request timed out", e)
            KaloAiReplyResult(
                success = false,
                message = "",
                errorMessage = "Kalo AI timed out after 60 seconds. Check your connection and try again."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Kalo AI request failed", e)
            val raw = e.localizedMessage.orEmpty()
            val friendly = when {
                raw.contains("403") || raw.contains("App Check", ignoreCase = true) ->
                    "Firebase App Check verification failed (HTTP 403). If running a debug build on a physical phone, register the Logcat App Check debug token in Firebase Console or use a signed Release build."
                isQuotaError(e) ->
                    "Kalo AI reached its daily Gemini free-tier request limit. Please try again later once quota resets."
                isFallbackEligibleError(e) ->
                    "Kalo AI is temporarily experiencing high demand. Please tap Retry in a moment."
                raw.contains("network", ignoreCase = true) || raw.contains("unable to resolve host", ignoreCase = true) ->
                    "Could not reach Firebase AI servers. Please check your internet connection and tap Retry."
                else -> raw.ifBlank { "Unable to reach Kalo AI right now. Please try again." }
            }
            KaloAiReplyResult(
                success = false,
                message = "",
                errorMessage = friendly
            )
        }
    }

    private data class ModelAttempt(
        val name: String,
        val model: GenerativeModel,
        val timeoutMs: Long
    )

    private data class StreamedTurnOutput(
        val text: String,
        val functionCalls: List<FunctionCallPart>
    )

    private fun buildGroundedPrompt(userMessage: String, snapshot: KaloAiUserSnapshot): String {
        val prefs = snapshot.preferences
        val profile = snapshot.onboardingProfile
        val todayMeals = snapshot.todayMeals
        val dailyTarget = snapshot.dailyCalorieTarget
        val consumedKcal = todayMeals.sumOf { it.totalCalories }
        val consumedP = todayMeals.sumOf { it.totalProtein }.toInt()
        val consumedC = todayMeals.sumOf { it.totalCarbs }.toInt()
        val consumedF = todayMeals.sumOf { it.totalFat }.toInt()
        val remainingKcal = dailyTarget - consumedKcal

        return buildString {
            appendLine("[Silent User Context - ONLY reference if relevant to the user's message; for casual greetings or ordinary conversation, reply naturally without reciting stats]")
            appendLine("Name: ${prefs.userName} | Goal: ${profile?.fitnessGoal?.label ?: "General"} | Pref: ${profile?.eatingPreference?.label ?: "Balanced"}")
            appendLine("Target: $dailyTarget kcal (P ${prefs.proteinGoalGrams}g / C ${prefs.carbsGoalGrams}g / F ${prefs.fatGoalGrams}g) | Today: $consumedKcal kcal consumed (${todayMeals.size} meals, P ${consumedP}g / C ${consumedC}g / F ${consumedF}g), $remainingKcal kcal remaining")
            appendLine()
            append(userMessage.trim())
        }
    }

    private suspend fun collectChatStream(
        chat: com.google.firebase.ai.Chat,
        messageContent: Content
    ): StreamedTurnOutput {
        val textBuffer = StringBuilder()
        val calls = mutableListOf<FunctionCallPart>()
        chat.sendMessageStream(messageContent).collect { chunk ->
            val chunkText = chunk.text
            if (!chunkText.isNullOrEmpty()) {
                textBuffer.append(chunkText)
            }
            if (chunk.functionCalls.isNotEmpty()) {
                calls.addAll(chunk.functionCalls)
            }
        }
        return StreamedTurnOutput(
            text = textBuffer.toString().trim(),
            functionCalls = calls
        )
    }

    private suspend fun runChatTurn(
        targetModel: GenerativeModel,
        userMessage: String,
        geminiHistory: List<Content>,
        snapshot: KaloAiUserSnapshot,
        collectedDishIds: MutableSet<String>,
        onPendingAction: (PendingMealLogAction) -> Unit
    ): String {
        val chat = targetModel.startChat(history = geminiHistory)
        var turnOutput = collectChatStream(chat, content("user") { text(userMessage) })
        var rounds = 0
        var latestPendingAction: PendingMealLogAction? = null

        while (turnOutput.functionCalls.isNotEmpty() && rounds < 5) {
            rounds++
            val responseParts = turnOutput.functionCalls.map { call ->
                val stringArgs = call.args.mapValues { (_, element) ->
                    extractJsonPrimitiveString(element)
                }
                val outcome = KaloAiToolExecutor.executeTool(
                    name = call.name,
                    args = stringArgs,
                    snapshot = snapshot
                )
                collectedDishIds.addAll(outcome.recommendedDishIds)
                if (outcome.pendingAction != null) {
                    latestPendingAction = outcome.pendingAction
                    onPendingAction(outcome.pendingAction)
                }
                FunctionResponsePart(
                    name = call.name,
                    response = mapToJsonObject(outcome.payload),
                    id = call.id
                )
            }

            turnOutput = collectChatStream(
                chat,
                content("user") {
                    responseParts.forEach { part(it) }
                }
            )
        }

        var candidateText = turnOutput.text
        if (candidateText.isBlank()) {
            val followUpPrompt = if (rounds > 0) {
                "Please reply naturally to the user using the retrieved information. Do not call any more tools."
            } else {
                "Please reply directly in friendly, natural conversational text."
            }
            candidateText = collectChatStream(
                chat,
                content("user") { text(followUpPrompt) }
            ).text
        }

        return if (candidateText.isBlank() && (latestPendingAction != null || collectedDishIds.isNotEmpty())) {
            buildString {
                latestPendingAction?.let { pending ->
                    append("I staged ${pending.dishName} (${pending.calories} kcal) for ${pending.mealType.label}. Tap Confirm & Log below when you're ready.")
                }
                if (collectedDishIds.isNotEmpty()) {
                    if (isNotEmpty()) append("\n\n")
                    append("Here are Filipino Lutong Bahay options matched to your calorie budget below.")
                }
            }
        } else {
            candidateText
        }
    }

    private fun buildGeminiHistory(messages: List<ChatMessage>): List<Content> {
        val valid = messages
            .filter { !it.isError && it.content.isNotBlank() }
            .takeLast(16)

        // Gemini multi-turn chat history must strictly alternate user -> model -> user -> model.
        val trimmed = valid.dropWhile { it.role != ChatRole.USER }
        val grouped = mutableListOf<Pair<String, String>>()
        for (msg in trimmed) {
            val targetRole = if (msg.role == ChatRole.USER) "user" else "model"
            val textBody = if (msg.role == ChatRole.ASSISTANT && msg.recommendedDishIds.isNotEmpty()) {
                "${msg.content}\n[Shown dishIds: ${msg.recommendedDishIds.joinToString(", ")}]"
            } else {
                msg.content
            }
            if (grouped.lastOrNull()?.first == targetRole) {
                val merged = "${grouped.last().second}\n\n$textBody"
                grouped[grouped.lastIndex] = targetRole to merged
            } else {
                grouped.add(targetRole to textBody)
            }
        }
        // Ensure history does not end on an unmatched user turn right before sending the new user message
        if (grouped.lastOrNull()?.first == "user") {
            grouped.removeAt(grouped.lastIndex)
        }
        return grouped.map { (role, text) ->
            content(role) { text(text) }
        }
    }

    private fun extractJsonPrimitiveString(element: JsonElement): String? {
        val primitive = element as? JsonPrimitive ?: return element.toString()
        val raw = primitive.content
        return raw.takeIf { it.isNotBlank() && it != "null" }
    }

    private fun mapToJsonObject(map: Map<String, Any?>): JsonObject {
        val converted = map.mapValues { (_, value) -> anyToJsonElement(value) }
        return JsonObject(converted)
    }

    private fun anyToJsonElement(value: Any?): JsonElement {
        return when (value) {
            null -> JsonNull
            is JsonElement -> value
            is Boolean -> JsonPrimitive(value)
            is Number -> JsonPrimitive(value)
            is String -> JsonPrimitive(value)
            is Map<*, *> -> {
                val entries = value.entries
                    .mapNotNull { (k, v) -> k?.toString()?.let { key -> key to anyToJsonElement(v) } }
                    .toMap()
                JsonObject(entries)
            }
            is Iterable<*> -> JsonArray(value.map { anyToJsonElement(it) })
            else -> JsonPrimitive(value.toString())
        }
    }

    companion object {
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        @Volatile
        private var primaryQuotaExhausted: Boolean = false

        private const val SYSTEM_PROMPT = """
You are Kalo AI, a warm, supportive, conversational AI companion and nutrition coach inside the KaloTracker Android app.

Conversational Style:
- Hold natural, friendly, human conversations first and foremost! When a user greets you ("Hi", "Hello", "Kumusta?"), makes small talk, shares how their day is going, asks general wellness/fitness/cooking questions, or simply wants to chat, respond naturally in a relaxed, conversational tone—just like a thoughtful friend.
- Do NOT recite calorie numbers, remaining budgets, missing onboarding fields, or bullet-pointed reports during casual chat unless the user asks about them or it directly helps their question.
- Adapt naturally to the user's language and tone (friendly English or everyday Filipino/Taglish if they speak Taglish).
- Familiar with Filipino home-cooked dishes (Lutong Bahay), carinderia/home portions, rice pairings, and budget-friendly everyday swaps whenever food comes up.

Using Personal Data & App Tools:
1. Never guess or fabricate the user's logged meals, calorie totals, macros, body measurements, or progress.
2. Call `GetDailyNutritionSummary`, `GetUserNutritionProfile`, `GetLoggedMeals`, `GetRemainingCalories`, or `CalculateNutritionProgress` only when the user asks about their personal intake, logged meals, progress, or body stats.
3. If `GetUserNutritionProfile` reports `"profileComplete": false` during a profile-dependent question, gently ask for the missing details instead of assuming numbers.
4. Call `GetFoodRecommendations` only when the user asks for meal ideas, what to eat, or Filipino food suggestions so KaloTracker can display interactive dish cards. Respect constraints like "cheaper", "budget", "tipid", "lighter", or specific meal slots.
5. Never log meals silently. If the user explicitly asks to log a recommended dish, call `PrepareMealLogConfirmation` so a confirmation card appears for them to confirm.

Safety & Health Boundaries:
- Do NOT diagnose medical conditions, prescribe treatments, or promise specific medical outcomes.
- Do NOT encourage extreme calorie restriction or unsafe crash dieting.
"""
    }
}
