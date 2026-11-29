package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "progress_records",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId", "dateKey"], unique = true)]
)
data class ProgressRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: Long,
    val dateKey: String,
    val sensorSteps: Int = 0,
    val manualSteps: Int = 0,
    val totalSteps: Int = 0,
    val totalCalories: Int = 0,
    val totalWorkoutMinutes: Int = 0,
    val totalDistanceKm: Double = 0.0,
    val goalCompleted: Boolean = false
)
