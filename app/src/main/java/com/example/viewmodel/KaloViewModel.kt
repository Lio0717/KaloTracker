package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.KaloApplication
import com.example.data.local.ImageStorageHelper
import com.example.data.notifications.MealReminderScheduler
import com.example.domain.model.ActivityLevel
import com.example.domain.model.BiologicalSex
import com.example.domain.model.CalorieCalculationResult
import com.example.domain.model.CalorieGoalCalculator
import com.example.domain.model.ChatMessage
import com.example.domain.model.ChatSessionSummary
import com.example.domain.model.DailyLifestyle
import com.example.domain.model.DietarySuitability
import com.example.domain.model.EatingPreference
import com.example.domain.model.EnergyUnit
import com.example.domain.model.FilipinoDish
import com.example.domain.model.FilipinoFoodCatalog
import com.example.domain.model.FilipinoFoodCategory
import com.example.domain.model.FilipinoFoodRecommendationEngine
import com.example.domain.model.FitnessGoal
import com.example.domain.model.FoodItemDraft
import com.example.domain.model.HeightInputUnit
import com.example.domain.model.KALO_AI_SUGGESTED_QUESTIONS
import com.example.domain.model.KaloAiUserSnapshot
import com.example.domain.model.KaloDate
import com.example.domain.model.MealRecord
import com.example.domain.model.MealSlotRecommendation
import com.example.domain.model.MealType
import com.example.domain.model.NutritionTotals
import com.example.domain.model.OnboardingProfile
import com.example.domain.model.PendingMealLogAction
import com.example.domain.model.ProactiveInsight
import com.example.domain.model.ProactiveInsightEngine
import com.example.domain.model.RecommendedDishItem
import com.example.domain.model.ReminderSchedule
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPreferences
import com.example.domain.model.WeightInputUnit
import com.example.domain.model.WeightUnit
import com.example.domain.model.WorkoutFrequency
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface ScannerUiState {
    data object Idle : ScannerUiState
    data class ImageReady(val imageUri: Uri) : ScannerUiState
    data class Analyzing(val imageUri: Uri) : ScannerUiState
    data class Analyzed(
        val imageUri: Uri,
        val draft: MealDraftState
    ) : ScannerUiState
    data class Error(val imageUri: Uri?, val message: String) : ScannerUiState
}

data class HistoryStats(
    val sevenDayAverageCalories: Int = 0,
    val currentStreakDays: Int = 0
)

data class MealDraftState(
    val editingMealId: Long = 0L,
    val mealType: MealType = MealType.defaultForCurrentTime(),
    val dateEpochDay: Long = KaloDate.today().toEpochDay(),
    val timestamp: Long = System.currentTimeMillis(),
    val imageUri: String? = null,
    val items: List<FoodItemDraft> = emptyList(),
    val assumptions: List<String> = emptyList(),
    val confidenceNote: String = "Visual estimates may differ from actual nutritional values.",
    val isAiGenerated: Boolean = true,
    val isSaving: Boolean = false
) {
    val totalCalories: Int get() = items.sumOf { it.calories }
    val totalProtein: Double get() = items.sumOf { it.protein }
    val totalCarbs: Double get() = items.sumOf { it.carbs }
    val totalFat: Double get() = items.sumOf { it.fat }
    val totalServingGrams: Double get() = items.sumOf { it.servingGrams }
}

sealed interface OnboardingGateState {
    data object Loading : OnboardingGateState
    data object Required : OnboardingGateState
    data object Completed : OnboardingGateState
}

data class OnboardingInterviewState(
    val currentStep: Int = 1,
    val isEditingExisting: Boolean = false,
    val draft: OnboardingProfile = OnboardingProfile(),
    val ageInput: String = "28",
    val weightInput: String = "72.0",
    val heightCmInput: String = "172",
    val heightFtInput: String = "5",
    val heightInInput: String = "8",
    val targetWeightInput: String = "68.0",
    val calculation: CalorieCalculationResult = CalorieGoalCalculator.calculate(OnboardingProfile()),
    val errorMessage: String? = null,
    val warningMessage: String? = null,
    val isSaving: Boolean = false
) {
    companion object {
        const val TOTAL_STEPS = 9
    }
}

data class RecommendationsUiState(
    val goalLabel: String = "Weight Maintenance",
    val fitnessGoal: FitnessGoal = FitnessGoal.MAINTAIN_WEIGHT,
    val eatingPreference: EatingPreference = EatingPreference.BALANCED,
    val dailyCalorieTarget: Int = 2000,
    val caloriesConsumed: Int = 0,
    val remainingCalories: Int = 2000,
    val selectedCategory: FilipinoFoodCategory = FilipinoFoodCategory.ALL,
    val searchQuery: String = "",
    val favoritesOnly: Boolean = false,
    val topRecommended: List<RecommendedDishItem> = emptyList(),
    val mealPlanSlots: List<MealSlotRecommendation> = emptyList(),
    val browseDishes: List<RecommendedDishItem> = emptyList(),
    val allRankedDishes: List<RecommendedDishItem> = emptyList(),
    val favoriteCount: Int = 0
)

data class KaloAiUiState(
    val sessions: List<ChatSessionSummary> = emptyList(),
    val activeSessionId: Long? = null,
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val isSending: Boolean = false,
    val suggestedQuestions: List<String> = KALO_AI_SUGGESTED_QUESTIONS,
    val dailyCalorieTarget: Int = 2000,
    val remainingCalories: Int = 2000,
    val goalLabel: String = "Weight Maintenance",
    val dishMap: Map<String, RecommendedDishItem> = emptyMap()
)

