KaloTracker
KaloTracker KALOTRACKER is a native Android calorie-tracking and nutrition app built with Kotlin and Jetpack Compose (Material 3). It combines daily calorie and macronutrient logging, Gemini multimodal food photo scanning, goal-personalized Filipino Lutong Bahay meal recommendations, and Kalo AI, a context-aware nutrition coach powered by Firebase AI Logic.
Features
Home Nutrition Dashboard
Visual calorie ring showing consumed vs. remaining daily energy, alongside protein, carbohydrate, and fat glass tiles.
Weekly date switcher, inline calorie goal editing, logged meal cards, and toggleable proactive Kalo AI insights.
AI Meal Photo Scanner
Snap meal photos with CameraX or select images using the zero-permission Android Photo Picker.
Analyzes food items via Firebase AI Logic (GeminiNutritionService) into structured JSON estimates (calories, protein, carbs, fat, serving grams, preparation assumptions, and confidence notes).
Review, scale portions, edit items, or enter meals manually before saving to your diary.
Kalo AI Assistant
Conversational nutrition and everyday coach (KaloAiAssistantService) with streaming responses, voice input (RecognizerIntent), suggested prompts, and persistent per-user conversation history stored in Room.
Grounded in live user data through controlled function calling (GetDailyNutritionSummary, GetUserNutritionProfile, GetLoggedMeals, GetRemainingCalories, GetFoodRecommendations, CalculateNutritionProgress, and PrepareMealLogConfirmation).
Recommends budget-friendly or goal-aligned Filipino dishes and stages explicit Confirm & Log cards so meals are never logged without confirmation.
Recommended Filipino Lutong Bahay
Curated Filipino dish catalog ranked by your fitness goal, calorie budget, and eating preferences, with category filters, search, favorites, detailed nutrition breakdowns, and serving-adjusted logging.
Meal History & Analytics
Browse past days, search logged meals, inspect daily calorie and macro adherence, and edit or delete entries.
Personalized Onboarding & Preferences
Multi-step onboarding computing BMR, TDEE, and daily calorie targets from body metrics, activity level, and fitness goals.
Google Sign-In via Jetpack Credential Manager and Firebase Authentication.
Light, Dark, and System Default themes, kcal / kJ and metric / imperial units, customizable macro ratios, and scheduled meal reminder notifications.
Tech Stack
Language & UI: Kotlin, Jetpack Compose, Material Design 3, Navigation Compose
Architecture: MVVM (KaloViewModel, AuthViewModel) with Repository pattern, Kotlin Coroutines, and StateFlow
AI & Backend Services: Firebase AI Logic (com.google.firebase:firebase-ai), Firebase App Check (PlayIntegrity / Debug), Firebase Authentication
Authentication: AndroidX Credential Manager (credentials, credentials-play-services-auth, googleid)
Local Persistence: Room (KaloTrackerDatabase v4 with migrations) & Jetpack DataStore Preferences
Camera & Media: CameraX (camera-core, camera-camera2, camera-lifecycle, camera-view), Coil
Serialization & Testing: kotlinx.serialization, JUnit 4, Robolectric, Compose UI Test, Coroutines Test
Project Structure
Text
├── app/
│   ├── google-services.json              # Firebase configuration
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/
│       │   │   ├── KaloApplication.kt
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/
│       │   │   │   ├── local/            # Room entities, DAOs, DB v4, DataStore, image storage
│       │   │   │   ├── notifications/    # Meal reminder scheduling & receiver
│       │   │   │   ├── remote/           # GeminiNutritionService, KaloAiAssistantService, App Check
│       │   │   │   └── repository/       # KaloRepository
│       │   │   ├── domain/model/         # Nutrition models, FilipinoFoodCatalog, Kalo AI tools, insights
│       │   │   ├── navigation/           # KaloNavigation & app routes
│       │   │   ├── ui/                   # Compose screens (dashboard, scanner, result, assistant, history, recommendations, settings, onboarding, auth, welcome)
│       │   │   └── viewmodel/            # KaloViewModel & AuthViewModel
│       │   └── res/                      # Drawables, adaptive icons, strings, themes
│       └── test/java/com/example/        # JVM unit & Robolectric tests
├── docs/
│   └── KALO_AI_SETUP.md                  # Detailed Firebase AI Logic, App Check, & tool-calling guide
├── gradle/libs.versions.toml             # Centralized dependency catalog
└── build.gradle.kts
Getting Started
Prerequisites
Android Studio (Ladybug or newer recommended)
JDK 11 or higher
Android SDK: minSdk 24, targetSdk 36, compileSdk 36.1
Firebase Setup
KaloTracker authenticates Gemini requests through Firebase AI Logic and Firebase App Check—no Gemini API key needs to be placed in .env or source files.
Place your project's google-services.json in app/google-services.json.
In the Firebase Console, ensure the following are enabled for your project:
Authentication (Google Sign-In provider + Android SHA-1/SHA-256 fingerprints)
Firebase AI Logic (Gemini Developer API)
Firebase App Check (Play Integrity for release builds and Debug provider for local development)
See docs/KALO_AI_SETUP.md for detailed Firebase Console and App Check configuration notes.
Build & Run
Bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew :app:testDebugUnitTest
Permissions Used
Permission	Purpose
INTERNET / ACCESS_NETWORK_STATE	Firebase Auth, Firebase App Check, and Firebase AI Logic food analysis / chat requests
CAMERA	Capturing meal photos directly in the Food Scanner
POST_NOTIFICATIONS	Optional scheduled meal logging reminders
Nutritional Disclaimer
AI nutritional values generated from meal photos or chat are visual estimates for general wellness awareness—not laboratory measurements or professional medical or dietary advice.
