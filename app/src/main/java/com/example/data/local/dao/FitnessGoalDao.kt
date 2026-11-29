package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.FitnessGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FitnessGoalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: FitnessGoalEntity)

    @Query("SELECT * FROM fitness_goals WHERE userId = :userId LIMIT 1")
    suspend fun getGoalForUser(userId: Long): FitnessGoalEntity?

    @Query("SELECT * FROM fitness_goals WHERE userId = :userId LIMIT 1")
    fun observeGoalForUser(userId: Long): Flow<FitnessGoalEntity?>
}
