package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ActivityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityEntity): Long

    @Update
    suspend fun updateActivity(activity: ActivityEntity)

    @Query("DELETE FROM activities WHERE id = :activityId")
    suspend fun deleteActivityById(activityId: Long)

    @Query("SELECT * FROM activities WHERE id = :activityId LIMIT 1")
    suspend fun getActivityById(activityId: Long): ActivityEntity?

    @Query("SELECT * FROM activities WHERE userId = :userId ORDER BY timestamp DESC")
    fun observeActivitiesForUser(userId: Long): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities WHERE userId = :userId AND dateKey = :dateKey ORDER BY timestamp DESC")
    suspend fun getActivitiesForUserAndDate(userId: Long, dateKey: String): List<ActivityEntity>

    @Query("SELECT * FROM activities WHERE userId = :userId AND dateKey = :dateKey ORDER BY timestamp DESC")
    fun observeActivitiesForUserAndDate(userId: Long, dateKey: String): Flow<List<ActivityEntity>>
}
