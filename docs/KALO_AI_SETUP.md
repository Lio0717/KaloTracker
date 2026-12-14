# Kalo AI Setup & Architecture Guide

Kalo AI is KaloTracker's context-aware personal nutrition assistant built with **Firebase AI Logic (`Firebase.ai`)** and **Firebase App Check**, backed by local **Room** persistence (`KaloTrackerDatabase` v4) and **UserPreferencesDataStore**.

---

## 1. Zero-Key Secure Backend Configuration

Kalo AI uses **Firebase AI Logic** (`com.google.firebase:firebase-ai`) with `gemini-3.8-flash` and **Firebase App Check** (`DebugAppCheckProviderFactory` in debug builds, `PlayIntegrityAppCheckProviderFactory` in release builds).

- **No LLM API key is embedded in the APK or `BuildConfig`.**
- Firebase Project ID (`app/google-services.json`): `gen-lang-client-0236955154`
- Initialized in `MainActivity.kt` via `FirebaseApp.initializeApp(this)` and `Firebase.appCheck.installAppCheckProviderFactory(...)`.

### Firebase Console Verification Steps
1. Open the Firebase Console for project **`gen-lang-client-0236955154`**.
2. Navigate to **AI Logic** (or Gemini Developer API in Firebase) and verify the Gemini API provider is enabled.
3. Navigate to **App Check** and ensure Android **Play Integrity** (for release) and **Debug Provider** tokens (for physical/emulator debug testing, printed in Logcat as `DebugAppCheckProvider`) are registered.
4. For production scaling or custom routing, you can replace `KaloAiAssistantService` with a lightweight Cloud Run / Cloud Functions proxy endpoint authenticated via Firebase Auth ID Tokens (`FirebaseAuth.getInstance().currentUser?.getIdToken(false)`) while keeping the same domain contract.

---

## 2. Controlled Function Calling & Data Grounding

`KaloAiAssistantService` registers 7 explicit `FunctionDeclaration` tools executed against live user state via `KaloAiToolExecutor`:

| Tool Name | Purpose |
| :--- | :--- |
| `GetDailyNutritionSummary` | Consumed vs. remaining calories, protein, carbs, fat, and progress % for today or past day offsets. |
| `GetUserNutritionProfile` | Reads `OnboardingProfile` + `UserPreferences` (BMR, TDEE, age, weight, height, target weight, dietary preference) and explicitly flags missing fields (`profileComplete = false`) so the AI never fabricates body metrics. |
| `GetLoggedMeals` | Retrieves actual logged meals and food items over `1..14` recent days. |
| `GetRemainingCalories` | Computes live calorie & macro headroom and categorizes remaining budget status. |
| `GetFoodRecommendations` | Queries `FilipinoFoodCatalog` + `FilipinoFoodRecommendationEngine` with filters for `mealSlot`, `budgetStyle` (`"cheap"`/`"budget"`/`"tipid"`), `maxCalories`, `category`, and keyword `query`, returning grounded Lutong Bahay dish cards. |
| `CalculateNutritionProgress` | Computes 7-day averages, consecutive logging streak, on-target days, over-target days, low-protein days, and target-weight delta. |
| `PrepareMealLogConfirmation` | Stages an explicit `PendingMealLogAction` card in the chat UI (`Confirm & Log`) so Kalo AI **never** mutates user records without explicit user confirmation. |

---

## 3. Persistent Chat History (Room v4)

- `KaloTrackerDatabase` (`version = 4`) adds:
  - `chat_sessions` (`ChatSessionEntity`): `id`, `uid`, `title`, `lastMessagePreview`, `createdAt`, `updatedAt`.
  - `chat_messages` (`ChatMessageEntity`): `id`, `sessionId` (FK `CASCADE`), `role`, `content`, `recommendedDishIdsCsv`, `pendingActionSerialized`, `createdAt`, `isError`.
- Automated migration `MIGRATION_3_4` creates both tables and indexes cleanly without wiping existing meal logs or onboarding profiles.
- Multi-turn context (up to the last 14 non-error messages in the active session) is passed to `model.startChat(history)` for natural follow-up conversations (e.g., *"Give me a cheaper alternative"*).

---

## 4. Proactive Insights & Voice Input

- **Proactive Insights (`ProactiveInsightEngine`)**: Evaluates low remaining calories (`1..380 kcal`), evening summaries (`>= 19:00`), 7-day protein/calorie trends, and after-meal check-ins. Users can dismiss banners anytime or opt out completely via **Profile & Settings -> Preferences & Reminders -> Proactive Kalo AI Insights**.
- **Voice Input**: Uses Android `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` via `ActivityResultContracts.StartActivityForResult()`, requiring no extra `RECORD_AUDIO` permission and falling back gracefully if no speech recognizer is installed.

---

## 5. Manual QA & Unit Testing Checklist

- Run JVM unit tests:
  ```bash
  gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"
  ```
- Manual on-device checks:
  1. Launch Home Dashboard -> tap **Kalo AI** card or floating button -> test all 6 suggested question chips.
  2. Test incomplete-profile prompt (fresh account before completing body stats) -> verify Kalo AI asks for missing info rather than guessing.
  3. Ask *"What should I eat for dinner?"*, then follow up *"Give me a cheaper alternative"* -> verify Filipino Lutong Bahay cards render and tap **Log this meal** / confirm via `Confirm & Log`.
  4. Reopen Kalo AI -> open **Chat History** sheet -> verify persistence across navigation and test delete / new chat / clear all.
  5. Toggle **Proactive Kalo AI Insights** in Profile & Settings -> verify dashboard banner visibility updates immediately.
