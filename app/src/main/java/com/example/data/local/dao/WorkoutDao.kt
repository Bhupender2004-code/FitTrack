package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.WorkoutEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Update
    suspend fun updateWorkout(workout: WorkoutEntity)

    @Query("SELECT * FROM workouts WHERE activityId = :activityId LIMIT 1")
    suspend fun getWorkoutByActivityId(activityId: Long): WorkoutEntity?

    @Query("DELETE FROM workouts WHERE activityId = :activityId")
    suspend fun deleteByActivityId(activityId: Long)

    @Query("SELECT * FROM workouts WHERE userId = :userId ORDER BY completedAt DESC")
    fun observeWorkoutsForUser(userId: Long): Flow<List<WorkoutEntity>>

    @Query("SELECT * FROM workouts WHERE userId = :userId AND dateKey IN (:dateKeys) ORDER BY completedAt DESC")
    fun observeWorkoutsForDates(userId: Long, dateKeys: List<String>): Flow<List<WorkoutEntity>>
}
