package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.ActivityEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FitTrackRepository
import com.example.domain.model.AchievementEvaluator
import com.example.domain.model.DistanceUnit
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DaySummary(
    val dateKey: String,
    val dayShortLabel: String,
    val steps: Int,
    val calories: Int,
    val workoutMinutes: Int,
    val goalCompleted: Boolean,
    val isToday: Boolean
)

data class DashboardUiState(
    val userName: String = "",
    val todaySteps: Int = 0,
    val todayCalories: Int = 0,
    val todayWorkoutMinutes: Int = 0,
    val todayDistanceKm: Double = 0.0,
    val stepGoal: Int = 8000,
    val calorieGoal: Int = 450,
    val workoutMinutesGoal: Int = 45,
    val overallProgress: Float = 0f,
    val stepProgress: Float = 0f,
    val calorieProgress: Float = 0f,
    val durationProgress: Float = 0f,
    val todayActivities: List<ActivityEntity> = emptyList(),
    val weeklySummary: List<DaySummary> = emptyList(),
    val weeklyTotalSteps: Int = 0,
    val weeklyTotalCalories: Int = 0,
    val weeklyTotalMinutes: Int = 0,
    val currentStreakDays: Int = 0,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val stepSensorEnabled: Boolean = false,
    val manualStepsInput: String = "",
    val manualStepsError: String? = null,
    val feedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val repository: FitTrackRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _manualStepsInput = MutableStateFlow("")
    private val _manualStepsError = MutableStateFlow<String?>(null)
    private val _feedbackMessage = MutableStateFlow<String?>(null)

    private val userIdFlow = preferencesRepository.preferencesFlow
        .map { it.loggedInUserId }
        .distinctUntilChanged()

    val uiState: StateFlow<DashboardUiState> = userIdFlow.flatMapLatest { userId ->
        if (userId == null) {
            flowOf(DashboardUiState())
        } else {
            val todayKey = FitnessCalculator.todayDateKey()
            val weekKeys = FitnessCalculator.dateKeysForPastDays(7)
            combine(
                repository.observeUser(userId),
                repository.observeGoal(userId),
                repository.observeTodayProgress(userId, todayKey),
                repository.observeActivitiesForDate(userId, todayKey),
                repository.observeAllProgress(userId),
                preferencesRepository.preferencesFlow,
                _manualStepsInput,
                _manualStepsError,
                _feedbackMessage
            ) { values ->
                val user = values[0] as? com.example.data.local.entity.UserEntity
                val goal = values[1] as? com.example.data.local.entity.FitnessGoalEntity
                val todayProgress = values[2] as? com.example.data.local.entity.ProgressRecordEntity
                @Suppress("UNCHECKED_CAST")
                val todayActivities = values[3] as List<ActivityEntity>
                @Suppress("UNCHECKED_CAST")
                val allProgress = values[4] as List<com.example.data.local.entity.ProgressRecordEntity>
                val prefs = values[5] as com.example.data.preferences.UserPreferences
                val stepsInput = values[6] as String
                val stepsError = values[7] as String?
                val feedback = values[8] as String?

                val stepGoal = (goal?.dailyStepGoal ?: 8000).coerceAtLeast(1)
                val calGoal = (goal?.dailyCalorieGoal ?: 450).coerceAtLeast(1)
                val minGoal = (goal?.dailyWorkoutMinutesGoal ?: 45).coerceAtLeast(1)

                val todaySteps = todayProgress?.totalSteps ?: 0
                val todayCalories = todayProgress?.totalCalories ?: 0
                val todayMinutes = todayProgress?.totalWorkoutMinutes ?: 0
                val todayDistance = todayProgress?.totalDistanceKm ?: 0.0

                val stepFrac = (todaySteps.toFloat() / stepGoal).coerceIn(0f, 1f)
                val calFrac = (todayCalories.toFloat() / calGoal).coerceIn(0f, 1f)
                val minFrac = (todayMinutes.toFloat() / minGoal).coerceIn(0f, 1f)
                val overall = ((stepFrac + calFrac + minFrac) / 3f).coerceIn(0f, 1f)

                val progressMap = allProgress.associateBy { it.dateKey }
                val weeklyList = weekKeys.map { key ->
                    val rec = progressMap[key]
                    DaySummary(
                        dateKey = key,
                        dayShortLabel = FitnessCalculator.shortDayLabel(key),
                        steps = rec?.totalSteps ?: 0,
                        calories = rec?.totalCalories ?: 0,
                        workoutMinutes = rec?.totalWorkoutMinutes ?: 0,
                        goalCompleted = rec?.goalCompleted ?: false,
                        isToday = key == todayKey
                    )
                }

                DashboardUiState(
                    userName = user?.fullName?.substringBefore(" ").orEmpty().ifBlank { "Athlete" },
                    todaySteps = todaySteps,
                    todayCalories = todayCalories,
                    todayWorkoutMinutes = todayMinutes,
                    todayDistanceKm = todayDistance,
                    stepGoal = stepGoal,
                    calorieGoal = calGoal,
                    workoutMinutesGoal = minGoal,
                    overallProgress = overall,
                    stepProgress = stepFrac,
                    calorieProgress = calFrac,
                    durationProgress = minFrac,
                    todayActivities = todayActivities,
                    weeklySummary = weeklyList,
                    weeklyTotalSteps = weeklyList.sumOf { it.steps },
                    weeklyTotalCalories = weeklyList.sumOf { it.calories },
                    weeklyTotalMinutes = weeklyList.sumOf { it.workoutMinutes },
                    currentStreakDays = AchievementEvaluator.calculateStreak(allProgress, todayKey),
                    distanceUnit = prefs.distanceUnit,
                    stepSensorEnabled = prefs.stepSensorEnabled,
                    manualStepsInput = stepsInput,
                    manualStepsError = stepsError,
                    feedbackMessage = feedback
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    fun onManualStepsInputChange(value: String) {
        if (value.all { it.isDigit() } && value.length <= 6) {
            _manualStepsInput.value = value
            _manualStepsError.value = null
        }
    }

    fun submitManualSteps(userId: Long) {
        val steps = _manualStepsInput.value.toIntOrNull()
        if (steps == null || steps <= 0 || steps > 100_000) {
            _manualStepsError.value = "Enter between 1 and 100,000 steps."
            return
        }
        viewModelScope.launch {
            repository.addManualSteps(userId, steps)
            _manualStepsInput.value = ""
            _manualStepsError.value = null
            _feedbackMessage.value = "Added $steps steps to today's log."
        }
    }

    fun addQuickSteps(userId: Long, steps: Int) {
        viewModelScope.launch {
            repository.addManualSteps(userId, steps)
            _feedbackMessage.value = "Added $steps steps to today's log."
        }
    }

    fun clearFeedback() {
        _feedbackMessage.update { null }
    }
}