@OptIn(ExperimentalCoroutinesApi::class)
class KaloViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as KaloApplication).repository

    val userPreferences: StateFlow<UserPreferences?> = repository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val _authenticatedUid = MutableStateFlow<String?>(null)

    val userOnboardingProfile: StateFlow<OnboardingProfile?> = _authenticatedUid
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(null)
            else repository.observeUserOnboardingProfile(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _onboardingGateState = MutableStateFlow<OnboardingGateState>(OnboardingGateState.Loading)
    val onboardingGateState: StateFlow<OnboardingGateState> = _onboardingGateState.asStateFlow()

    private val _isEditingOnboarding = MutableStateFlow(false)
    val isEditingOnboarding: StateFlow<Boolean> = _isEditingOnboarding.asStateFlow()

    private val _onboardingInterview = MutableStateFlow(OnboardingInterviewState())
    val onboardingInterview: StateFlow<OnboardingInterviewState> = _onboardingInterview.asStateFlow()

    private val _todayEpochDay = MutableStateFlow(KaloDate.today().toEpochDay())
    val todayEpochDay: StateFlow<Long> = _todayEpochDay.asStateFlow()

    private val _selectedDashboardDate = MutableStateFlow(KaloDate.today())
    val selectedDashboardDate: StateFlow<KaloDate> = _selectedDashboardDate.asStateFlow()

    val todayMeals: StateFlow<List<MealRecord>> = _todayEpochDay
        .flatMapLatest { repository.observeMealsForDate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardMeals: StateFlow<List<MealRecord>> = _selectedDashboardDate
        .flatMapLatest { repository.observeMealsForDate(it.toEpochDay()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayTotals: StateFlow<NutritionTotals> = todayMeals
        .map { meals ->
            NutritionTotals(
                calories = meals.sumOf { it.totalCalories },
                protein = meals.sumOf { it.totalProtein },
                carbs = meals.sumOf { it.totalCarbs },
                fat = meals.sumOf { it.totalFat }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NutritionTotals())

    val dashboardTotals: StateFlow<NutritionTotals> = dashboardMeals
        .map { meals ->
            NutritionTotals(
                calories = meals.sumOf { it.totalCalories },
                protein = meals.sumOf { it.totalProtein },
                carbs = meals.sumOf { it.totalCarbs },
                fat = meals.sumOf { it.totalFat }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NutritionTotals())

    private val _selectedHistoryDate = MutableStateFlow(KaloDate.today())
    val selectedHistoryDate: StateFlow<KaloDate> = _selectedHistoryDate.asStateFlow()

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

    private val allMeals: StateFlow<List<MealRecord>> = repository.observeAllMeals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyMeals: StateFlow<List<MealRecord>> = combine(
        _selectedHistoryDate,
        _historySearchQuery,
        allMeals
    ) { selectedDate, query, meals ->
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            meals.filter { meal ->
                meal.mealType.label.contains(trimmed, ignoreCase = true) ||
                    meal.items.any { item -> item.name.contains(trimmed, ignoreCase = true) }
            }
        } else {
            val epoch = selectedDate.toEpochDay()
            meals.filter { it.dateEpochDay == epoch }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyStats: StateFlow<HistoryStats> = allMeals
        .map { meals -> computeHistoryStats(meals, KaloDate.today().toEpochDay()) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryStats())

    val loggedEpochDays: StateFlow<Set<Long>> = repository.observeLoggedEpochDays()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _scannerState = MutableStateFlow<ScannerUiState>(ScannerUiState.Idle)
    val scannerState: StateFlow<ScannerUiState> = _scannerState.asStateFlow()

    private val _selectedScanMealType = MutableStateFlow(MealType.defaultForCurrentTime())
    val selectedScanMealType: StateFlow<MealType> = _selectedScanMealType.asStateFlow()

    private val _draftMealState = MutableStateFlow(MealDraftState())
    val draftMealState: StateFlow<MealDraftState> = _draftMealState.asStateFlow()

    private val favoriteFoodIds: StateFlow<Set<String>> = _authenticatedUid
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(emptySet())
            else repository.observeFavoriteFoodIds(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _selectedFoodCategory = MutableStateFlow(FilipinoFoodCategory.ALL)
    private val _foodSearchQuery = MutableStateFlow("")
    private val _favoritesOnlyFilter = MutableStateFlow(false)

    private data class RecommendationInputs(
        val preferences: UserPreferences?,
        val onboardingProfile: OnboardingProfile?,
        val todayTotals: NutritionTotals,
        val favoriteIds: Set<String>
    )

    private val recommendationInputs = combine(
        userPreferences,
        userOnboardingProfile,
        todayTotals,
        favoriteFoodIds
    ) { prefs, onboarding, totals, favIds ->
        RecommendationInputs(
            preferences = prefs,
            onboardingProfile = onboarding,
            todayTotals = totals,
            favoriteIds = favIds
        )
    }

    val recommendationsUiState: StateFlow<RecommendationsUiState> = combine(
        recommendationInputs,
        _selectedFoodCategory,
        _foodSearchQuery,
        _favoritesOnlyFilter
    ) { inputs, category, query, favoritesOnly ->
        val dailyTarget = (inputs.preferences?.dailyCalorieGoal
            ?: inputs.onboardingProfile?.dailyCalorieTarget
            ?: 2000).coerceIn(800, 10000)
        val consumed = inputs.todayTotals.calories.coerceAtLeast(0)
        val remaining = (dailyTarget - consumed).coerceAtLeast(0)
        val goal = FilipinoFoodRecommendationEngine.inferGoal(
            profile = inputs.onboardingProfile,
            dailyCalorieTarget = dailyTarget
        )
        val ranked = FilipinoFoodRecommendationEngine.rankRecommendations(
            dishes = FilipinoFoodCatalog.allDishes,
            profile = inputs.onboardingProfile,
            dailyCalorieTarget = dailyTarget,
            consumedCaloriesToday = consumed,
            favoriteIds = inputs.favoriteIds
        )
        val browse = FilipinoFoodRecommendationEngine.filterDishes(
            ranked = ranked,
            category = category,
            query = query,
            favoritesOnly = favoritesOnly
        )
        val slots = FilipinoFoodRecommendationEngine.buildDailyMealSuggestions(
            ranked = ranked,
            dailyCalorieTarget = dailyTarget,
            fitnessGoal = goal
        )
        RecommendationsUiState(
            goalLabel = FilipinoFoodRecommendationEngine.goalDisplayLabel(goal),
            fitnessGoal = goal,
            eatingPreference = inputs.onboardingProfile?.eatingPreference ?: EatingPreference.BALANCED,
            dailyCalorieTarget = dailyTarget,
            caloriesConsumed = consumed,
            remainingCalories = remaining,
            selectedCategory = category,
            searchQuery = query,
            favoritesOnly = favoritesOnly,
            topRecommended = ranked.take(6),
            mealPlanSlots = slots,
            browseDishes = browse,
            allRankedDishes = ranked,
            favoriteCount = inputs.favoriteIds.size
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RecommendationsUiState())

    private val _dismissedInsightKeys = MutableStateFlow<Set<String>>(emptySet())

    val proactiveInsight: StateFlow<ProactiveInsight?> = combine(
        userPreferences,
        userOnboardingProfile,
        allMeals,
        favoriteFoodIds,
        _dismissedInsightKeys
    ) { prefs, onboarding, meals, favIds, dismissed ->
        if (prefs == null) null
        else {
            val snapshot = KaloAiUserSnapshot(
                preferences = prefs,
                onboardingProfile = onboarding,
                allMeals = meals,
                favoriteFoodIds = favIds,
                todayEpochDay = KaloDate.today().toEpochDay(),
                currentHourOfDay = KaloDate.currentHourOfDay()
            )
            ProactiveInsightEngine.evaluate(snapshot, dismissed)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _activeChatSessionId = MutableStateFlow<Long?>(null)
    private var explicitNewChatRequested = false
    private val _chatInputText = MutableStateFlow("")
    private val _isChatSending = MutableStateFlow(false)

    private val chatSessions: StateFlow<List<ChatSessionSummary>> = _authenticatedUid
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeChatSessions(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val activeChatMessages: StateFlow<List<ChatMessage>> = _activeChatSessionId
        .flatMapLatest { sessionId ->
            if (sessionId == null) flowOf(emptyList())
            else repository.observeChatMessages(sessionId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val kaloAiUiState: StateFlow<KaloAiUiState> = combine(
        chatSessions,
        _activeChatSessionId,
        activeChatMessages,
        _chatInputText,
        _isChatSending
    ) { sessions, activeId, messages, input, sending ->
        KaloAiUiState(
            sessions = sessions,
            activeSessionId = activeId,
            messages = messages,
            inputText = input,
            isSending = sending
        )
    }.combine(recommendationsUiState) { base, recState ->
        base.copy(
            dailyCalorieTarget = recState.dailyCalorieTarget,
            remainingCalories = recState.remainingCalories,
            goalLabel = recState.goalLabel,
            dishMap = recState.allRankedDishes.associateBy { it.dish.id }
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KaloAiUiState())

    fun refreshTodayIfNeeded() {
        val current = KaloDate.today()
        val currentEpoch = current.toEpochDay()
        if (_todayEpochDay.value != currentEpoch) {
            _todayEpochDay.value = currentEpoch
            _selectedDashboardDate.value = current
        }
    }

    fun selectDashboardDate(date: KaloDate) {
        _selectedDashboardDate.value = date
    }

    fun onAuthenticatedUserChanged(uid: String?, displayName: String?) {
        if (uid.isNullOrBlank()) {
            _authenticatedUid.value = null
            _activeChatSessionId.value = null
            explicitNewChatRequested = false
            _onboardingGateState.value = OnboardingGateState.Loading
            _isEditingOnboarding.value = false
            return
        }

        if (_authenticatedUid.value == uid && _onboardingGateState.value != OnboardingGateState.Loading) {
            return
        }

        _authenticatedUid.value = uid
        _activeChatSessionId.value = null
        explicitNewChatRequested = false
        _onboardingGateState.value = OnboardingGateState.Loading
        _isEditingOnboarding.value = false

        val cleanDisplayName = displayName?.trim()?.takeIf { it.isNotBlank() } ?: "Alex"
        viewModelScope.launch {
            val savedChatSessionId = repository.resolveActiveChatSessionId(uid)
            if (_authenticatedUid.value == uid && !explicitNewChatRequested && _activeChatSessionId.value == null) {
                _activeChatSessionId.value = savedChatSessionId
            }

            val saved = repository.getUserOnboardingProfile(uid)
            if (saved != null && saved.onboardingCompleted) {
                repository.syncCompletedOnboardingToPreferences(saved)
                _onboardingInterview.value = buildInterviewStateFromProfile(
                    profile = saved,
                    startStep = 2,
                    isEditing = false
                )
                _onboardingGateState.value = OnboardingGateState.Completed
            } else {
                val initialProfile = saved?.copy(
                    uid = uid,
                    displayName = saved.displayName.ifBlank { cleanDisplayName }
                ) ?: OnboardingProfile(
                    uid = uid,
                    displayName = cleanDisplayName,
                    onboardingCompleted = false,
                    currentStepIndex = 1
                )
                _onboardingInterview.value = buildInterviewStateFromProfile(
                    profile = initialProfile,
                    startStep = initialProfile.currentStepIndex.coerceIn(1, OnboardingInterviewState.TOTAL_STEPS),
                    isEditing = false
                )
                _onboardingGateState.value = OnboardingGateState.Required
            }
        }
    }

    fun startEditingOnboardingFromProfile() {
        val uid = _authenticatedUid.value ?: return
        val existing = userOnboardingProfile.value
        val prefs = userPreferences.value
        val profile = existing ?: OnboardingProfile(
            uid = uid,
            displayName = prefs?.userName ?: "Alex",
            dailyCalorieTarget = prefs?.dailyCalorieGoal ?: 2000,
            onboardingCompleted = true
        )
        _onboardingInterview.value = buildInterviewStateFromProfile(
            profile = profile,
            startStep = 2,
            isEditing = true
        )
        _isEditingOnboarding.value = true
    }

    fun cancelEditingOnboarding() {
        _isEditingOnboarding.value = false
    }

    fun selectOnboardingSex(sex: BiologicalSex) {
        updateInterviewDraft { state ->
            val updated = state.draft.copy(biologicalSex = sex)
            state.copy(draft = updated, errorMessage = null)
        }
    }

    fun updateOnboardingAgeInput(raw: String) {
        val cleaned = raw.filter { it.isDigit() }.take(3)
        val parsed = cleaned.toIntOrNull()
        _onboardingInterview.update { state ->
            val updatedDraft = if (parsed != null && parsed in CalorieGoalCalculator.MIN_AGE..CalorieGoalCalculator.MAX_AGE) {
                state.draft.copy(age = parsed)
            } else {
                state.draft
            }
            val warning = if (parsed != null && parsed in 1..17) {
                "Under 18 safeguard active: standard adult deficits/surpluses will not be applied."
            } else {
                null
            }
            state.copy(
                ageInput = cleaned,
                draft = updatedDraft,
                calculation = CalorieGoalCalculator.calculate(updatedDraft),
                errorMessage = null,
                warningMessage = warning
            )
        }
    }

    fun stepOnboardingAge(delta: Int) {
        val current = _onboardingInterview.value.ageInput.toIntOrNull() ?: _onboardingInterview.value.draft.age
        val next = (current + delta).coerceIn(CalorieGoalCalculator.MIN_AGE, CalorieGoalCalculator.MAX_AGE)
        updateOnboardingAgeInput(next.toString())
    }

    fun selectWeightInputUnit(unit: WeightInputUnit) {
        _onboardingInterview.update { state ->
            if (state.draft.weightInputUnit == unit) return@update state
            val currentKg = parseCurrentWeightKg(state) ?: state.draft.currentWeightKg
            val targetKg = parseTargetWeightKg(state) ?: state.draft.targetWeightKg ?: currentKg
            val updatedDraft = state.draft.copy(
                weightInputUnit = unit,
                currentWeightKg = currentKg,
                targetWeightKg = targetKg
            )
            state.copy(
                draft = updatedDraft,
                weightInput = formatWeightField(currentKg, unit),
                targetWeightInput = formatWeightField(targetKg, unit),
                errorMessage = null
            )
        }
    }

    fun updateWeightInput(raw: String) {
        val cleaned = filterDecimal(raw)
        _onboardingInterview.update { state ->
            val parsedKg = parseWeightToKg(cleaned, state.draft.weightInputUnit)
            val updatedDraft = if (parsedKg != null && parsedKg in CalorieGoalCalculator.MIN_WEIGHT_KG..CalorieGoalCalculator.MAX_WEIGHT_KG) {
                state.draft.copy(currentWeightKg = parsedKg)
            } else {
                state.draft
            }
            state.copy(
                weightInput = cleaned,
                draft = updatedDraft,
                calculation = CalorieGoalCalculator.calculate(updatedDraft),
                errorMessage = null
            )
        }
    }

    fun selectHeightInputUnit(unit: HeightInputUnit) {
        _onboardingInterview.update { state ->
            if (state.draft.heightInputUnit == unit) return@update state
            val cm = parseHeightCm(state) ?: state.draft.heightCm
            val (ft, inches) = CalorieGoalCalculator.cmToFtIn(cm)
            val updatedDraft = state.draft.copy(
                heightInputUnit = unit,
                heightCm = cm
            )
            state.copy(
                draft = updatedDraft,
                heightCmInput = cm.roundToInt().toString(),
                heightFtInput = ft.toString(),
                heightInInput = inches.toString(),
                errorMessage = null
            )
        }
    }

    fun updateHeightCmInput(raw: String) {
        val cleaned = filterDecimal(raw)
        _onboardingInterview.update { state ->
            val parsedCm = cleaned.toDoubleOrNull()
            val updatedDraft = if (parsedCm != null && parsedCm in CalorieGoalCalculator.MIN_HEIGHT_CM..CalorieGoalCalculator.MAX_HEIGHT_CM) {
                state.draft.copy(heightCm = parsedCm)
            } else {
                state.draft
            }
            state.copy(
                heightCmInput = cleaned,
                draft = updatedDraft,
                calculation = CalorieGoalCalculator.calculate(updatedDraft),
                errorMessage = null
            )
        }
    }

    fun updateHeightFtInInput(feetRaw: String, inchesRaw: String) {
        val cleanFt = feetRaw.filter { it.isDigit() }.take(1)
        val cleanIn = inchesRaw.filter { it.isDigit() }.take(2)
        _onboardingInterview.update { state ->
            val ft = cleanFt.toIntOrNull()
            val inches = cleanIn.toIntOrNull() ?: 0
            val cm = if (ft != null && ft in 3..8 && inches in 0..11) {
                CalorieGoalCalculator.ftInToCm(ft, inches)
            } else {
                null
            }
            val updatedDraft = if (cm != null) state.draft.copy(heightCm = cm) else state.draft
            state.copy(
                heightFtInput = cleanFt,
                heightInInput = cleanIn,
                draft = updatedDraft,
                calculation = CalorieGoalCalculator.calculate(updatedDraft),
                errorMessage = null
            )
        }
    }

    fun selectFitnessGoal(goal: FitnessGoal) {
        updateInterviewDraft { state ->
            val currentKg = state.draft.currentWeightKg
            val existingTarget = state.draft.targetWeightKg
            val suggestedTargetKg = when (goal) {
                FitnessGoal.MAINTAIN_WEIGHT -> currentKg
                FitnessGoal.LOSE_WEIGHT -> if (existingTarget == null || existingTarget >= currentKg) {
                    (currentKg - 4.0).coerceAtLeast(CalorieGoalCalculator.MIN_WEIGHT_KG)
                } else existingTarget
                FitnessGoal.GAIN_WEIGHT, FitnessGoal.BUILD_MUSCLE -> if (existingTarget == null || existingTarget <= currentKg) {
                    (currentKg + 3.0).coerceAtMost(CalorieGoalCalculator.MAX_WEIGHT_KG)
                } else existingTarget
            }
            val updated = state.draft.copy(
                fitnessGoal = goal,
                targetWeightKg = suggestedTargetKg
            )
            state.copy(
                draft = updated,
                targetWeightInput = formatWeightField(suggestedTargetKg, updated.weightInputUnit),
                errorMessage = null
            )
        }
    }

    fun updateTargetWeightInput(raw: String) {
        val cleaned = filterDecimal(raw)
        _onboardingInterview.update { state ->
            val parsedKg = parseWeightToKg(cleaned, state.draft.weightInputUnit)
            val updatedDraft = if (parsedKg != null && parsedKg in CalorieGoalCalculator.MIN_WEIGHT_KG..CalorieGoalCalculator.MAX_WEIGHT_KG) {
                state.draft.copy(targetWeightKg = parsedKg)
            } else {
                state.draft
            }
            val warning = if (parsedKg != null) {
                CalorieGoalCalculator.validateTargetWeight(
                    currentWeightKg = updatedDraft.currentWeightKg,
                    targetWeightKg = parsedKg,
                    heightCm = updatedDraft.heightCm,
                    goal = updatedDraft.fitnessGoal,
                    age = updatedDraft.age
                ).warningMessage
            } else null

            state.copy(
                targetWeightInput = cleaned,
                draft = updatedDraft,
                calculation = CalorieGoalCalculator.calculate(updatedDraft),
                errorMessage = null,
                warningMessage = warning
            )
        }
    }

    fun stepTargetWeight(deltaKg: Double) {
        val state = _onboardingInterview.value
        val currentTarget = parseTargetWeightKg(state) ?: state.draft.targetWeightKg ?: state.draft.currentWeightKg
        val stepAmountKg = if (state.draft.weightInputUnit == WeightInputUnit.LBS) {
            CalorieGoalCalculator.lbsToKg(deltaKg)
        } else {
            deltaKg
        }
        val nextKg = (currentTarget + stepAmountKg).coerceIn(
            CalorieGoalCalculator.MIN_WEIGHT_KG,
            CalorieGoalCalculator.MAX_WEIGHT_KG
        )
        updateTargetWeightInput(formatWeightField(nextKg, state.draft.weightInputUnit))
    }

    fun selectActivityLevel(level: ActivityLevel) {
        updateInterviewDraft { state ->
            state.copy(draft = state.draft.copy(activityLevel = level), errorMessage = null)
        }
    }

    fun selectWorkoutFrequency(frequency: WorkoutFrequency) {
        updateInterviewDraft { state ->
            state.copy(draft = state.draft.copy(workoutFrequency = frequency), errorMessage = null)
        }
    }

    fun selectEatingPreference(preference: EatingPreference) {
        updateInterviewDraft { state ->
            state.copy(draft = state.draft.copy(eatingPreference = preference), errorMessage = null)
        }
    }

    fun selectDailyLifestyle(lifestyle: DailyLifestyle) {
        updateInterviewDraft { state ->
            state.copy(draft = state.draft.copy(dailyLifestyle = lifestyle), errorMessage = null)
        }
    }

    fun nextOnboardingStep() {
        val state = _onboardingInterview.value
        when (state.currentStep) {
            2 -> {
                val parsedAge = state.ageInput.toIntOrNull()
                val parsedWeightKg = parseCurrentWeightKg(state)
                val parsedHeightCm = parseHeightCm(state)
                val validation = CalorieGoalCalculator.validateBasicInfo(
                    age = parsedAge,
                    weightKg = parsedWeightKg,
                    heightCm = parsedHeightCm
                )
                if (!validation.isValid) {
                    _onboardingInterview.update { it.copy(errorMessage = validation.errorMessage) }
                    return
                }
                val committedDraft = state.draft.copy(
                    age = parsedAge!!,
                    currentWeightKg = parsedWeightKg!!,
                    heightCm = parsedHeightCm!!
                )
                advanceToStep(3, committedDraft, validation.warningMessage)
            }

            4 -> {
                val parsedTargetKg = parseTargetWeightKg(state)
                val validation = CalorieGoalCalculator.validateTargetWeight(
                    currentWeightKg = state.draft.currentWeightKg,
                    targetWeightKg = parsedTargetKg,
                    heightCm = state.draft.heightCm,
                    goal = state.draft.fitnessGoal,
                    age = state.draft.age
                )
                if (!validation.isValid) {
                    _onboardingInterview.update { it.copy(errorMessage = validation.errorMessage) }
                    return
                }
                val committedDraft = state.draft.copy(targetWeightKg = parsedTargetKg)
                advanceToStep(5, committedDraft, validation.warningMessage)
            }

            else -> {
                val nextStep = (state.currentStep + 1).coerceAtMost(OnboardingInterviewState.TOTAL_STEPS)
                advanceToStep(nextStep, state.draft, warning = null)
            }
        }
    }

    fun skipCurrentOnboardingStep() {
        val state = _onboardingInterview.value
        when (state.currentStep) {
            4 -> {
                val committedDraft = state.draft.copy(targetWeightKg = state.draft.currentWeightKg)
                advanceToStep(5, committedDraft, warning = null)
            }
            7 -> {
                val committedDraft = state.draft.copy(eatingPreference = EatingPreference.NONE)
                advanceToStep(8, committedDraft, warning = null)
            }
        }
    }

    fun previousOnboardingStep() {
        val state = _onboardingInterview.value
        if (state.currentStep <= 1) {
            if (state.isEditingExisting) {
                _isEditingOnboarding.value = false
            }
            return
        }
        val prevStep = state.currentStep - 1
        val updatedDraft = state.draft.copy(currentStepIndex = prevStep)
        _onboardingInterview.update {
            it.copy(
                currentStep = prevStep,
                draft = updatedDraft,
                errorMessage = null,
                warningMessage = null
            )
        }
        persistDraftProgressIfNeeded(updatedDraft)
    }

    fun completePersonalizedOnboarding(onFinished: () -> Unit = {}) {
        val state = _onboardingInterview.value
        if (state.isSaving) return

        val calc = CalorieGoalCalculator.calculate(state.draft)
        val uid = _authenticatedUid.value ?: state.draft.uid
        if (uid.isBlank()) return

        val finalized = state.draft.copy(
            uid = uid,
            calculatedBmr = calc.bmr,
            calculatedTdee = calc.tdee,
            dailyCalorieTarget = calc.recommendedCalories,
            onboardingCompleted = true,
            currentStepIndex = OnboardingInterviewState.TOTAL_STEPS,
            updatedAt = System.currentTimeMillis()
        )

        viewModelScope.launch {
            _onboardingInterview.update { it.copy(isSaving = true) }
            repository.completeOnboardingProfile(finalized)
            _onboardingInterview.update {
                it.copy(
                    draft = finalized,
                    calculation = calc,
                    isSaving = false
                )
            }
            _onboardingGateState.value = OnboardingGateState.Completed
            _isEditingOnboarding.value = false
            onFinished()
        }
    }

    private fun advanceToStep(nextStep: Int, committedDraft: OnboardingProfile, warning: String?) {
        val calc = CalorieGoalCalculator.calculate(committedDraft)
        val updatedDraft = committedDraft.copy(
            calculatedBmr = calc.bmr,
            calculatedTdee = calc.tdee,
            dailyCalorieTarget = calc.recommendedCalories,
            currentStepIndex = nextStep,
            updatedAt = System.currentTimeMillis()
        )
        _onboardingInterview.update {
            it.copy(
                currentStep = nextStep,
                draft = updatedDraft,
                calculation = calc,
                errorMessage = null,
                warningMessage = warning
            )
        }
        persistDraftProgressIfNeeded(updatedDraft)
    }

    private fun persistDraftProgressIfNeeded(draft: OnboardingProfile) {
        val state = _onboardingInterview.value
        if (state.isEditingExisting) return
        val uid = _authenticatedUid.value ?: draft.uid
        if (uid.isBlank()) return
        viewModelScope.launch {
            repository.saveOnboardingProgress(draft.copy(uid = uid, onboardingCompleted = false))
        }
    }

    private fun updateInterviewDraft(transform: (OnboardingInterviewState) -> OnboardingInterviewState) {
        _onboardingInterview.update { state ->
            val next = transform(state)
            val calc = CalorieGoalCalculator.calculate(next.draft)
            val syncedDraft = next.draft.copy(
                calculatedBmr = calc.bmr,
                calculatedTdee = calc.tdee,
                dailyCalorieTarget = calc.recommendedCalories
            )
            next.copy(draft = syncedDraft, calculation = calc)
        }
    }

    private fun buildInterviewStateFromProfile(
        profile: OnboardingProfile,
        startStep: Int,
        isEditing: Boolean
    ): OnboardingInterviewState {
        val calc = CalorieGoalCalculator.calculate(profile)
        val (ft, inches) = CalorieGoalCalculator.cmToFtIn(profile.heightCm)
        val targetKg = profile.targetWeightKg ?: profile.currentWeightKg
        return OnboardingInterviewState(
            currentStep = startStep,
            isEditingExisting = isEditing,
            draft = profile.copy(
                calculatedBmr = calc.bmr,
                calculatedTdee = calc.tdee,
                dailyCalorieTarget = calc.recommendedCalories
            ),
            ageInput = profile.age.toString(),
            weightInput = formatWeightField(profile.currentWeightKg, profile.weightInputUnit),
            heightCmInput = profile.heightCm.roundToInt().toString(),
            heightFtInput = ft.toString(),
            heightInInput = inches.toString(),
            targetWeightInput = formatWeightField(targetKg, profile.weightInputUnit),
            calculation = calc
        )
    }

    private fun parseCurrentWeightKg(state: OnboardingInterviewState): Double? =
        parseWeightToKg(state.weightInput, state.draft.weightInputUnit)

    private fun parseTargetWeightKg(state: OnboardingInterviewState): Double? =
        parseWeightToKg(state.targetWeightInput, state.draft.weightInputUnit)

    private fun parseWeightToKg(raw: String, unit: WeightInputUnit): Double? {
        val value = raw.toDoubleOrNull() ?: return null
        return when (unit) {
            WeightInputUnit.KG -> value
            WeightInputUnit.LBS -> CalorieGoalCalculator.lbsToKg(value)
        }
    }

    private fun parseHeightCm(state: OnboardingInterviewState): Double? {
        return when (state.draft.heightInputUnit) {
            HeightInputUnit.CM -> state.heightCmInput.toDoubleOrNull()
            HeightInputUnit.FT_IN -> {
                val ft = state.heightFtInput.toIntOrNull() ?: return null
                val inches = state.heightInInput.toIntOrNull() ?: 0
                if (ft !in 3..8 || inches !in 0..11) null
                else CalorieGoalCalculator.ftInToCm(ft, inches)
            }
        }
    }

    private fun formatWeightField(kg: Double, unit: WeightInputUnit): String {
        val value = when (unit) {
            WeightInputUnit.KG -> kg
            WeightInputUnit.LBS -> CalorieGoalCalculator.kgToLbs(kg)
        }
        return "%.1f".format(value)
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

    fun markWelcomeSeen() {
        viewModelScope.launch {
            repository.markWelcomeSeen()
        }
    }

    fun syncSignedInDisplayName(displayName: String?) {
        val cleanName = displayName?.trim().orEmpty()
        if (cleanName.isBlank()) return
        val currentName = userPreferences.value?.userName
        if (currentName == "Alex" || currentName.isNullOrBlank()) {
            viewModelScope.launch {
                val goal = userPreferences.value?.dailyCalorieGoal ?: 2000
                repository.updateProfileAndGoal(cleanName, goal, _authenticatedUid.value)
            }
        }
    }

    fun completeOnboarding(userName: String, calorieGoal: Int) {
        viewModelScope.launch {
            repository.completeOnboarding(userName, calorieGoal)
        }
    }

    fun selectHistoryDate(date: KaloDate) {
        _selectedHistoryDate.value = date
    }

    fun updateHistorySearchQuery(query: String) {
        _historySearchQuery.value = query
    }

    fun selectScanMealType(mealType: MealType) {
        _selectedScanMealType.value = mealType
        _scannerState.update { state ->
            if (state is ScannerUiState.Analyzed) {
                state.copy(draft = state.draft.copy(mealType = mealType))
            } else {
                state
            }
        }
        _draftMealState.update { it.copy(mealType = mealType) }
    }

    fun onPhotoSelected(uri: Uri) {
        viewModelScope.launch {
            val savedUri = ImageStorageHelper.copyUriToInternalStorage(getApplication(), uri) ?: uri
            _scannerState.value = ScannerUiState.ImageReady(savedUri)
        }
    }

    fun clearScanner() {
        _scannerState.value = ScannerUiState.Idle
        _selectedScanMealType.value = MealType.defaultForCurrentTime()
    }

    fun analyzeSelectedFood() {
        val currentUri = when (val state = _scannerState.value) {
            is ScannerUiState.ImageReady -> state.imageUri
            is ScannerUiState.Analyzed -> state.imageUri
            is ScannerUiState.Error -> state.imageUri
            else -> null
        } ?: return

        viewModelScope.launch {
            _scannerState.value = ScannerUiState.Analyzing(currentUri)
            val result = repository.analyzeFoodImage(currentUri)
            if (result.success) {
                val draft = MealDraftState(
                    editingMealId = 0L,
                    mealType = _selectedScanMealType.value,
                    dateEpochDay = KaloDate.today().toEpochDay(),
                    timestamp = System.currentTimeMillis(),
                    imageUri = currentUri.toString(),
                    items = result.foodItems,
                    assumptions = result.assumptions,
                    confidenceNote = result.confidenceNote,
                    isAiGenerated = true,
                    isSaving = false
                )
                _draftMealState.value = draft
                _scannerState.value = ScannerUiState.Analyzed(currentUri, draft)
            } else {
                _scannerState.value = ScannerUiState.Error(
                    imageUri = currentUri,
                    message = result.errorMessage ?: "Unable to analyze food image."
                )
            }
        }
    }

    fun openAnalyzedResultForEditing(onReady: () -> Unit) {
        val analyzed = _scannerState.value as? ScannerUiState.Analyzed ?: return
        _draftMealState.value = analyzed.draft.copy(mealType = _selectedScanMealType.value)
        onReady()
    }

    fun logScannedMeal(onLogged: () -> Unit) {
        val analyzed = _scannerState.value as? ScannerUiState.Analyzed ?: return
        _draftMealState.value = analyzed.draft.copy(mealType = _selectedScanMealType.value)
        saveDraftMeal(onSaved = onLogged)
    }

    fun startManualMeal(
        mealType: MealType = _selectedScanMealType.value,
        dateEpochDay: Long = KaloDate.today().toEpochDay(),
        imageUri: String? = null
    ) {
        _draftMealState.value = MealDraftState(
            editingMealId = 0L,
            mealType = mealType,
            dateEpochDay = dateEpochDay,
            timestamp = System.currentTimeMillis(),
            imageUri = imageUri,
            items = listOf(
                FoodItemDraft(
                    name = "Custom Food Item",
                    servingGrams = 100.0,
                    calories = 200,
                    protein = 10.0,
                    carbs = 20.0,
                    fat = 8.0
                )
            ),
            assumptions = listOf("Manually entered nutritional estimate."),
            confidenceNote = "Values were entered manually by you.",
            isAiGenerated = false,
            isSaving = false
        )
    }

    fun loadMealForEditing(mealId: Long, onLoaded: () -> Unit) {
        viewModelScope.launch {
            val meal = repository.getMealById(mealId) ?: return@launch
            _draftMealState.value = MealDraftState(
                editingMealId = meal.id,
                mealType = meal.mealType,
                dateEpochDay = meal.dateEpochDay,
                timestamp = meal.timestamp,
                imageUri = meal.imageUri,
                items = meal.items.ifEmpty {
                    listOf(
                        FoodItemDraft(
                            name = "Meal Item",
                            servingGrams = 100.0,
                            calories = meal.totalCalories,
                            protein = meal.totalProtein,
                            carbs = meal.totalCarbs,
                            fat = meal.totalFat
                        )
                    )
                },
                assumptions = meal.assumptions,
                confidenceNote = meal.confidenceNote,
                isAiGenerated = meal.imageUri != null,
                isSaving = false
            )
            onLoaded()
        }
    }

    fun updateDraftMealType(mealType: MealType) {
        _draftMealState.update { it.copy(mealType = mealType) }
    }

    fun updateFoodItem(updated: FoodItemDraft) {
        _draftMealState.update { state ->
            state.copy(
                items = state.items.map { if (it.localId == updated.localId) updated else it }
            )
        }
    }

    fun scaleFoodItem(localId: Long, multiplier: Double) {
        _draftMealState.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.localId == localId) {
                        item.copy(
                            scaleRevision = item.scaleRevision + 1,
                            servingGrams = (item.servingGrams * multiplier).coerceAtLeast(1.0),
                            calories = (item.calories * multiplier).roundToInt().coerceAtLeast(0),
                            protein = ((item.protein * multiplier) * 10.0).roundToInt() / 10.0,
                            carbs = ((item.carbs * multiplier) * 10.0).roundToInt() / 10.0,
                            fat = ((item.fat * multiplier) * 10.0).roundToInt() / 10.0
                        )
                    } else {
                        item
                    }
                }
            )
        }
    }

    fun addEmptyFoodItem() {
        _draftMealState.update { state ->
            state.copy(
                items = state.items + FoodItemDraft(
                    localId = System.nanoTime(),
                    name = "",
                    servingGrams = 100.0,
                    calories = 0,
                    protein = 0.0,
                    carbs = 0.0,
                    fat = 0.0
                )
            )
        }
    }

    fun removeFoodItem(localId: Long) {
        _draftMealState.update { state ->
            if (state.items.size <= 1) state
            else state.copy(items = state.items.filterNot { it.localId == localId })
        }
    }

    fun saveDraftMeal(onSaved: () -> Unit) {
        val draft = _draftMealState.value
        if (draft.isSaving) return
        val sanitizedItems = draft.items.mapIndexed { index, item ->
            item.copy(
                name = item.name.trim().ifBlank { "Food Item ${index + 1}" },
                servingGrams = item.servingGrams.coerceAtLeast(1.0),
                calories = item.calories.coerceAtLeast(0),
                protein = item.protein.coerceAtLeast(0.0),
                carbs = item.carbs.coerceAtLeast(0.0),
                fat = item.fat.coerceAtLeast(0.0)
            )
        }
        viewModelScope.launch {
            _draftMealState.update { it.copy(isSaving = true) }
            val record = MealRecord(
                id = draft.editingMealId,
                mealType = draft.mealType,
                dateEpochDay = draft.dateEpochDay,
                timestamp = draft.timestamp,
                totalCalories = sanitizedItems.sumOf { it.calories },
                totalProtein = sanitizedItems.sumOf { it.protein },
                totalCarbs = sanitizedItems.sumOf { it.carbs },
                totalFat = sanitizedItems.sumOf { it.fat },
                imageUri = draft.imageUri,
                confidenceNote = draft.confidenceNote,
                assumptions = draft.assumptions,
                items = sanitizedItems
            )
            repository.saveMeal(record)
            _draftMealState.update { it.copy(isSaving = false) }
            _scannerState.value = ScannerUiState.Idle
            onSaved()
        }
    }

    fun deleteMeal(mealId: Long) {
        viewModelScope.launch {
            repository.deleteMeal(mealId)
        }
    }

    fun updateProfile(name: String, calorieGoal: Int) {
        viewModelScope.launch {
            repository.updateProfileAndGoal(name, calorieGoal, _authenticatedUid.value)
        }
    }

    fun updateCalorieGoalQuick(calorieGoal: Int) {
        val currentName = userPreferences.value?.userName ?: "Alex"
        viewModelScope.launch {
            repository.updateProfileAndGoal(currentName, calorieGoal, _authenticatedUid.value)
        }
    }

    fun updateMacroRatios(protein: Int, carbs: Int, fat: Int) {
        viewModelScope.launch {
            repository.updateMacroRatios(protein, carbs, fat)
        }
    }

    fun updateWeightUnit(unit: WeightUnit) {
        viewModelScope.launch {
            repository.updateWeightUnit(unit)
        }
    }

    fun updateEnergyUnit(unit: EnergyUnit) {
        viewModelScope.launch {
            repository.updateEnergyUnit(unit)
        }
    }

    fun updateThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            repository.updateThemeMode(themeMode)
        }
    }

    fun updateRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateRemindersEnabled(enabled)
            val schedule = userPreferences.value?.reminderSchedule ?: ReminderSchedule.THREE_MEALS
            MealReminderScheduler.updateSchedule(getApplication(), enabled, schedule)
        }
    }

    fun updateReminderSchedule(schedule: ReminderSchedule) {
        viewModelScope.launch {
            repository.updateReminderSchedule(schedule)
            val enabled = userPreferences.value?.remindersEnabled ?: false
            MealReminderScheduler.updateSchedule(getApplication(), enabled, schedule)
        }
    }

    fun updateProactiveInsightsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateProactiveInsightsEnabled(enabled)
        }
    }

    fun dismissProactiveInsight(dismissKey: String) {
        _dismissedInsightKeys.update { it + dismissKey }
    }

    fun updateChatInputText(text: String) {
        _chatInputText.value = text
    }

    fun startNewChatConversation() {
        explicitNewChatRequested = true
        _activeChatSessionId.value = null
        _chatInputText.value = ""
    }

    fun selectChatSession(sessionId: Long) {
        explicitNewChatRequested = false
        _activeChatSessionId.value = sessionId
        val uid = _authenticatedUid.value ?: return
        viewModelScope.launch {
            repository.persistActiveChatSessionId(uid, sessionId)
        }
    }

    fun ensureActiveOrLatestChatSession() {
        explicitNewChatRequested = false
        if (_activeChatSessionId.value != null) return
        val uid = _authenticatedUid.value ?: userOnboardingProfile.value?.uid ?: return
        viewModelScope.launch {
            val resolvedId = repository.resolveActiveChatSessionId(uid)
                ?: chatSessions.value.firstOrNull()?.id
            if (_authenticatedUid.value == uid && !explicitNewChatRequested && _activeChatSessionId.value == null) {
                _activeChatSessionId.value = resolvedId
            }
        }
    }

    fun sendChatMessage(promptOverride: String? = null) {
        val uid = _authenticatedUid.value ?: userOnboardingProfile.value?.uid ?: return
        val raw = (promptOverride ?: _chatInputText.value).trim()
        if (raw.isBlank() || _isChatSending.value) return

        explicitNewChatRequested = false
        val snapshot = buildCurrentAiSnapshot()
        if (promptOverride == null) {
            _chatInputText.value = ""
        }
        val currentSessionId = _activeChatSessionId.value

        viewModelScope.launch {
            _isChatSending.value = true
            try {
                val preparedTurn = repository.appendUserChatMessage(
                    uid = uid,
                    existingSessionId = currentSessionId,
                    userText = raw
                )
                if (_activeChatSessionId.value != preparedTurn.sessionId) {
                    _activeChatSessionId.value = preparedTurn.sessionId
                }
                repository.requestAndPersistKaloAiReply(
                    uid = uid,
                    preparedTurn = preparedTurn,
                    userText = raw,
                    snapshot = snapshot
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("KaloViewModel", "Failed to send Kalo AI message", e)
            } finally {
                _isChatSending.value = false
            }
        }
    }

    fun retryChatMessage(errorMessageId: Long) {
        val uid = _authenticatedUid.value ?: userOnboardingProfile.value?.uid ?: return
        val sessionId = _activeChatSessionId.value ?: return
        if (_isChatSending.value) return

        val snapshot = buildCurrentAiSnapshot()
        viewModelScope.launch {
            _isChatSending.value = true
            try {
                repository.retryLastAssistantError(
                    uid = uid,
                    sessionId = sessionId,
                    errorMessageId = errorMessageId,
                    snapshot = snapshot
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("KaloViewModel", "Failed to retry Kalo AI message", e)
            } finally {
                _isChatSending.value = false
            }
        }
    }

    fun deleteChatSession(sessionId: Long) {
        val uid = _authenticatedUid.value ?: return
        viewModelScope.launch {
            repository.deleteChatSession(uid, sessionId)
            if (_activeChatSessionId.value == sessionId) {
                _activeChatSessionId.value = repository.resolveActiveChatSessionId(uid)
            }
        }
    }

    fun clearAllChatHistory() {
        val uid = _authenticatedUid.value ?: return
        viewModelScope.launch {
            repository.clearAllChatHistory(uid)
            explicitNewChatRequested = false
            _activeChatSessionId.value = null
        }
    }

    fun confirmPendingMealLog(
        messageId: Long,
        action: PendingMealLogAction,
        onLogged: (String) -> Unit
    ) {
        val dish = FilipinoFoodCatalog.findById(action.dishId) ?: return
        addRecommendedDishToDiary(
            dish = dish,
            servingsMultiplier = action.servingsMultiplier,
            mealType = action.mealType,
            goalReason = "Confirmed via Kalo AI assistant",
            onAdded = {
                viewModelScope.launch {
                    repository.markPendingMealActionCompleted(messageId, action)
                    onLogged("${dish.name} logged to ${action.mealType.label}")
                }
            }
        )
    }

    private fun buildCurrentAiSnapshot(): KaloAiUserSnapshot {
        val prefs = userPreferences.value ?: UserPreferences()
        return KaloAiUserSnapshot(
            preferences = prefs,
            onboardingProfile = userOnboardingProfile.value,
            allMeals = allMeals.value,
            favoriteFoodIds = favoriteFoodIds.value,
            todayEpochDay = KaloDate.today().toEpochDay(),
            currentHourOfDay = KaloDate.currentHourOfDay()
        )
    }

    fun clearAllMeals() {
        viewModelScope.launch {
            repository.clearAllMeals()
        }
    }

    fun selectFoodCategory(category: FilipinoFoodCategory) {
        _selectedFoodCategory.value = category
    }

    fun updateFoodSearchQuery(query: String) {
        _foodSearchQuery.value = query
    }

    fun toggleFavoritesOnlyFilter() {
        _favoritesOnlyFilter.value = !_favoritesOnlyFilter.value
    }

    fun toggleFavoriteDish(foodId: String) {
        val uid = _authenticatedUid.value ?: return
        viewModelScope.launch {
            repository.toggleFavoriteFood(uid, foodId)
        }
    }

    fun addRecommendedDishToDiary(
        dish: FilipinoDish,
        servingsMultiplier: Double,
        mealType: MealType,
        goalReason: String,
        onAdded: () -> Unit
    ) {
        val safeMult = servingsMultiplier.coerceIn(0.5, 3.0)
        val scaled = dish.scaledNutrition(safeMult)
        val multFormatted = if (safeMult % 1.0 == 0.0) {
            safeMult.toInt().toString()
        } else {
            "%.2f".format(safeMult).trimEnd('0').trimEnd('.')
        }
        val portionSuffix = if (safeMult == 1.0) "" else " (${multFormatted}x)"
        val imageUri = "android.resource://${getApplication<Application>().packageName}/${dish.imageResId}"

        viewModelScope.launch {
            val record = MealRecord(
                id = 0L,
                mealType = mealType,
                dateEpochDay = KaloDate.today().toEpochDay(),
                timestamp = System.currentTimeMillis(),
                totalCalories = scaled.calories,
                totalProtein = scaled.proteinGrams,
                totalCarbs = scaled.carbsGrams,
                totalFat = scaled.fatGrams,
                imageUri = imageUri,
                confidenceNote = "Filipino Lutong Bahay nutritional estimate (${dish.servingLabel}).",
                assumptions = listOfNotNull(
                    "Portion logged: ${multFormatted}x (${scaled.servingGrams.roundToInt()} g)",
                    goalReason.takeIf { it.isNotBlank() }
                ),
                items = listOf(
                    FoodItemDraft(
                        name = "${dish.name}$portionSuffix",
                        servingGrams = scaled.servingGrams,
                        calories = scaled.calories,
                        protein = scaled.proteinGrams,
                        carbs = scaled.carbsGrams,
                        fat = scaled.fatGrams
                    )
                )
            )
            repository.saveMeal(record)
            onAdded()
        }
    }

    companion object {
        fun computeHistoryStats(meals: List<MealRecord>, todayEpochDay: Long): HistoryStats {
            if (meals.isEmpty()) return HistoryStats()

            val caloriesByDay = meals.groupBy { it.dateEpochDay }
                .mapValues { (_, dayMeals) -> dayMeals.sumOf { it.totalCalories } }

            val sevenDayWindowStart = todayEpochDay - 6L
            val recentDays = caloriesByDay.filterKeys { it in sevenDayWindowStart..todayEpochDay }
            val sevenDayAvg = if (recentDays.isNotEmpty()) {
                recentDays.values.average().roundToInt()
            } else {
                0
            }

            val loggedDays = caloriesByDay.keys
            var streak = 0
            var cursor = if (loggedDays.contains(todayEpochDay)) todayEpochDay else todayEpochDay - 1L
            while (loggedDays.contains(cursor)) {
                streak++
                cursor -= 1L
            }

            return HistoryStats(
                sevenDayAverageCalories = sevenDayAvg,
                currentStreakDays = streak
            )
        }
    }
}
