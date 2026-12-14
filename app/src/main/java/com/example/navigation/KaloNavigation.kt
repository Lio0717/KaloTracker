package com.example.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.KaloDate
import com.example.domain.model.UserPreferences
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.domain.model.MealType
import com.example.ui.recommendations.FoodDetailScreen
import com.example.ui.recommendations.RecommendationsScreen
import android.net.Uri
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.ui.graphics.Color
import com.example.ui.assistant.KaloAiScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.components.KaloGlassBackground
import com.example.ui.components.glassBorderBrush
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.history.HistoryScreen
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.result.ResultScreen
import com.example.ui.scanner.ScannerScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.LocalKaloColors
import com.example.ui.welcome.WelcomeScreen
import com.example.viewmodel.AuthMode
import com.example.viewmodel.AuthSessionState
import com.example.viewmodel.AuthUserProfile
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.KaloViewModel
import com.example.viewmodel.OnboardingGateState
import kotlinx.coroutines.launch

object KaloRoutes {
    const val DASHBOARD = "home"
    const val SCANNER = "scan"
    const val HISTORY = "history"
    const val SETTINGS = "profile"
    const val RESULT = "result"
    const val RECOMMENDATIONS = "recommendations"
    const val FOOD_DETAIL = "food_detail/{foodId}?mealType={mealType}"
    const val ASSISTANT = "kalo_ai?prompt={prompt}"

    fun foodDetailRoute(foodId: String, mealType: MealType? = null): String {
        return if (mealType != null) {
            "food_detail/$foodId?mealType=${mealType.name}"
        } else {
            "food_detail/$foodId"
        }
    }

    fun assistantRoute(prompt: String? = null): String {
        return if (!prompt.isNullOrBlank()) {
            "kalo_ai?prompt=${Uri.encode(prompt)}"
        } else {
            "kalo_ai"
        }
    }
}

private enum class UnauthenticatedStep {
    WELCOME,
    AUTH
}

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = KaloRoutes.DASHBOARD,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopLevelDestination(
        route = KaloRoutes.SCANNER,
        labelRes = R.string.nav_scan,
        selectedIcon = Icons.Filled.CameraAlt,
        unselectedIcon = Icons.Outlined.CameraAlt,
        testTag = "nav_scan"
    ),
    TopLevelDestination(
        route = KaloRoutes.HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history"
    ),
    TopLevelDestination(
        route = KaloRoutes.SETTINGS,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Filled.AccountCircle,
        unselectedIcon = Icons.Outlined.AccountCircle,
        testTag = "nav_profile"
    )
)

