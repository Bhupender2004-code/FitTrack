package com.example.domain.model

import com.example.data.local.entity.FitnessGoalEntity
import com.example.data.local.entity.ProgressRecordEntity

data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val progressLabel: String,
    val progressFraction: Float,
    val isUnlocked: Boolean,
    val iconKey: String
)

object AchievementEvaluator {

    fun evaluate(
        totalWorkouts: Int,
        lifetimeSteps: Int,
        lifetimeCalories: Int,
        lifetimeMinutes: Int,
        currentStreakDays: Int,
        todayRecord: ProgressRecordEntity?,
        goal: FitnessGoalEntity?
    ): List<AchievementBadge> {
        val todaySteps = todayRecord?.totalSteps ?: 0
        val stepGoal = goal?.dailyStepGoal ?: 8000
        val allGoalsMetToday = todayRecord != null && goal != null &&
            todayRecord.totalSteps >= goal.dailyStepGoal &&
            todayRecord.totalCalories >= goal.dailyCalorieGoal &&
            todayRecord.totalWorkoutMinutes >= goal.dailyWorkoutMinutesGoal

        return listOf(
            AchievementBadge(
                id = "first_workout",
                title = "First Stride",
                description = "Complete your very first logged workout.",
                progressLabel = "${totalWorkouts.coerceAtMost(1)} / 1 workout",
                progressFraction = (totalWorkouts / 1f).coerceIn(0f, 1f),
                isUnlocked = totalWorkouts >= 1,
                iconKey = "bolt"
            ),
            AchievementBadge(
                id = "steps_5k",
                title = "5K Mover",
                description = "Reach 5,000 steps in a single day.",
                progressLabel = "${todaySteps.coerceAtMost(5000)} / 5,000 steps",
                progressFraction = (todaySteps / 5000f).coerceIn(0f, 1f),
                isUnlocked = todaySteps >= 5000 || lifetimeSteps >= 5000 && currentStreakDays >= 1,
                iconKey = "walk"
            ),
            AchievementBadge(
                id = "steps_10k",
                title = "10K Explorer",
                description = "Walk or run 10,000 steps in one day.",
                progressLabel = "${todaySteps.coerceAtMost(10000)} / 10,000 steps",
                progressFraction = (todaySteps / 10000f).coerceIn(0f, 1f),
                isUnlocked = todaySteps >= 10000,
                iconKey = "trophy"
            ),
            AchievementBadge(
                id = "calorie_crusher",
                title = "Calorie Crusher",
                description = "Burn 2,000 cumulative kcal across activities.",
                progressLabel = "${lifetimeCalories.coerceAtMost(2000)} / 2,000 kcal",
                progressFraction = (lifetimeCalories / 2000f).coerceIn(0f, 1f),
                isUnlocked = lifetimeCalories >= 2000,
                iconKey = "flame"
            ),
            AchievementBadge(
                id = "workout_warrior",
                title = "Workout Warrior",
                description = "Log 10 completed workouts.",
                progressLabel = "${totalWorkouts.coerceAtMost(10)} / 10 workouts",
                progressFraction = (totalWorkouts / 10f).coerceIn(0f, 1f),
                isUnlocked = totalWorkouts >= 10,
                iconKey = "dumbbell"
            ),
            AchievementBadge(
                id = "triple_crown",
                title = "Daily Trifecta",
                description = "Complete your daily step ($stepGoal), calorie, and workout goals together.",
                progressLabel = if (allGoalsMetToday) "Completed today!" else "Hit all 3 daily targets",
                progressFraction = if (allGoalsMetToday) 1f else 0f,
                isUnlocked = allGoalsMetToday,
                iconKey = "star"
            ),
            AchievementBadge(
                id = "endurance_hour",
                title = "Endurance Club",
                description = "Accumulate 300 total active workout minutes.",
                progressLabel = "${lifetimeMinutes.coerceAtMost(300)} / 300 min",
                progressFraction = (lifetimeMinutes / 300f).coerceIn(0f, 1f),
                isUnlocked = lifetimeMinutes >= 300,
                iconKey = "timer"
            ),
            AchievementBadge(
                id = "streak_3",
                title = "Consistency Spark",
                description = "Stay active for 3 consecutive days.",
                progressLabel = "${currentStreakDays.coerceAtMost(3)} / 3 days",
                progressFraction = (currentStreakDays / 3f).coerceIn(0f, 1f),
                isUnlocked = currentStreakDays >= 3,
                iconKey = "streak"
            )
        )
    }

    fun calculateStreak(records: List<ProgressRecordEntity>, todayKey: String): Int {
        if (records.isEmpty()) return 0
        val activeDates = records.filter { it.totalSteps > 0 || it.totalWorkoutMinutes > 0 || it.totalCalories > 0 }
            .map { it.dateKey }
            .toSet()
        if (activeDates.isEmpty()) return 0

        val recentKeys = FitnessCalculator.dateKeysForPastDays(60)
        var streak = 0
        // Start from today; if today has no activity yet, check starting from yesterday
        var index = recentKeys.indexOf(todayKey)
        if (index < 0) index = recentKeys.lastIndex
        if (!activeDates.contains(recentKeys[index]) && index > 0 && activeDates.contains(recentKeys[index - 1])) {
            index -= 1
        }
        while (index >= 0 && activeDates.contains(recentKeys[index])) {
            streak++
            index--
        }
        return streak
    }
}
