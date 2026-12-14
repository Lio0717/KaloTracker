package com.example.data.repository

import android.net.Uri
import com.example.data.local.dao.ChatDao
import com.example.data.local.dao.FavoriteFoodDao
import com.example.data.local.dao.MealDao
import com.example.data.local.dao.UserOnboardingDao
import com.example.data.local.dao.UserProfileDao
import com.example.data.local.datastore.UserPreferencesDataStore
import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.ChatSessionEntity
import com.example.data.local.entity.FavoriteFoodEntity
import com.example.data.local.entity.FoodItemEntity
import com.example.data.local.entity.MealEntity
import com.example.data.local.entity.MealWithItems
import com.example.data.local.entity.UserOnboardingEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.remote.GeminiNutritionService
import com.example.data.remote.KaloAiAssistantService
import com.example.domain.model.ActivityLevel
import com.example.domain.model.BiologicalSex
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatRole
import com.example.domain.model.ChatSessionSummary
import com.example.domain.model.DailyLifestyle
import com.example.domain.model.EatingPreference
import com.example.domain.model.EnergyUnit
import com.example.domain.model.FitnessGoal
import com.example.domain.model.FoodItemDraft
import com.example.domain.model.GeminiAnalysisResult
import com.example.domain.model.HeightInputUnit
import com.example.domain.model.KaloAiUserSnapshot
import com.example.domain.model.MealRecord
import com.example.domain.model.MealType
import com.example.domain.model.OnboardingProfile
import com.example.domain.model.PendingMealLogAction
import com.example.domain.model.ReminderSchedule
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPreferences
import com.example.domain.model.WeightInputUnit
import com.example.domain.model.WeightUnit
import com.example.domain.model.WorkoutFrequency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

