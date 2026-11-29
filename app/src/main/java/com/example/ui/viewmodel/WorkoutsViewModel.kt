package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.WorkoutEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FitTrackRepository
import com.example.domain.model.DistanceUnit
import com.example.domain.model.ExerciseType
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

data class WorkoutsUiState(
    val workouts: List<WorkoutEntity> = emptyList(),
    val selectedFilter: ExerciseType? = null,
    val weeklyTotalMinutes: Int = 0,
    val weeklyWorkoutCount: Int = 0,
    val totalCaloriesFiltered: Int = 0,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val feedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutsViewModel(
    private val repository: FitTrackRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow<ExerciseType?>(null)
    private val _feedbackMessage = MutableStateFlow<String?>(null)

    private val userIdFlow = preferencesRepository.preferencesFlow
        .map { it.loggedInUserId }
        .distinctUntilChanged()

    val uiState: StateFlow<WorkoutsUiState> = userIdFlow.flatMapLatest { userId ->
        if (userId == null) {
            flowOf(WorkoutsUiState())
        } else {
            val weekKeys = FitnessCalculator.dateKeysForPastDays(7).toSet()
            combine(
                repository.observeWorkouts(userId),
                preferencesRepository.preferencesFlow,
                _selectedFilter,
                _feedbackMessage
            ) { allWorkouts, prefs, filter, feedback ->
                val filtered = if (filter == null) {
                    allWorkouts
                } else {
                    allWorkouts.filter { it.exerciseType == filter.name }
                }
                val weeklyWorkouts = allWorkouts.filter { it.dateKey in weekKeys }
                WorkoutsUiState(
                    workouts = filtered,
                    selectedFilter = filter,
                    weeklyTotalMinutes = weeklyWorkouts.sumOf { it.durationMinutes },
                    weeklyWorkoutCount = weeklyWorkouts.size,
                    totalCaloriesFiltered = filtered.sumOf { it.caloriesBurned },
                    distanceUnit = prefs.distanceUnit,
                    feedbackMessage = feedback
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WorkoutsUiState()
    )

    fun selectFilter(type: ExerciseType?) {
        _selectedFilter.value = type
    }

    fun deleteWorkout(activityId: Long) {
        viewModelScope.launch {
            repository.deleteActivity(activityId)
            _feedbackMessage.value = "Workout deleted."
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }
}
