package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.ProgressRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressRecordDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: ProgressRecordEntity)

    @Query("SELECT * FROM progress_records WHERE userId = :userId AND dateKey = :dateKey LIMIT 1")
    suspend fun getRecord(userId: Long, dateKey: String): ProgressRecordEntity?

    @Query("SELECT * FROM progress_records WHERE userId = :userId AND dateKey = :dateKey LIMIT 1")
    fun observeRecord(userId: Long, dateKey: String): Flow<ProgressRecordEntity?>

    @Query("SELECT * FROM progress_records WHERE userId = :userId ORDER BY dateKey ASC")
    fun observeAllRecords(userId: Long): Flow<List<ProgressRecordEntity>>

    @Query("SELECT * FROM progress_records WHERE userId = :userId AND dateKey IN (:dateKeys) ORDER BY dateKey ASC")
    fun observeRecordsForDates(userId: Long, dateKeys: List<String>): Flow<List<ProgressRecordEntity>>
}