class KaloRepository(
    private val mealDao: MealDao,
    private val userProfileDao: UserProfileDao,
    private val userOnboardingDao: UserOnboardingDao,
    private val favoriteFoodDao: FavoriteFoodDao,
    private val chatDao: ChatDao,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val geminiService: GeminiNutritionService,
    private val kaloAiService: KaloAiAssistantService
) {
    val userPreferences: Flow<UserPreferences> = preferencesDataStore.preferencesFlow

    fun observeMealsForDate(epochDay: Long): Flow<List<MealRecord>> {
        return mealDao.observeMealsForDate(epochDay).map { list ->
            list.map { it.toDomain() }
        }
    }

    fun observeAllMeals(): Flow<List<MealRecord>> {
        return mealDao.observeAllMeals().map { list ->
            list.map { it.toDomain() }
        }
    }

    fun observeLoggedEpochDays(): Flow<Set<Long>> {
        return mealDao.observeLoggedEpochDays().map { it.toSet() }
    }

    suspend fun getMealById(mealId: Long): MealRecord? {
        return mealDao.getMealById(mealId)?.toDomain()
    }

    suspend fun saveMeal(record: MealRecord): Long {
        val totalCalories = record.items.sumOf { it.calories }
        val totalProtein = record.items.sumOf { it.protein }
        val totalCarbs = record.items.sumOf { it.carbs }
        val totalFat = record.items.sumOf { it.fat }

        val assumptionsJson = JSONArray(record.assumptions).toString()

        val entity = MealEntity(
            id = record.id,
            mealType = record.mealType.label,
            dateEpochDay = record.dateEpochDay,
            timestamp = record.timestamp,
            totalCalories = totalCalories,
            totalProtein = totalProtein,
            totalCarbs = totalCarbs,
            totalFat = totalFat,
            imageUri = record.imageUri,
            confidenceNote = record.confidenceNote,
            assumptionsJson = assumptionsJson
        )
        val itemEntities = record.items.map { item ->
            FoodItemEntity(
                mealId = record.id,
                name = item.name.trim(),
                servingGrams = item.servingGrams,
                calories = item.calories,
                protein = item.protein,
                carbs = item.carbs,
                fat = item.fat
            )
        }
        return mealDao.saveMealWithItems(entity, itemEntities)
    }

    suspend fun deleteMeal(mealId: Long) {
        mealDao.deleteMealById(mealId)
    }

    suspend fun clearAllMeals() {
        mealDao.deleteAllMeals()
    }

    fun observeUserOnboardingProfile(uid: String): Flow<OnboardingProfile?> {
        return userOnboardingDao.observeOnboardingProfile(uid).map { it?.toDomain() }
    }

    suspend fun getUserOnboardingProfile(uid: String): OnboardingProfile? {
        return userOnboardingDao.getOnboardingProfile(uid)?.toDomain()
    }

    fun observeFavoriteFoodIds(uid: String): Flow<Set<String>> {
        return favoriteFoodDao.observeFavoriteFoodIds(uid).map { it.toSet() }
    }

    suspend fun toggleFavoriteFood(uid: String, foodId: String) {
        if (uid.isBlank() || foodId.isBlank()) return
        if (favoriteFoodDao.isFavorite(uid, foodId)) {
            favoriteFoodDao.deleteFavorite(uid, foodId)
        } else {
            favoriteFoodDao.upsertFavorite(
                FavoriteFoodEntity(
                    uid = uid,
                    foodId = foodId,
                    addedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun saveOnboardingProgress(profile: OnboardingProfile) {
        if (profile.uid.isBlank()) return
        userOnboardingDao.upsertOnboardingProfile(profile.toEntity())
    }

    suspend fun completeOnboardingProfile(profile: OnboardingProfile) {
        if (profile.uid.isBlank()) return
        val cleanName = profile.displayName.trim().ifBlank { "Alex" }
        val cleanGoal = profile.dailyCalorieTarget.coerceIn(800, 10000)
        val finalized = profile.copy(
            displayName = cleanName,
            dailyCalorieTarget = cleanGoal,
            onboardingCompleted = true,
            currentStepIndex = 9,
            updatedAt = System.currentTimeMillis()
        )
        userOnboardingDao.upsertOnboardingProfile(finalized.toEntity())

        // Sync active goal, name, and eating-preference macro ratios into DataStore + legacy UserProfile
        val pref = finalized.eatingPreference
        preferencesDataStore.completeOnboarding(cleanName, cleanGoal)
        preferencesDataStore.updateMacroRatios(
            protein = pref.proteinPercent,
            carbs = pref.carbsPercent,
            fat = pref.fatPercent
        )
        userProfileDao.upsertProfile(UserProfileEntity(name = cleanName, calorieGoal = cleanGoal))
    }

    suspend fun syncCompletedOnboardingToPreferences(profile: OnboardingProfile) {
        val cleanName = profile.displayName.trim().ifBlank { "Alex" }
        val cleanGoal = profile.dailyCalorieTarget.coerceIn(800, 10000)
        preferencesDataStore.completeOnboarding(cleanName, cleanGoal)
        userProfileDao.upsertProfile(UserProfileEntity(name = cleanName, calorieGoal = cleanGoal))
    }

    suspend fun markWelcomeSeen() {
        preferencesDataStore.markWelcomeSeen()
    }

    suspend fun completeOnboarding(userName: String, calorieGoal: Int) {
        val cleanName = userName.trim().ifBlank { "Alex" }
        val cleanGoal = calorieGoal.coerceIn(800, 10000)
        preferencesDataStore.completeOnboarding(cleanName, cleanGoal)
        userProfileDao.upsertProfile(UserProfileEntity(name = cleanName, calorieGoal = cleanGoal))
    }

    suspend fun updateProfileAndGoal(userName: String, calorieGoal: Int, uid: String? = null) {
        val cleanName = userName.trim().ifBlank { "Alex" }
        val cleanGoal = calorieGoal.coerceIn(800, 10000)
        preferencesDataStore.updateUserName(cleanName)
        preferencesDataStore.updateCalorieGoal(cleanGoal)
        userProfileDao.upsertProfile(UserProfileEntity(name = cleanName, calorieGoal = cleanGoal))

        if (!uid.isNullOrBlank()) {
            val existing = userOnboardingDao.getOnboardingProfile(uid)
            if (existing != null) {
                userOnboardingDao.upsertOnboardingProfile(
                    existing.copy(
                        displayName = cleanName,
                        dailyCalorieTarget = cleanGoal,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun updateMacroRatios(protein: Int, carbs: Int, fat: Int) {
        preferencesDataStore.updateMacroRatios(protein, carbs, fat)
    }

    suspend fun updateWeightUnit(unit: WeightUnit) {
        preferencesDataStore.updateWeightUnit(unit)
    }

    suspend fun updateEnergyUnit(unit: EnergyUnit) {
        preferencesDataStore.updateEnergyUnit(unit)
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        preferencesDataStore.updateThemeMode(themeMode)
    }

    suspend fun updateRemindersEnabled(enabled: Boolean) {
        preferencesDataStore.updateRemindersEnabled(enabled)
    }

    suspend fun updateReminderSchedule(schedule: ReminderSchedule) {
        preferencesDataStore.updateReminderSchedule(schedule)
    }

    suspend fun updateProactiveInsightsEnabled(enabled: Boolean) {
        preferencesDataStore.updateProactiveInsightsEnabled(enabled)
    }

    suspend fun analyzeFoodImage(imageUri: Uri): GeminiAnalysisResult {
        return geminiService.analyzeFoodImage(imageUri)
    }

    fun observeChatSessions(uid: String): Flow<List<ChatSessionSummary>> {
        return chatDao.observeSessions(uid).map { sessions ->
            sessions.map { it.toDomain() }
        }
    }

    suspend fun resolveActiveChatSessionId(uid: String): Long? {
        if (uid.isBlank()) return null
        val savedId = preferencesDataStore.getActiveChatSessionId(uid)
        val sessions = chatDao.getSessions(uid)
        if (savedId != null && sessions.any { it.id == savedId }) {
            return savedId
        }
        return sessions.firstOrNull()?.id
    }

    suspend fun persistActiveChatSessionId(uid: String, sessionId: Long?) {
        if (uid.isBlank()) return
        preferencesDataStore.setActiveChatSessionId(uid, sessionId)
    }

    fun observeChatMessages(sessionId: Long): Flow<List<ChatMessage>> {
        return chatDao.observeMessages(sessionId).map { list ->
            list.map { it.toDomain() }
        }
    }

    data class PreparedUserChatTurn(
        val sessionId: Long,
        val title: String,
        val priorMessages: List<ChatMessage>
    )

    suspend fun appendUserChatMessage(
        uid: String,
        existingSessionId: Long?,
        userText: String
    ): PreparedUserChatTurn {
        val cleanText = userText.trim()
        val now = System.currentTimeMillis()
        val defaultTitle = cleanText.take(44).let { if (cleanText.length > 44) "$it..." else it }
            .ifBlank { "Kalo AI Chat" }

        val sessionId = if (existingSessionId != null && chatDao.getSessionById(existingSessionId) != null) {
            existingSessionId
        } else {
            chatDao.insertSession(
                ChatSessionEntity(
                    uid = uid,
                    title = defaultTitle,
                    lastMessagePreview = cleanText,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }

        val priorMessages = chatDao.getMessages(sessionId).map { it.toDomain() }
        val session = chatDao.getSessionById(sessionId)
        val effectiveTitle = if (session == null || session.title == "New Chat" || priorMessages.isEmpty()) {
            defaultTitle
        } else {
            session.title
        }

        chatDao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                uid = uid,
                role = ChatRole.USER.name,
                content = cleanText,
                createdAt = now
            )
        )
        chatDao.updateSessionSummary(
            sessionId = sessionId,
            title = effectiveTitle,
            preview = cleanText.take(80),
            updatedAt = now
        )
        preferencesDataStore.setActiveChatSessionId(uid, sessionId)
        return PreparedUserChatTurn(
            sessionId = sessionId,
            title = effectiveTitle,
            priorMessages = priorMessages
        )
    }

    suspend fun requestAndPersistKaloAiReply(
        uid: String,
        preparedTurn: PreparedUserChatTurn,
        userText: String,
        snapshot: KaloAiUserSnapshot
    ) {
        val cleanText = userText.trim()
        val reply = kaloAiService.sendMessage(
            userMessage = cleanText,
            conversationHistory = preparedTurn.priorMessages,
            snapshot = snapshot
        )

        val replyTime = System.currentTimeMillis()
        if (reply.success) {
            val dishIdsJson = JSONArray(reply.recommendedDishIds).toString()
            chatDao.insertMessage(
                ChatMessageEntity(
                    sessionId = preparedTurn.sessionId,
                    uid = uid,
                    role = ChatRole.ASSISTANT.name,
                    content = reply.message,
                    recommendedDishIdsJson = dishIdsJson,
                    pendingActionJson = reply.pendingAction?.serialize(),
                    createdAt = replyTime,
                    isError = false
                )
            )
            chatDao.updateSessionSummary(
                sessionId = preparedTurn.sessionId,
                title = preparedTurn.title,
                preview = reply.message.replace("\n", " ").take(80),
                updatedAt = replyTime
            )
        } else {
            chatDao.insertMessage(
                ChatMessageEntity(
                    sessionId = preparedTurn.sessionId,
                    uid = uid,
                    role = ChatRole.ASSISTANT.name,
                    content = reply.errorMessage ?: "Unable to respond right now. Tap Retry to try again.",
                    createdAt = replyTime,
                    isError = true
                )
            )
        }
    }

    suspend fun sendKaloAiMessage(
        uid: String,
        existingSessionId: Long?,
        userText: String,
        snapshot: KaloAiUserSnapshot
    ): Long {
        val prepared = appendUserChatMessage(uid, existingSessionId, userText)
        requestAndPersistKaloAiReply(uid, prepared, userText, snapshot)
        return prepared.sessionId
    }

    suspend fun retryLastAssistantError(
        uid: String,
        sessionId: Long,
        errorMessageId: Long,
        snapshot: KaloAiUserSnapshot
    ) {
        val messages = chatDao.getMessages(sessionId).map { it.toDomain() }
        val errorIndex = messages.indexOfFirst { it.id == errorMessageId }
        val userPrompt = if (errorIndex > 0) {
            messages.subList(0, errorIndex).lastOrNull { it.role == ChatRole.USER }?.content
        } else {
            messages.lastOrNull { it.role == ChatRole.USER }?.content
        } ?: return

        chatDao.deleteMessageById(errorMessageId)
        val remainingHistory = chatDao.getMessages(sessionId).map { it.toDomain() }
        val historyBeforeLastUser = if (remainingHistory.lastOrNull()?.role == ChatRole.USER) {
            remainingHistory.dropLast(1)
        } else {
            remainingHistory
        }

        val reply = kaloAiService.sendMessage(
            userMessage = userPrompt,
            conversationHistory = historyBeforeLastUser,
            snapshot = snapshot
        )
        val replyTime = System.currentTimeMillis()
        if (reply.success) {
            val session = chatDao.getSessionById(sessionId)
            chatDao.insertMessage(
                ChatMessageEntity(
                    sessionId = sessionId,
                    uid = uid,
                    role = ChatRole.ASSISTANT.name,
                    content = reply.message,
                    recommendedDishIdsJson = JSONArray(reply.recommendedDishIds).toString(),
                    pendingActionJson = reply.pendingAction?.serialize(),
                    createdAt = replyTime,
                    isError = false
                )
            )
            chatDao.updateSessionSummary(
                sessionId = sessionId,
                title = session?.title ?: "Kalo AI Chat",
                preview = reply.message.replace("\n", " ").take(80),
                updatedAt = replyTime
            )
        } else {
            chatDao.insertMessage(
                ChatMessageEntity(
                    sessionId = sessionId,
                    uid = uid,
                    role = ChatRole.ASSISTANT.name,
                    content = reply.errorMessage ?: "Unable to respond right now. Tap Retry to try again.",
                    createdAt = replyTime,
                    isError = true
                )
            )
        }
    }

    suspend fun markPendingMealActionCompleted(messageId: Long, action: PendingMealLogAction) {
        chatDao.updateMessagePendingAction(
            messageId = messageId,
            pendingActionJson = action.copy(isCompleted = true).serialize()
        )
    }

    suspend fun deleteChatSession(uid: String, sessionId: Long) {
        chatDao.deleteSession(sessionId, uid)
        if (preferencesDataStore.getActiveChatSessionId(uid) == sessionId) {
            val nextSessionId = chatDao.getSessions(uid).firstOrNull()?.id
            preferencesDataStore.setActiveChatSessionId(uid, nextSessionId)
        }
    }

    suspend fun clearAllChatHistory(uid: String) {
        chatDao.deleteAllSessionsForUser(uid)
        preferencesDataStore.setActiveChatSessionId(uid, null)
    }

    private fun UserOnboardingEntity.toDomain(): OnboardingProfile = OnboardingProfile(
        uid = uid,
        displayName = displayName,
        biologicalSex = BiologicalSex.fromStored(biologicalSex),
        age = age,
        heightCm = heightCm,
        currentWeightKg = currentWeightKg,
        targetWeightKg = targetWeightKg,
        weightInputUnit = WeightInputUnit.fromStored(weightInputUnit),
        heightInputUnit = HeightInputUnit.fromStored(heightInputUnit),
        fitnessGoal = FitnessGoal.fromStored(fitnessGoal),
        activityLevel = ActivityLevel.fromStored(activityLevel),
        workoutFrequency = WorkoutFrequency.fromStored(workoutFrequency),
        eatingPreference = EatingPreference.fromStored(eatingPreference),
        dailyLifestyle = DailyLifestyle.fromStored(dailyLifestyle),
        calculatedBmr = calculatedBmr,
        calculatedTdee = calculatedTdee,
        dailyCalorieTarget = dailyCalorieTarget,
        onboardingCompleted = onboardingCompleted,
        currentStepIndex = currentStepIndex,
        updatedAt = updatedAt
    )

    private fun OnboardingProfile.toEntity(): UserOnboardingEntity = UserOnboardingEntity(
        uid = uid,
        displayName = displayName,
        biologicalSex = biologicalSex.name,
        age = age,
        heightCm = heightCm,
        currentWeightKg = currentWeightKg,
        targetWeightKg = targetWeightKg,
        weightInputUnit = weightInputUnit.name,
        heightInputUnit = heightInputUnit.name,
        fitnessGoal = fitnessGoal.name,
        activityLevel = activityLevel.name,
        workoutFrequency = workoutFrequency.name,
        eatingPreference = eatingPreference.name,
        dailyLifestyle = dailyLifestyle.name,
        calculatedBmr = calculatedBmr,
        calculatedTdee = calculatedTdee,
        dailyCalorieTarget = dailyCalorieTarget,
        onboardingCompleted = onboardingCompleted,
        currentStepIndex = currentStepIndex,
        updatedAt = updatedAt
    )

    private fun MealWithItems.toDomain(): MealRecord {
        val assumptions = mutableListOf<String>()
        try {
            val arr = JSONArray(meal.assumptionsJson)
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotEmpty()) assumptions.add(s)
            }
        } catch (_: Exception) {
            if (meal.assumptionsJson.isNotBlank()) {
                assumptions.add(meal.assumptionsJson)
            }
        }

        return MealRecord(
            id = meal.id,
            mealType = MealType.fromLabel(meal.mealType),
            dateEpochDay = meal.dateEpochDay,
            timestamp = meal.timestamp,
            totalCalories = meal.totalCalories,
            totalProtein = meal.totalProtein,
            totalCarbs = meal.totalCarbs,
            totalFat = meal.totalFat,
            imageUri = meal.imageUri,
            confidenceNote = meal.confidenceNote,
            assumptions = assumptions,
            items = items.map {
                FoodItemDraft(
                    localId = it.id,
                    name = it.name,
                    servingGrams = it.servingGrams,
                    calories = it.calories,
                    protein = it.protein,
                    carbs = it.carbs,
                    fat = it.fat
                )
            }
        )
    }

    private fun ChatSessionEntity.toDomain(): ChatSessionSummary = ChatSessionSummary(
        id = id,
        uid = uid,
        title = title,
        lastMessagePreview = lastMessagePreview,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun ChatMessageEntity.toDomain(): ChatMessage {
        val dishIds = mutableListOf<String>()
        try {
            val arr = JSONArray(recommendedDishIdsJson)
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isNotEmpty()) dishIds.add(id)
            }
        } catch (_: Exception) {
        }
        return ChatMessage(
            id = id,
            sessionId = sessionId,
            role = ChatRole.fromStored(role),
            content = content,
            recommendedDishIds = dishIds,
            pendingAction = PendingMealLogAction.deserialize(pendingActionJson),
            createdAt = createdAt,
            isError = isError
        )
    }
}
