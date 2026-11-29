package com.example

import com.example.data.local.entity.ProgressRecordEntity
import com.example.domain.model.AchievementEvaluator
import com.example.domain.model.DistanceUnit
import com.example.domain.model.ExerciseType
import com.example.domain.model.FitnessCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FitnessCalculatorTest {

    @Test
    fun `estimateCalories uses MET weight and duration`() {
        val runningCalories = FitnessCalculator.estimateCalories(ExerciseType.RUNNING, 30, 70.0)
        // 9.8 * 70 * 0.5 = 343
        assertEquals(343, runningCalories)

        val yogaCalories = FitnessCalculator.estimateCalories(ExerciseType.YOGA, 60, 70.0)
        // 2.8 * 70 * 1.0 = 196
        assertEquals(196, yogaCalories)
    }

    @Test
    fun `email validation rejects invalid addresses`() {
        assertTrue(FitnessCalculator.isValidEmail("runner@fittrack.com"))
        assertFalse(FitnessCalculator.isValidEmail("invalid-email"))
        assertFalse(FitnessCalculator.isValidEmail("user@"))
    }

    @Test
    fun `distance formatting supports km and miles`() {
        assertEquals("5.00 km", FitnessCalculator.formatDistance(5.0, DistanceUnit.KM))
        assertEquals("3.11 mi", FitnessCalculator.formatDistance(5.0, DistanceUnit.MI))
    }

    @Test
    fun `streak calculation counts consecutive active days`() {
        val keys = FitnessCalculator.dateKeysForPastDays(4)
        val records = listOf(
            ProgressRecordEntity(userId = 1, dateKey = keys[1], totalSteps = 3000),
            ProgressRecordEntity(userId = 1, dateKey = keys[2], totalSteps = 5000),
            ProgressRecordEntity(userId = 1, dateKey = keys[3], totalSteps = 4200)
        )
        assertEquals(3, AchievementEvaluator.calculateStreak(records, keys.last()))
    }
}
