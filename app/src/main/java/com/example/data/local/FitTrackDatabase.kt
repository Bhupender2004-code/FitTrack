package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.ActivityDao
import com.example.data.local.dao.FitnessGoalDao
import com.example.data.local.dao.ProgressRecordDao
import com.example.data.local.dao.UserDao
import com.example.data.local.dao.WorkoutDao
import com.example.data.local.entity.ActivityEntity
import com.example.data.local.entity.FitnessGoalEntity
import com.example.data.local.entity.ProgressRecordEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WorkoutEntity

@Database(
    entities = [
        UserEntity::class,
        ActivityEntity::class,
        WorkoutEntity::class,
        FitnessGoalEntity::class,
        ProgressRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FitTrackDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun activityDao(): ActivityDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun fitnessGoalDao(): FitnessGoalDao
    abstract fun progressRecordDao(): ProgressRecordDao

    companion object {
        @Volatile
        private var INSTANCE: FitTrackDatabase? = null

        fun getInstance(context: Context): FitTrackDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FitTrackDatabase::class.java,
                    "fittrack_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
