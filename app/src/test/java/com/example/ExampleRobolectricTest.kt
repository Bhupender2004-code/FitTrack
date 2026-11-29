package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FitTrackDatabase
import com.example.data.repository.FitTrackRepository
import com.example.domain.model.AchievementEvaluator
import com.example.domain.model.ExerciseType
import com.example.domain.model.FitnessCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var database: FitTrackDatabase
    private lateinit var repository: FitTrackRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, FitTrackDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = FitTrackRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `app name matches FitTrack`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("FitTrack", context.getString(R.string.app_name))
    }

    @Test
    fun `ensureLocalProfile initializes empty profile and goals`() = runTest {
        val user = repository.ensureLocalProfile()
        assertEquals("Bhupender Singh", user.fullName)

        val workouts = repository.observeWorkouts(user.id).first()
        assertTrue("New profile should start empty", workouts.isEmpty())

        val goal = repository.getGoalOnce(user.id)
        assertNotNull(goal)
        assertEquals(8000, goal!!.dailyStepGoal)
    }

    @Test
    fun `activity add edit delete updates workouts and progress`() = runTest {
        val user = repository.ensureLocalProfile()
        val now = System.currentTimeMillis()
        val todayKey = FitnessCalculator.dateKeyForTimestamp(now)

        // Add activity
        repository.saveActivity(
            activityId = null,
            userId = user.id,
            name = "Morning Run",
            exerciseType = ExerciseType.RUNNING,
            durationMinutes = 30,
            caloriesBurned = 343,
            distanceKm = 5.0,
            stepsLogged = 4500,
            timestamp = now
        )

        var workouts = repository.observeWorkouts(user.id).first()
        assertEquals(1, workouts.size)
        assertEquals("Morning Run", workouts[0].title)

        var todayProgress = repository.getTodayRecordOnce(user.id, todayKey)!!
        assertEquals(4500, todayProgress.totalSteps)
        assertEquals(343, todayProgress.totalCalories)
        assertEquals(30, todayProgress.totalWorkoutMinutes)
        assertEquals(5.0, todayProgress.totalDistanceKm, 0.01)

        // Add manual steps
        repository.addManualSteps(user.id, 1500, todayKey)
        todayProgress = repository.getTodayRecordOnce(user.id, todayKey)!!
        assertEquals(6000, todayProgress.totalSteps)
        assertTrue(todayProgress.totalCalories > 343)

        // Edit activity
        val activityId = workouts[0].activityId
        repository.saveActivity(
            activityId = activityId,
            userId = user.id,
            name = "Extended Run",
            exerciseType = ExerciseType.RUNNING,
            durationMinutes = 45,
            caloriesBurned = 515,
            distanceKm = 7.5,
            stepsLogged = 6800,
            timestamp = now
        )
        workouts = repository.observeWorkouts(user.id).first()
        assertEquals("Extended Run", workouts[0].title)
        assertEquals(45, workouts[0].durationMinutes)

        todayProgress = repository.getTodayRecordOnce(user.id, todayKey)!!
        assertEquals(8300, todayProgress.totalSteps)
        assertEquals(45, todayProgress.totalWorkoutMinutes)

        // Verify achievements unlock
        val badges = AchievementEvaluator.evaluate(
            totalWorkouts = workouts.size,
            lifetimeSteps = todayProgress.totalSteps,
            lifetimeCalories = todayProgress.totalCalories,
            lifetimeMinutes = todayProgress.totalWorkoutMinutes,
            currentStreakDays = 1,
            todayRecord = todayProgress,
            goal = repository.getGoalOnce(user.id)
        )
        assertTrue(badges.first { it.id == "first_workout" }.isUnlocked)
        assertTrue(badges.first { it.id == "steps_5k" }.isUnlocked)
        assertTrue(badges.first { it.id == "triple_crown" }.isUnlocked)

        // Delete activity
        repository.deleteActivity(activityId)
        workouts = repository.observeWorkouts(user.id).first()
        assertTrue(workouts.isEmpty())

        todayProgress = repository.getTodayRecordOnce(user.id, todayKey)!!
        assertEquals(1500, todayProgress.totalSteps)
        assertEquals(0, todayProgress.totalWorkoutMinutes)
        assertFalse(todayProgress.goalCompleted)
    }
}