@Composable
fun KaloAppRoot(
    viewModel: KaloViewModel,
    authViewModel: AuthViewModel,
    preferences: UserPreferences?
) {
    val context = LocalContext.current
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshTodayIfNeeded()
        authViewModel.attemptStartupAutoSignIn(context)
    }

    val currentPrefs = preferences
    if (currentPrefs == null || sessionState is AuthSessionState.Loading) {
        KaloSplashScreen()
        return
    }

    when (val auth = sessionState) {
        AuthSessionState.Loading -> KaloSplashScreen()
        AuthSessionState.Unauthenticated -> {
            LaunchedEffect(Unit) {
                viewModel.onAuthenticatedUserChanged(null, null)
            }

            var currentStep by rememberSaveable(currentPrefs.hasSeenWelcome) {
                mutableStateOf(
                    if (currentPrefs.hasSeenWelcome) UnauthenticatedStep.AUTH
                    else UnauthenticatedStep.WELCOME
                )
            }

            when (currentStep) {
                UnauthenticatedStep.WELCOME -> {
                    WelcomeScreen(
                        onGetStarted = {
                            viewModel.markWelcomeSeen()
                            authViewModel.setAuthMode(AuthMode.SIGN_UP)
                            currentStep = UnauthenticatedStep.AUTH
                        },
                        onSignIn = {
                            viewModel.markWelcomeSeen()
                            authViewModel.setAuthMode(AuthMode.LOGIN)
                            currentStep = UnauthenticatedStep.AUTH
                        }
                    )
                }

                UnauthenticatedStep.AUTH -> {
                    AuthScreen(
                        uiState = authUiState,
                        onSelectMode = authViewModel::setAuthMode,
                        onGoogleSignIn = authViewModel::signInWithGoogle,
                        onDismissError = authViewModel::clearError,
                        onBackToWelcome = {
                            authViewModel.clearError()
                            currentStep = UnauthenticatedStep.WELCOME
                        }
                    )
                }
            }
        }

        is AuthSessionState.Authenticated -> {
            val onboardingGate by viewModel.onboardingGateState.collectAsStateWithLifecycle()
            val isEditingOnboarding by viewModel.isEditingOnboarding.collectAsStateWithLifecycle()
            val onboardingInterview by viewModel.onboardingInterview.collectAsStateWithLifecycle()

            LaunchedEffect(auth.user.uid) {
                viewModel.markWelcomeSeen()
                viewModel.onAuthenticatedUserChanged(auth.user.uid, auth.user.displayName)
            }

            key(auth.user.uid) {
                when {
                    onboardingGate == OnboardingGateState.Loading -> {
                        KaloSplashScreen()
                    }
                    onboardingGate == OnboardingGateState.Required || isEditingOnboarding -> {
                        OnboardingScreen(
                            state = onboardingInterview,
                            onBack = viewModel::previousOnboardingStep,
                            onSignOutRequested = { authViewModel.signOut(context) },
                            onContinue = viewModel::nextOnboardingStep,
                            onSkip = viewModel::skipCurrentOnboardingStep,
                            onFinish = { viewModel.completePersonalizedOnboarding() },
                            onSelectSex = viewModel::selectOnboardingSex,
                            onAgeInputChange = viewModel::updateOnboardingAgeInput,
                            onStepAge = viewModel::stepOnboardingAge,
                            onSelectWeightUnit = viewModel::selectWeightInputUnit,
                            onWeightInputChange = viewModel::updateWeightInput,
                            onSelectHeightUnit = viewModel::selectHeightInputUnit,
                            onHeightCmChange = viewModel::updateHeightCmInput,
                            onHeightFtInChange = viewModel::updateHeightFtInInput,
                            onSelectFitnessGoal = viewModel::selectFitnessGoal,
                            onTargetWeightInputChange = viewModel::updateTargetWeightInput,
                            onStepTargetWeight = viewModel::stepTargetWeight,
                            onSelectActivityLevel = viewModel::selectActivityLevel,
                            onSelectWorkoutFrequency = viewModel::selectWorkoutFrequency,
                            onSelectEatingPreference = viewModel::selectEatingPreference,
                            onSelectDailyLifestyle = viewModel::selectDailyLifestyle
                        )
                    }
                    else -> {
                        AuthenticatedKaloApp(
                            viewModel = viewModel,
                            currentPrefs = currentPrefs,
                            authUser = auth.user,
                            onSignOut = { authViewModel.signOut(context) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KaloSplashScreen() {
    KaloGlassBackground(
        modifier = Modifier.testTag("splash_loading_screen")
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, glassBorderBrush()),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(84.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.kalotracker_icon_clean,
                        placeholder = ColorPainter(MaterialTheme.colorScheme.primaryContainer),
                        error = ColorPainter(MaterialTheme.colorScheme.primaryContainer),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp))
                    )
                }
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedKaloApp(
    viewModel: KaloViewModel,
    currentPrefs: UserPreferences,
    authUser: AuthUserProfile,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: KaloRoutes.DASHBOARD

    val selectedDashboardDate by viewModel.selectedDashboardDate.collectAsStateWithLifecycle()
    val dashboardMeals by viewModel.dashboardMeals.collectAsStateWithLifecycle()
    val dashboardTotals by viewModel.dashboardTotals.collectAsStateWithLifecycle()
    val selectedHistoryDate by viewModel.selectedHistoryDate.collectAsStateWithLifecycle()
    val historyMeals by viewModel.historyMeals.collectAsStateWithLifecycle()
    val historyStats by viewModel.historyStats.collectAsStateWithLifecycle()
    val historySearchQuery by viewModel.historySearchQuery.collectAsStateWithLifecycle()
    val loggedEpochDays by viewModel.loggedEpochDays.collectAsStateWithLifecycle()
    val scannerState by viewModel.scannerState.collectAsStateWithLifecycle()
    val selectedScanMealType by viewModel.selectedScanMealType.collectAsStateWithLifecycle()
    val draftMealState by viewModel.draftMealState.collectAsStateWithLifecycle()
    val userOnboardingProfile by viewModel.userOnboardingProfile.collectAsStateWithLifecycle()
    val recommendationsUiState by viewModel.recommendationsUiState.collectAsStateWithLifecycle()
    val proactiveInsight by viewModel.proactiveInsight.collectAsStateWithLifecycle()
    val kaloAiUiState by viewModel.kaloAiUiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val isMainTabRoute = currentRoute in listOf(
        KaloRoutes.DASHBOARD,
        KaloRoutes.SCANNER,
        KaloRoutes.HISTORY,
        KaloRoutes.SETTINGS
    )

    val kaloColors = LocalKaloColors.current
    val navContainerColor = kaloColors.navBarGlass
    val activeColor = MaterialTheme.colorScheme.primary
    val activeIndicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    fun navigateTopLevel(route: String) {
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    KaloGlassBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentRoute == KaloRoutes.DASHBOARD) {
                    ExtendedFloatingActionButton(
                        onClick = { navController.navigate(KaloRoutes.assistantRoute()) },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Open Kalo AI"
                            )
                        },
                        text = {
                            Text(
                                text = "Kalo AI",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        },
                        shape = RoundedCornerShape(28.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .border(1.dp, glassBorderBrush(topAlpha = 0.48f), RoundedCornerShape(28.dp))
                            .testTag("dashboard_kalo_ai_fab")
                    )
                }
            },
            bottomBar = {
                if (isMainTabRoute) {
                    Surface(
                        color = navContainerColor,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bottom_navigation_bar")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = kaloColors.glassBorderTop.copy(alpha = 0.22f)
                            )
                            NavigationBar(
                                containerColor = Color.Transparent,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                topLevelDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val label = stringResource(dest.labelRes)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        alwaysShowLabel = true,
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = activeColor,
                                            selectedTextColor = activeColor,
                                            indicatorColor = activeIndicatorColor,
                                            unselectedIconColor = inactiveColor,
                                            unselectedTextColor = inactiveColor
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = KaloRoutes.DASHBOARD,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                composable(KaloRoutes.DASHBOARD) {
                    DashboardScreen(
                        preferences = currentPrefs,
                        selectedDate = selectedDashboardDate,
                        loggedEpochDays = loggedEpochDays,
                        todayTotals = dashboardTotals,
                        todayMeals = dashboardMeals,
                        recommendationsState = recommendationsUiState,
                        proactiveInsight = proactiveInsight,
                        onSelectDate = viewModel::selectDashboardDate,
                        onProfileClick = { navigateTopLevel(KaloRoutes.SETTINGS) },
                        onMealClick = { mealId ->
                            viewModel.loadMealForEditing(mealId) {
                                navController.navigate(KaloRoutes.RESULT)
                            }
                        },
                        onScanFoodClick = {
                            navigateTopLevel(KaloRoutes.SCANNER)
                        },
                        onManualEntryClick = { mealType ->
                            viewModel.startManualMeal(
                                mealType = mealType,
                                dateEpochDay = selectedDashboardDate.toEpochDay()
                            )
                            navController.navigate(KaloRoutes.RESULT)
                        },
                        onQuickLogDish = { item, mealType ->
                            viewModel.addRecommendedDishToDiary(
                                dish = item.dish,
                                servingsMultiplier = item.suggestedServings,
                                mealType = mealType,
                                goalReason = item.goalReason,
                                onAdded = {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            "${item.dish.name} logged to ${mealType.label}"
                                        )
                                    }
                                }
                            )
                        },
                        onViewHistoryClick = {
                            viewModel.selectHistoryDate(selectedDashboardDate)
                            navigateTopLevel(KaloRoutes.HISTORY)
                        },
                        onExploreRecommendationsClick = {
                            navController.navigate(KaloRoutes.RECOMMENDATIONS)
                        },
                        onRecommendedDishClick = { foodId ->
                            navController.navigate(KaloRoutes.foodDetailRoute(foodId))
                        },
                        onOpenKaloAi = { initialPrompt ->
                            navController.navigate(KaloRoutes.assistantRoute(initialPrompt))
                        },
                        onDismissInsight = viewModel::dismissProactiveInsight,
                        onSaveCalorieGoal = viewModel::updateCalorieGoalQuick
                    )
                }

            composable(KaloRoutes.SCANNER) {
                ScannerScreen(
                    scannerState = scannerState,
                    selectedMealType = selectedScanMealType,
                    preferences = currentPrefs,
                    onSelectMealType = viewModel::selectScanMealType,
                    onPhotoSelected = viewModel::onPhotoSelected,
                    onClearPhoto = viewModel::clearScanner,
                    onAnalyzeFood = viewModel::analyzeSelectedFood,
                    onEditAnalyzed = {
                        viewModel.openAnalyzedResultForEditing {
                            navController.navigate(KaloRoutes.RESULT)
                        }
                    },
                    onLogMeal = {
                        viewModel.logScannedMeal {
                            navigateTopLevel(KaloRoutes.DASHBOARD)
                        }
                    },
                    onManualEntry = { imageUri ->
                        viewModel.startManualMeal(
                            mealType = selectedScanMealType,
                            dateEpochDay = KaloDate.today().toEpochDay(),
                            imageUri = imageUri
                        )
                        navController.navigate(KaloRoutes.RESULT)
                    }
                )
            }

            composable(KaloRoutes.HISTORY) {
                HistoryScreen(
                    selectedDate = selectedHistoryDate,
                    meals = historyMeals,
                    loggedEpochDays = loggedEpochDays,
                    historyStats = historyStats,
                    searchQuery = historySearchQuery,
                    preferences = currentPrefs,
                    onSelectDate = viewModel::selectHistoryDate,
                    onSearchQueryChange = viewModel::updateHistorySearchQuery,
                    onEditMeal = { mealId ->
                        viewModel.loadMealForEditing(mealId) {
                            navController.navigate(KaloRoutes.RESULT)
                        }
                    },
                    onDeleteMeal = viewModel::deleteMeal
                )
            }

            composable(KaloRoutes.SETTINGS) {
                SettingsScreen(
                    preferences = currentPrefs,
                    authUser = authUser,
                    onboardingProfile = userOnboardingProfile,
                    onSaveProfile = viewModel::updateProfile,
                    onEditPersonalGoals = viewModel::startEditingOnboardingFromProfile,
                    onUpdateMacros = viewModel::updateMacroRatios,
                    onUpdateWeightUnit = viewModel::updateWeightUnit,
                    onUpdateEnergyUnit = viewModel::updateEnergyUnit,
                    onUpdateThemeMode = viewModel::updateThemeMode,
                    onUpdateRemindersEnabled = viewModel::updateRemindersEnabled,
                    onUpdateReminderSchedule = viewModel::updateReminderSchedule,
                    onUpdateProactiveInsightsEnabled = viewModel::updateProactiveInsightsEnabled,
                    onClearAllMeals = viewModel::clearAllMeals,
                    onSignOut = onSignOut
                )
            }

            composable(KaloRoutes.RESULT) {
                ResultScreen(
                    draft = draftMealState,
                    preferences = currentPrefs,
                    onMealTypeChange = viewModel::updateDraftMealType,
                    onUpdateItem = viewModel::updateFoodItem,
                    onScaleItem = viewModel::scaleFoodItem,
                    onAddItem = viewModel::addEmptyFoodItem,
                    onRemoveItem = viewModel::removeFoodItem,
                    onSaveMeal = {
                        viewModel.saveDraftMeal {
                            val popped = navController.popBackStack(
                                route = KaloRoutes.DASHBOARD,
                                inclusive = false
                            )
                            if (!popped) {
                                navigateTopLevel(KaloRoutes.DASHBOARD)
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(KaloRoutes.RECOMMENDATIONS) {
                RecommendationsScreen(
                    uiState = recommendationsUiState,
                    preferences = currentPrefs,
                    onBack = { navController.popBackStack() },
                    onSelectCategory = viewModel::selectFoodCategory,
                    onSearchQueryChange = viewModel::updateFoodSearchQuery,
                    onToggleFavoritesOnly = viewModel::toggleFavoritesOnlyFilter,
                    onToggleFavoriteDish = viewModel::toggleFavoriteDish,
                    onOpenDishDetail = { foodId, defaultMealType ->
                        navController.navigate(KaloRoutes.foodDetailRoute(foodId, defaultMealType))
                    },
                    onAskKaloAi = {
                        navController.navigate(
                            KaloRoutes.assistantRoute("Recommend a Filipino meal within my remaining calories.")
                        )
                    }
                )
            }

            composable(
                route = KaloRoutes.ASSISTANT,
                arguments = listOf(
                    navArgument("prompt") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                val rawPrompt = entry.arguments?.getString("prompt")
                var consumedInitialPrompt by rememberSaveable(entry.id) { mutableStateOf(false) }

                LaunchedEffect(entry.id) {
                    if (!consumedInitialPrompt && !rawPrompt.isNullOrBlank()) {
                        consumedInitialPrompt = true
                        val decodedPrompt = Uri.decode(rawPrompt)
                        viewModel.startNewChatConversation()
                        viewModel.sendChatMessage(decodedPrompt)
                    } else if (rawPrompt.isNullOrBlank()) {
                        viewModel.ensureActiveOrLatestChatSession()
                    }
                }

                KaloAiScreen(
                    uiState = kaloAiUiState,
                    preferences = currentPrefs,
                    onBack = { navController.popBackStack() },
                    onInputTextChange = viewModel::updateChatInputText,
                    onSendMessage = { overrideText -> viewModel.sendChatMessage(overrideText) },
                    onRetryMessage = viewModel::retryChatMessage,
                    onNewChat = viewModel::startNewChatConversation,
                    onSelectSession = viewModel::selectChatSession,
                    onDeleteSession = viewModel::deleteChatSession,
                    onClearAllHistory = viewModel::clearAllChatHistory,
                    onOpenDishDetail = { foodId ->
                        navController.navigate(KaloRoutes.foodDetailRoute(foodId))
                    },
                    onConfirmDishLogFromCard = { item, mealType ->
                        viewModel.addRecommendedDishToDiary(
                            dish = item.dish,
                            servingsMultiplier = item.suggestedServings,
                            mealType = mealType,
                            goalReason = item.goalReason,
                            onAdded = {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        "${item.dish.name} added to ${mealType.label} diary"
                                    )
                                }
                            }
                        )
                    },
                    onConfirmPendingAction = { msgId, action ->
                        viewModel.confirmPendingMealLog(msgId, action) { feedback ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(feedback)
                            }
                        }
                    },
                    onVoiceError = { message ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(message)
                        }
                    }
                )
            }

            composable(
                route = KaloRoutes.FOOD_DETAIL,
                arguments = listOf(
                    navArgument("foodId") { type = NavType.StringType },
                    navArgument("mealType") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                val foodId = entry.arguments?.getString("foodId").orEmpty()
                val rawMealType = entry.arguments?.getString("mealType")
                val initialMealType = rawMealType?.let { MealType.fromLabel(it) }
                val matchedItem = recommendationsUiState.allRankedDishes.firstOrNull { it.dish.id == foodId }
                if (matchedItem != null) {
                    FoodDetailScreen(
                        item = matchedItem,
                        goalLabel = recommendationsUiState.goalLabel,
                        initialMealType = initialMealType,
                        preferences = currentPrefs,
                        onBack = { navController.popBackStack() },
                        onToggleFavorite = { viewModel.toggleFavoriteDish(matchedItem.dish.id) },
                        onAddToDiary = { servings, mealType ->
                            viewModel.addRecommendedDishToDiary(
                                dish = matchedItem.dish,
                                servingsMultiplier = servings,
                                mealType = mealType,
                                goalReason = matchedItem.goalReason,
                                onAdded = {
                                    navController.popBackStack()
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            "${matchedItem.dish.name} added to ${mealType.label} diary"
                                        )
                                    }
                                }
                            )
                        }
                    )
                } else {
                    LaunchedEffect(foodId) {
                        navController.popBackStack()
                    }
                }
            }
        }
    }
    }
}
