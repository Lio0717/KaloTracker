# KaloTracker

**KaloTracker** is a native Android calorie-tracking and nutrition app
built with **Kotlin** and **Jetpack Compose (Material 3)**. It combines
daily calorie and macronutrient logging, Gemini-powered multimodal food
photo scanning, goal-personalized Filipino *lutong bahay* meal
recommendations, and **Kalo AI**---a context-aware nutrition coach
powered by Firebase AI Logic.

## Features

### Home Nutrition Dashboard

-   Visual calorie ring showing consumed versus remaining daily energy.
-   Protein, carbohydrate, and fat glass tiles.
-   Weekly date switcher and inline calorie-goal editing.
-   Logged meal cards and toggleable proactive Kalo AI insights.

### AI Meal Photo Scanner

-   Capture meal photos with CameraX or select images using the Android
    Photo Picker, which avoids requesting broad media-library
    permissions.
-   Analyze food items through Firebase AI Logic
    (`GeminiNutritionService`) and receive structured JSON estimates,
    including:
    -   Calories, protein, carbohydrates, and fat
    -   Serving size in grams
    -   Preparation assumptions
    -   Confidence notes
-   Review and scale portions, edit detected items, or enter meals
    manually before saving them to the diary.

### Kalo AI Assistant

-   Conversational nutrition and everyday coach
    (`KaloAiAssistantService`) with streaming responses.
-   Voice input through `RecognizerIntent`, suggested prompts, and
    persistent per-user conversation history stored in Room.
-   Uses controlled function calling to ground responses in live user
    data:
    -   `GetDailyNutritionSummary`
    -   `GetUserNutritionProfile`
    -   `GetLoggedMeals`
    -   `GetRemainingCalories`
    -   `GetFoodRecommendations`
    -   `CalculateNutritionProgress`
    -   `PrepareMealLogConfirmation`
-   Recommends budget-friendly or goal-aligned Filipino dishes.
-   Presents explicit **Confirm & Log** cards so meals are never logged
    without user confirmation.

### Recommended Filipino Lutong Bahay

-   Curated Filipino dish catalog ranked by fitness goal, calorie
    budget, and eating preferences.
-   Category filters, search, and favorites.
-   Detailed nutrition breakdowns and serving-adjusted meal logging.

### Meal History & Analytics

-   Browse previous days and search logged meals.
-   Inspect daily calorie and macronutrient adherence.
-   Edit or delete meal entries.

### Personalized Onboarding & Preferences

-   Multi-step onboarding that calculates BMR, TDEE, and daily calorie
    targets from body metrics, activity level, and fitness goals.
-   Google Sign-In using Jetpack Credential Manager and Firebase
    Authentication.
-   Light, Dark, and System Default themes.
-   kcal / kJ and metric / imperial unit preferences.
-   Customizable macronutrient ratios.
-   Scheduled meal reminder notifications.

## Tech Stack

  --------------------------------------------------------------------------
  Area                                Technologies
  ----------------------------------- --------------------------------------
  Language and UI                     Kotlin, Jetpack Compose, Material
                                      Design 3, Navigation Compose

  Architecture                        MVVM (`KaloViewModel`,
                                      `AuthViewModel`), Repository pattern,
                                      Kotlin Coroutines, StateFlow

  AI and backend                      Firebase AI Logic
                                      (`com.google.firebase:firebase-ai`),
                                      Firebase App Check (Play Integrity /
                                      Debug), Firebase Authentication

  Authentication                      AndroidX Credential Manager
                                      (`credentials`,
                                      `credentials-play-services-auth`,
                                      `googleid`)

  Local persistence                   Room (`KaloTrackerDatabase` v4 with
                                      migrations), Jetpack DataStore
                                      Preferences

  Camera and media                    CameraX (`camera-core`,
                                      `camera-camera2`, `camera-lifecycle`,
                                      `camera-view`), Coil

  Serialization and testing           kotlinx.serialization, JUnit 4,
                                      Robolectric, Compose UI Test,
                                      Coroutines Test
  --------------------------------------------------------------------------

## Project Structure

``` text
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
│       │   │   ├── navigation/           # KaloNavigation and app routes
│       │   │   ├── ui/                   # Compose screens: dashboard, scanner, result, assistant,
│       │   │   │                         # history, recommendations, settings, onboarding, auth, welcome
│       │   │   └── viewmodel/            # KaloViewModel and AuthViewModel
│       │   └── res/                      # Drawables, adaptive icons, strings, themes
│       └── test/java/com/example/        # JVM unit and Robolectric tests
├── docs/
│   └── KALO_AI_SETUP.md                  # Firebase AI Logic, App Check, and tool-calling guide
├── gradle/libs.versions.toml             # Centralized dependency catalog
└── build.gradle.kts
```

## Getting Started

### Prerequisites

-   Android Studio (Ladybug or newer recommended)
-   JDK 11 or higher
-   Android SDK:
    -   `minSdk`: 24
    -   `targetSdk`: 36
    -   `compileSdk`: 36.1

### Firebase Setup

KaloTracker authenticates Gemini requests through **Firebase AI Logic**
and **Firebase App Check**. You do not need to place a Gemini API key in
a `.env` file or source files.

1.  Add your Firebase project's `google-services.json` file to
    `app/google-services.json`.
2.  In the Firebase Console, make sure the following services are
    enabled and configured:
    -   **Firebase Authentication:** Enable the Google Sign-In provider
        and register the Android app's SHA-1 and SHA-256 fingerprints.
    -   **Firebase AI Logic:** Enable the Gemini Developer API.
    -   **Firebase App Check:** Configure Play Integrity for release
        builds and the Debug provider for local development.
3.  Follow [`docs/KALO_AI_SETUP.md`](docs/KALO_AI_SETUP.md) for detailed
    Firebase Console, App Check, and tool-calling configuration
    instructions.

> **Important:** Keep `google-services.json` and other project
> configuration files out of public repositories when they contain
> project-specific configuration. Apply the appropriate repository and
> Firebase security settings for your project.

### Build and Run

From the project root, run:

``` bash
# Build a debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew :app:testDebugUnitTest
```

On Windows, use the Gradle wrapper batch file:

``` bat
gradlew.bat assembleDebug
gradlew.bat :app:testDebugUnitTest
```

To install and run the app, open the project in Android Studio, allow
Gradle to sync, connect an Android device or start an emulator, and use
**Run**.

## Permissions Used

  -----------------------------------------------------------------------
  Permission                          Purpose
  ----------------------------------- -----------------------------------
  `INTERNET` / `ACCESS_NETWORK_STATE` Firebase Authentication, Firebase
                                      App Check, and Firebase AI Logic
                                      food-analysis and chat requests

  `CAMERA`                            Capturing meal photos directly in
                                      the Food Scanner

  `POST_NOTIFICATIONS`                Optional scheduled meal reminders
  -----------------------------------------------------------------------

The Android Photo Picker is used for selecting existing images without
requesting broad media-library access.

## Nutritional Disclaimer

AI-generated nutritional values from meal photos or chat are visual
estimates intended for general wellness awareness. They are not
laboratory measurements and should not be treated as professional
medical or dietary advice. Actual nutrition may vary with ingredients,
portion sizes, preparation methods, and recipes.
