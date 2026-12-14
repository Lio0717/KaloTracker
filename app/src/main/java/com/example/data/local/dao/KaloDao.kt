package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.ChatSessionEntity
import com.example.data.local.entity.FavoriteFoodEntity
import com.example.data.local.entity.FoodItemEntity
import com.example.data.local.entity.MealEntity
import com.example.data.local.entity.MealWithItems
import com.example.data.local.entity.UserOnboardingEntity
import com.example.data.local.entity.UserProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("DELETE FROM user_profile")
    suspend fun clearProfile()
}

@Dao
interface UserOnboardingDao {
    @Query("SELECT * FROM user_onboarding_profiles WHERE uid = :uid")
    fun observeOnboardingProfile(uid: String): Flow<UserOnboardingEntity?>

    @Query("SELECT * FROM user_onboarding_profiles WHERE uid = :uid")
    suspend fun getOnboardingProfile(uid: String): UserOnboardingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOnboardingProfile(profile: UserOnboardingEntity)

    @Query("DELETE FROM user_onboarding_profiles WHERE uid = :uid")
    suspend fun deleteOnboardingProfile(uid: String)
}

@Dao
interface FavoriteFoodDao {
    @Query("SELECT foodId FROM favorite_foods WHERE uid = :uid ORDER BY addedAt DESC")
    fun observeFavoriteFoodIds(uid: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(favorite: FavoriteFoodEntity)

    @Query("DELETE FROM favorite_foods WHERE uid = :uid AND foodId = :foodId")
    suspend fun deleteFavorite(uid: String, foodId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_foods WHERE uid = :uid AND foodId = :foodId)")
    suspend fun isFavorite(uid: String, foodId: String): Boolean
}

@Dao
interface MealDao {
    @Transaction
    @Query("SELECT * FROM meals WHERE dateEpochDay = :epochDay ORDER BY timestamp DESC")
    fun observeMealsForDate(epochDay: Long): Flow<List<MealWithItems>>

    @Transaction
    @Query("SELECT * FROM meals ORDER BY dateEpochDay DESC, timestamp DESC")
    fun observeAllMeals(): Flow<List<MealWithItems>>

    @Query("SELECT DISTINCT dateEpochDay FROM meals ORDER BY dateEpochDay DESC")
    fun observeLoggedEpochDays(): Flow<List<Long>>

    @Transaction
    @Query("SELECT * FROM meals WHERE id = :mealId")
    suspend fun getMealById(mealId: Long): MealWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: MealEntity): Long

    @Update
    suspend fun updateMeal(meal: MealEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodItems(items: List<FoodItemEntity>)

    @Query("DELETE FROM food_items WHERE mealId = :mealId")
    suspend fun deleteFoodItemsForMeal(mealId: Long)

    @Query("DELETE FROM meals WHERE id = :mealId")
    suspend fun deleteMealById(mealId: Long)

    @Query("DELETE FROM meals")
    suspend fun deleteAllMeals()

    @Transaction
    suspend fun saveMealWithItems(meal: MealEntity, items: List<FoodItemEntity>): Long {
        val mealId = if (meal.id == 0L) {
            insertMeal(meal)
        } else {
            updateMeal(meal)
            deleteFoodItemsForMeal(meal.id)
            meal.id
        }
        val boundItems = items.map { it.copy(id = 0L, mealId = mealId) }
        if (boundItems.isNotEmpty()) {
            insertFoodItems(boundItems)
        }
        return mealId
    }
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_sessions WHERE uid = :uid ORDER BY updatedAt DESC")
    fun observeSessions(uid: String): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE uid = :uid ORDER BY updatedAt DESC")
    suspend fun getSessions(uid: String): List<ChatSessionEntity>

    @Query("SELECT * FROM chat_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: Long): ChatSessionEntity?

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    fun observeMessages(sessionId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    suspend fun getMessages(sessionId: Long): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChatSessionEntity): Long

    @Query("UPDATE chat_sessions SET title = :title, lastMessagePreview = :preview, updatedAt = :updatedAt WHERE id = :sessionId")
    suspend fun updateSessionSummary(sessionId: Long, title: String, preview: String, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("UPDATE chat_messages SET pendingActionJson = :pendingActionJson WHERE id = :messageId")
    suspend fun updateMessagePendingAction(messageId: Long, pendingActionJson: String?)

    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: Long)

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId AND uid = :uid")
    suspend fun deleteSession(sessionId: Long, uid: String)

    @Query("DELETE FROM chat_sessions WHERE uid = :uid")
    suspend fun deleteAllSessionsForUser(uid: String)
}

