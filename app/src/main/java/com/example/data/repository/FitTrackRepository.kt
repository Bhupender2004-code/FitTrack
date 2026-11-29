package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.FitTrackDatabase
import com.example.data.local.entity.ActivityEntity
import com.example.data.local.entity.FitnessGoalEntity
import com.example.data.local.entity.ProgressRecordEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WorkoutEntity
import com.example.domain.model.ExerciseType
import com.example.domain.model.FitnessCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class FitTrackRepository(
    private val database: FitTrackDatabase
) {
    private val userDao = database.userDao()
    private val activityDao = database.activityDao()
    private val workoutDao = database.workoutDao()
    private val goalDao = database.fitnessGoalDao()
    private val progressDao = database.progressRecordDao()

    suspend fun ensureLocalProfile(preferredUserId: Long? = null): UserEntity {
        val existingById = if (preferredUserId != null && preferredUserId > 0L) {
            userDao.getUserById(preferredUserId)
        } else null

        val resolved = existingById ?: userDao.getFirstUser()
        if (resolved != null) {
            if (goalDao.getGoalForUser(resolved.id) == null) {
                goalDao.upsertGoal(FitnessGoalEntity(userId = resolved.id))
            }
            return resolved
        }

        val createdId = database.withTransaction {
            val id = userDao.insertUser(
                UserEntity(
                    fullName = "Bhupender Singh",
                    email = "bhupendersingh7045@gmail.com",
                    passwordHash = "",
                    passwordSalt = "",
                    weightKg = 70.0
                )
            )
            goalDao.upsertGoal(
                FitnessGoalEntity(
                    userId = id,
                    dailyStepGoal = 8000,
                    dailyCalorieGoal = 450,
                    dailyWorkoutMinutesGoal = 45
                )
            )
            id
        }
        return userDao.getUserById(createdId)!!
    }

    fun observeUser(userId: Long): Flow<UserEntity?> = userDao.observeUserById(userId)

    suspend fun updateUserProfile(userId: Long, fullName: String, email: String, weightKg: Double): Result<UserEntity> {
        val current = userDao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("User not found"))
        val cleanEmail = email.trim().lowercase()
        val emailOwner = userDao.getUserByEmail(cleanEmail)
        if (emailOwner != null && emailOwner.id != userId) {
            return Result.failure(IllegalArgumentException("That email is already registered to another account."))
        }
        val updated = current.copy(
            fullName = fullName.trim(),
            email = cleanEmail,
            weightKg = weightKg.coerceIn(25.0, 250.0)
        )
        userDao.updateUser(updated)
        return Result.success(updated)
    }

    fun observeGoal(userId: Long): Flow<FitnessGoalEntity?> = goalDao.observeGoalForUser(userId)

    suspend fun updateGoal(
        userId: Long,
        dailyStepGoal: Int,
        dailyCalorieGoal: Int,
        dailyWorkoutMinutesGoal: Int
    ) {
        database.withTransaction {
            val existing = goalDao.getGoalForUser(userId)
            val updated = FitnessGoalEntity(
                id = existing?.id ?: 0L,
                userId = userId,
                dailyStepGoal = dailyStepGoal,
                dailyCalorieGoal = dailyCalorieGoal,
                dailyWorkoutMinutesGoal = dailyWorkoutMinutesGoal,
                updatedAt = System.currentTimeMillis()
            )
            goalDao.upsertGoal(updated)
            recomputeProgressForDateLocked(userId, FitnessCalculator.todayDateKey())
        }
    }

    fun observeTodayProgress(userId: Long, dateKey: String = FitnessCalculator.todayDateKey()): Flow<ProgressRecordEntity?> =
        progressDao.observeRecord(userId, dateKey)

    fun observeAllProgress(userId: Long): Flow<List<ProgressRecordEntity>> =
        progressDao.observeAllRecords(userId)

    fun observeProgressForDates(userId: Long, dateKeys: List<String>): Flow<List<ProgressRecordEntity>> =
        progressDao.observeRecordsForDates(userId, dateKeys)

    fun observeActivities(userId: Long): Flow<List<ActivityEntity>> =
        activityDao.observeActivitiesForUser(userId)

    fun observeActivitiesForDate(userId: Long, dateKey: String): Flow<List<ActivityEntity>> =
        activityDao.observeActivitiesForUserAndDate(userId, dateKey)

    fun observeWorkouts(userId: Long): Flow<List<WorkoutEntity>> =
        workoutDao.observeWorkoutsForUser(userId)

    fun observeWorkoutsForDates(userId: Long, dateKeys: List<String>): Flow<List<WorkoutEntity>> =
        workoutDao.observeWorkoutsForDates(userId, dateKeys)

    suspend fun getActivityById(activityId: Long): ActivityEntity? =
        activityDao.getActivityById(activityId)

    suspend fun saveActivity(
        activityId: Long? = null,
        userId: Long,
        name: String,
        exerciseType: ExerciseType,
        durationMinutes: Int,
        caloriesBurned: Int,
        distanceKm: Double,
        stepsLogged: Int,
        timestamp: Long
    ) {
        val newDateKey = FitnessCalculator.dateKeyForTimestamp(timestamp)
        database.withTransaction {
            val previousActivity = if (activityId != null && activityId > 0L) {
                activityDao.getActivityById(activityId)
            } else {
                null
            }

            if (previousActivity == null) {
                val insertedId = activityDao.insertActivity(
                    ActivityEntity(
                        userId = userId,
                        name = name.trim(),
                        exerciseType = exerciseType.name,
                        durationMinutes = durationMinutes,
                        caloriesBurned = caloriesBurned,
                        distanceKm = distanceKm,
                        stepsLogged = stepsLogged,
                        timestamp = timestamp,
                        dateKey = newDateKey
                    )
                )
                workoutDao.insertWorkout(
                    WorkoutEntity(
                        userId = userId,
                        activityId = insertedId,
                        title = name.trim(),
                        exerciseType = exerciseType.name,
                        durationMinutes = durationMinutes,
                        caloriesBurned = caloriesBurned,
                        distanceKm = distanceKm,
                        completedAt = timestamp,
                        dateKey = newDateKey
                    )
                )
            } else {
                val updatedActivity = previousActivity.copy(
                    name = name.trim(),
                    exerciseType = exerciseType.name,
                    durationMinutes = durationMinutes,
                    caloriesBurned = caloriesBurned,
                    distanceKm = distanceKm,
                    stepsLogged = stepsLogged,
                    timestamp = timestamp,
                    dateKey = newDateKey
                )
                activityDao.updateActivity(updatedActivity)
                val existingWorkout = workoutDao.getWorkoutByActivityId(previousActivity.id)
                if (existingWorkout != null) {
                    workoutDao.updateWorkout(
                        existingWorkout.copy(
                            title = name.trim(),
                            exerciseType = exerciseType.name,
                            durationMinutes = durationMinutes,
                            caloriesBurned = caloriesBurned,
                            distanceKm = distanceKm,
                            completedAt = timestamp,
                            dateKey = newDateKey
                        )
                    )
                } else {
                    workoutDao.insertWorkout(
                        WorkoutEntity(
                            userId = userId,
                            activityId = previousActivity.id,
                            title = name.trim(),
                            exerciseType = exerciseType.name,
                            durationMinutes = durationMinutes,
                            caloriesBurned = caloriesBurned,
                            distanceKm = distanceKm,
                            completedAt = timestamp,
                            dateKey = newDateKey
                        )
                    )
                }
                if (previousActivity.dateKey != newDateKey) {
                    recomputeProgressForDateLocked(userId, previousActivity.dateKey)
                }
            }
            recomputeProgressForDateLocked(userId, newDateKey)
        }
    }

    suspend fun deleteActivity(activityId: Long) {
        database.withTransaction {
            val activity = activityDao.getActivityById(activityId) ?: return@withTransaction
            workoutDao.deleteByActivityId(activityId)
            activityDao.deleteActivityById(activityId)
            recomputeProgressForDateLocked(activity.userId, activity.dateKey)
        }
    }

    suspend fun addManualSteps(userId: Long, deltaSteps: Int, dateKey: String = FitnessCalculator.todayDateKey()) {
        if (deltaSteps <= 0) return
        database.withTransaction {
            val existing = progressDao.getRecord(userId, dateKey)
            val newManual = (existing?.manualSteps ?: 0) + deltaSteps
            val base = existing ?: ProgressRecordEntity(userId = userId, dateKey = dateKey)
            progressDao.upsertRecord(base.copy(manualSteps = newManual))
            recomputeProgressForDateLocked(userId, dateKey)
        }
    }

    suspend fun addSensorSteps(userId: Long, deltaSteps: Int, dateKey: String = FitnessCalculator.todayDateKey()) {
        if (deltaSteps <= 0) return
        database.withTransaction {
            val existing = progressDao.getRecord(userId, dateKey)
            val newSensor = (existing?.sensorSteps ?: 0) + deltaSteps
            val base = existing ?: ProgressRecordEntity(userId = userId, dateKey = dateKey)
            progressDao.upsertRecord(base.copy(sensorSteps = newSensor))
            recomputeProgressForDateLocked(userId, dateKey)
        }
    }

    suspend fun getGoalOnce(userId: Long): FitnessGoalEntity? = goalDao.getGoalForUser(userId)

    suspend fun getTodayRecordOnce(userId: Long, dateKey: String): ProgressRecordEntity? =
        progressDao.getRecord(userId, dateKey)

    private suspend fun recomputeProgressForDateLocked(userId: Long, dateKey: String) {
        val user = userDao.getUserById(userId)
        val weightKg = user?.weightKg ?: 70.0
        val goal = goalDao.getGoalForUser(userId) ?: FitnessGoalEntity(userId = userId)
        val existingRecord = progressDao.getRecord(userId, dateKey)
        val activities = activityDao.getActivitiesForUserAndDate(userId, dateKey)

        val sensorSteps = existingRecord?.sensorSteps ?: 0
        val manualSteps = existingRecord?.manualSteps ?: 0
        val activitySteps = activities.sumOf { it.stepsLogged }
        val totalSteps = sensorSteps + manualSteps + activitySteps

        val activityCalories = activities.sumOf { it.caloriesBurned }
        val stepCalories = FitnessCalculator.estimateCaloriesFromSteps(sensorSteps + manualSteps, weightKg)
        val totalCalories = activityCalories + stepCalories

        val totalMinutes = activities.sumOf { it.durationMinutes }

        val activityDistance = activities.sumOf { it.distanceKm }
        val stepDistance = FitnessCalculator.estimateDistanceFromStepsKm(sensorSteps + manualSteps)
        val totalDistanceKm = activityDistance + stepDistance

        val completed = totalSteps >= goal.dailyStepGoal &&
            totalCalories >= goal.dailyCalorieGoal &&
            totalMinutes >= goal.dailyWorkoutMinutesGoal

        progressDao.upsertRecord(
            ProgressRecordEntity(
                id = existingRecord?.id ?: 0L,
                userId = userId,
                dateKey = dateKey,
                sensorSteps = sensorSteps,
                manualSteps = manualSteps,
                totalSteps = totalSteps,
                totalCalories = totalCalories,
                totalWorkoutMinutes = totalMinutes,
                totalDistanceKm = totalDistanceKm,
                goalCompleted = completed
            )
        )
    }

    suspend fun getTotalWorkoutCount(userId: Long): Int =
        workoutDao.observeWorkoutsForUser(userId).first().size

    suspend fun clearUserFitnessData(userId: Long) {
        database.withTransaction {
            val allActivities = activityDao.observeActivitiesForUser(userId).first()
            allActivities.forEach { act ->
                workoutDao.deleteByActivityId(act.id)
                activityDao.deleteActivityById(act.id)
            }
            val allRecords = progressDao.observeAllRecords(userId).first()
            allRecords.forEach { rec ->
                progressDao.upsertRecord(
                    rec.copy(
                        sensorSteps = 0,
                        manualSteps = 0,
                        totalSteps = 0,
                        totalCalories = 0,
                        totalWorkoutMinutes = 0,
                        totalDistanceKm = 0.0,
                        goalCompleted = false
                    )
                )
            }
        }
    }

    suspend fun seedDemoWeek(userId: Long) {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val samples = listOf(
            Triple("Morning Tempo Run", ExerciseType.RUNNING, 35),
            Triple("Evening Brisk Walk", ExerciseType.WALKING, 40),
            Triple("Strength Circuit", ExerciseType.GYM, 50),
            Triple("Riverside Cycling", ExerciseType.CYCLING, 45),
            Triple("Sunrise Yoga Flow", ExerciseType.YOGA, 30),
            Triple("Interval HIIT", ExerciseType.HIIT, 25),
            Triple("Weekend Trail Run", ExerciseType.RUNNING, 42)
        )
        val userWeight = userDao.getUserById(userId)?.weightKg ?: 70.0
        samples.forEachIndexed { idx, (title, type, mins) ->
            val offsetDays = samples.lastIndex - idx
            val ts = now - (offsetDays * dayMs)
            val cals = FitnessCalculator.estimateCalories(type, mins, userWeight)
            val dist = if (type.isDistanceBased) (mins * 0.12) else 0.0
            val steps = type.stepsPerMinuteEstimate * mins
            saveActivity(
                activityId = null,
                userId = userId,
                name = title,
                exerciseType = type,
                durationMinutes = mins,
                caloriesBurned = cals,
                distanceKm = dist,
                stepsLogged = steps,
                timestamp = ts
            )
        }
    }
}
