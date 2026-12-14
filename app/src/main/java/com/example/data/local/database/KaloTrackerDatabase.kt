package com.example.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.ChatDao
import com.example.data.local.dao.FavoriteFoodDao
import com.example.data.local.dao.MealDao
import com.example.data.local.dao.UserOnboardingDao
import com.example.data.local.dao.UserProfileDao
import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.ChatSessionEntity
import com.example.data.local.entity.FavoriteFoodEntity
import com.example.data.local.entity.FoodItemEntity
import com.example.data.local.entity.MealEntity
import com.example.data.local.entity.UserOnboardingEntity
import com.example.data.local.entity.UserProfileEntity

@Database(
    entities = [
        UserProfileEntity::class,
        UserOnboardingEntity::class,
        MealEntity::class,
        FoodItemEntity::class,
        FavoriteFoodEntity::class,
        ChatSessionEntity::class,
        ChatMessageEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class KaloTrackerDatabase : RoomDatabase() {
    abstract fun mealDao(): MealDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun userOnboardingDao(): UserOnboardingDao
    abstract fun favoriteFoodDao(): FavoriteFoodDao
    abstract fun chatDao(): ChatDao

    companion object {
        @Volatile
        private var INSTANCE: KaloTrackerDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_onboarding_profiles` (
                        `uid` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `biologicalSex` TEXT NOT NULL,
                        `age` INTEGER NOT NULL,
                        `heightCm` REAL NOT NULL,
                        `currentWeightKg` REAL NOT NULL,
                        `targetWeightKg` REAL,
                        `weightInputUnit` TEXT NOT NULL,
                        `heightInputUnit` TEXT NOT NULL,
                        `fitnessGoal` TEXT NOT NULL,
                        `activityLevel` TEXT NOT NULL,
                        `workoutFrequency` TEXT NOT NULL,
                        `eatingPreference` TEXT NOT NULL,
                        `dailyLifestyle` TEXT NOT NULL,
                        `calculatedBmr` INTEGER NOT NULL,
                        `calculatedTdee` INTEGER NOT NULL,
                        `dailyCalorieTarget` INTEGER NOT NULL,
                        `onboardingCompleted` INTEGER NOT NULL,
                        `currentStepIndex` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`uid`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `favorite_foods` (
                        `uid` TEXT NOT NULL,
                        `foodId` TEXT NOT NULL,
                        `addedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`uid`, `foodId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_favorite_foods_uid` ON `favorite_foods` (`uid`)"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chat_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uid` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `lastMessagePreview` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_chat_sessions_uid` ON `chat_sessions` (`uid`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_chat_sessions_updatedAt` ON `chat_sessions` (`updatedAt`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chat_messages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sessionId` INTEGER NOT NULL,
                        `uid` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `recommendedDishIdsJson` TEXT NOT NULL,
                        `pendingActionJson` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `isError` INTEGER NOT NULL,
                        FOREIGN KEY(`sessionId`) REFERENCES `chat_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_chat_messages_sessionId` ON `chat_messages` (`sessionId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_chat_messages_uid` ON `chat_messages` (`uid`)"
                )
            }
        }

        fun getInstance(context: Context): KaloTrackerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KaloTrackerDatabase::class.java,
                    "kalotracker_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
