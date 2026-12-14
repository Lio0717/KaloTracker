package com.example

import android.app.Application
import com.example.data.local.database.KaloTrackerDatabase
import com.example.data.local.datastore.UserPreferencesDataStore
import com.example.data.remote.GeminiNutritionService
import com.example.data.remote.KaloAiAssistantService
import com.example.data.repository.KaloRepository

class KaloApplication : Application() {
    val database: KaloTrackerDatabase by lazy { KaloTrackerDatabase.getInstance(this) }
    val preferencesDataStore: UserPreferencesDataStore by lazy { UserPreferencesDataStore(this) }
    val geminiNutritionService: GeminiNutritionService by lazy { GeminiNutritionService(this) }
    val kaloAiAssistantService: KaloAiAssistantService by lazy { KaloAiAssistantService(this) }
    val repository: KaloRepository by lazy {
        KaloRepository(
            mealDao = database.mealDao(),
            userProfileDao = database.userProfileDao(),
            userOnboardingDao = database.userOnboardingDao(),
            favoriteFoodDao = database.favoriteFoodDao(),
            chatDao = database.chatDao(),
            preferencesDataStore = preferencesDataStore,
            geminiService = geminiNutritionService,
            kaloAiService = kaloAiAssistantService
        )
    }
}
