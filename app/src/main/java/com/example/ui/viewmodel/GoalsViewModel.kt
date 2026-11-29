package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FitTrackRepository
import com.example.domain.model.AchievementBadge
import com.example.domain.model.AchievementEvaluator
import com.example.domain.model.FitnessCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GoalsUiState(
    val stepGoalInput: String = "8000",
    val calorieGoalInput: String = "450",
    val workoutGoalInput: String = "45",
    val stepGoalError: String? = null,
    val calorieGoalError: String? = null,
    val workoutGoalError: String? = null,
    val currentStepGoal: Int = 8000,
    val currentCalorieGoal: Int = 450,
    val currentWorkoutGoal: Int = 45,
    val todaySteps: Int = 0,
    val todayCalories: Int = 0,
    val todayMinutes: Int = 0,
    val currentStreakDays: Int = 0,
    val badges: List<AchievementBadge> = emptyList(),
    val feedbackMessage: String? = null,
    val inputsInitialized: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class GoalsViewModel(
    private val repository: FitTrackRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _stepInput = MutableStateFlow<String?>(null)
    private val _calorieInput = MutableStateFlow<String?>(null)
    private val _workoutInput = MutableStateFlow<String?>(null)
    private val _stepError = MutableStateFlow<String?>(null)
    private val _calorieError = MutableStateFlow<String?>(null)
    private val _workoutError = MutableStateFlow<String?>(null)
    private val _feedbackMessage = MutableStateFlow<String?>(null)

    private val userIdFlow = preferencesRepository.preferencesFlow
        .map { it.loggedInUserId }
        .distinctUntilChanged()

    val uiState: StateFlow<GoalsUiState> = userIdFlow.flatMapLatest { userId ->
        if (userId == null) {
            flowOf(GoalsUiState())
        } else {
            val todayKey = FitnessCalculator.todayDateKey()
            combine(
                repository.observeGoal(userId),
                repository.observeTodayProgress(userId, todayKey),
                repository.observeAllProgress(userId),
                repository.observeWorkouts(userId),
                _stepInput,
                _calorieInput,
                _workoutInput,
                _stepError,
                _calorieError,
                _workoutError,
                _feedbackMessage
            ) { values ->
                val goal = values[0] as? com.example.data.local.entity.FitnessGoalEntity
                val todayRec = values[1] as? com.example.data.local.entity.ProgressRecordEntity
                @Suppress("UNCHECKED_CAST")
                val allProgress = values[2] as List<com.example.data.local.entity.ProgressRecordEntity>
                @Suppress("UNCHECKED_CAST")
                val allWorkouts = values[3] as List<com.example.data.local.entity.WorkoutEntity>
                val stepIn = values[4] as String?
                val calIn = values[5] as String?
                val minIn = values[6] as String?
                val stepErr = values[7] as String?
                val calErr = values[8] as String?
                val minErr = values[9] as String?
                val feedback = values[10] as String?

                val curStepGoal = goal?.dailyStepGoal ?: 8000
                val curCalGoal = goal?.dailyCalorieGoal ?: 450
                val curMinGoal = goal?.dailyWorkoutMinutesGoal ?: 45

                val streak = AchievementEvaluator.calculateStreak(allProgress, todayKey)
                val badges = AchievementEvaluator.evaluate(
                    totalWorkouts = allWorkouts.size,
                    lifetimeSteps = allProgress.sumOf { it.totalSteps },
                    lifetimeCalories = allProgress.sumOf { it.totalCalories },
                    lifetimeMinutes = allProgress.sumOf { it.totalWorkoutMinutes },
                    currentStreakDays = streak,
                    todayRecord = todayRec,
                    goal = goal
                )

                GoalsUiState(
                    stepGoalInput = stepIn ?: curStepGoal.toString(),
                    calorieGoalInput = calIn ?: curCalGoal.toString(),
                    workoutGoalInput = minIn ?: curMinGoal.toString(),
                    stepGoalError = stepErr,
                    calorieGoalError = calErr,
                    workoutGoalError = minErr,
                    currentStepGoal = curStepGoal,
                    currentCalorieGoal = curCalGoal,
                    currentWorkoutGoal = curMinGoal,
                    todaySteps = todayRec?.totalSteps ?: 0,
                    todayCalories = todayRec?.totalCalories ?: 0,
                    todayMinutes = todayRec?.totalWorkoutMinutes ?: 0,
                    currentStreakDays = streak,
                    badges = badges,
                    feedbackMessage = feedback,
                    inputsInitialized = true
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GoalsUiState()
    )

    fun onStepGoalChange(value: String) {
        if (value.all { it.isDigit() } && value.length <= 6) {
            _stepInput.value = value
            _stepError.value = null
        }
    }

    fun onCalorieGoalChange(value: String) {
        if (value.all { it.isDigit() } && value.length <= 5) {
            _calorieInput.value = value
            _calorieError.value = null
        }
    }

    fun onWorkoutGoalChange(value: String) {
        if (value.all { it.isDigit() } && value.length <= 4) {
            _workoutInput.value = value
            _workoutError.value = null
        }
    }

    fun saveGoals(userId: Long) {
        val current = uiState.value
        val steps = current.stepGoalInput.toIntOrNull()
        val cals = current.calorieGoalInput.toIntOrNull()
        val mins = current.workoutGoalInput.toIntOrNull()

        val sErr = if (steps == null || steps !in 500..100_000) "Enter steps between 500 and 100,000." else null
        val cErr = if (cals == null || cals !in 50..10_000) "Enter calories between 50 and 10,000 kcal." else null
        val mErr = if (mins == null || mins !in 5..600) "Enter duration between 5 and 600 min." else null

        if (sErr != null || cErr != null || mErr != null) {
            _stepError.value = sErr
            _calorieError.value = cErr
            _workoutError.value = mErr
            return
        }

        viewModelScope.launch {
            repository.updateGoal(
                userId = userId,
                dailyStepGoal = steps!!,
                dailyCalorieGoal = cals!!,
                dailyWorkoutMinutesGoal = mins!!
            )
            _stepInput.value = null
            _calorieInput.value = null
            _workoutInput.value = null
            _feedbackMessage.value = "Daily fitness goals updated!"
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }
}
