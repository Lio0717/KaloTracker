package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val calorieGoal: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_onboarding_profiles")
data class UserOnboardingEntity(
    @PrimaryKey val uid: String,
    val displayName: String,
    val biologicalSex: String,
    val age: Int,
    val heightCm: Double,
    val currentWeightKg: Double,
    val targetWeightKg: Double?,
    val weightInputUnit: String,
    val heightInputUnit: String,
    val fitnessGoal: String,
    val activityLevel: String,
    val workoutFrequency: String,
    val eatingPreference: String,
    val dailyLifestyle: String,
    val calculatedBmr: Int,
    val calculatedTdee: Int,
    val dailyCalorieTarget: Int,
    val onboardingCompleted: Boolean,
    val currentStepIndex: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "meals",
    indices = [Index(value = ["dateEpochDay"])]
)
data class MealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mealType: String,
    val dateEpochDay: Long,
    val timestamp: Long,
    val totalCalories: Int,
    val totalProtein: Double,
    val totalCarbs: Double,
    val totalFat: Double,
    val imageUri: String?,
    val confidenceNote: String,
    val assumptionsJson: String
)

@Entity(
    tableName = "food_items",
    foreignKeys = [
        ForeignKey(
            entity = MealEntity::class,
            parentColumns = ["id"],
            childColumns = ["mealId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["mealId"])]
)
data class FoodItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mealId: Long,
    val name: String,
    val servingGrams: Double,
    val calories: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double
)

data class MealWithItems(
    @Embedded val meal: MealEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "mealId"
    )
    val items: List<FoodItemEntity>
)

@Entity(
    tableName = "favorite_foods",
    primaryKeys = ["uid", "foodId"],
    indices = [Index(value = ["uid"])]
)
data class FavoriteFoodEntity(
    val uid: String,
    val foodId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_sessions",
    indices = [
        Index(value = ["uid"]),
        Index(value = ["updatedAt"])
    ]
)
data class ChatSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uid: String,
    val title: String,
    val lastMessagePreview: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sessionId"]),
        Index(value = ["uid"])
    ]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val uid: String,
    val role: String,
    val content: String,
    val recommendedDishIdsJson: String = "[]",
    val pendingActionJson: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isError: Boolean = false
)

