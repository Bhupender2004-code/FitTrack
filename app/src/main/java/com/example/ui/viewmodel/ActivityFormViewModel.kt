package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FitTrackRepository
import com.example.domain.model.DistanceUnit
import com.example.domain.model.ExerciseType
import com.example.domain.model.FitnessCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActivityFormUiState(
    val activityId: Long? = null,
    val isEditing: Boolean = false,
    val name: String = "",
    val exerciseType: ExerciseType = ExerciseType.RUNNING,
    val durationInput: String = "30",
    val caloriesInput: String = "343",
    val caloriesManuallyEdited: Boolean = false,
    val distanceInput: String = "",
    val stepsInput: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
    val userWeightKg: Double = 70.0,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val nameError: String? = null,
    val durationError: String? = null,
    val caloriesError: String? = null,
    val distanceError: String? = null,
    val stepsError: String? = null,
    val isSaving: Boolean = false,
    val isLoaded: Boolean = false
)

class ActivityFormViewModel(
    private val repository: FitTrackRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActivityFormUiState())
    val uiState: StateFlow<ActivityFormUiState> = _uiState.asStateFlow()

    fun load(activityId: Long?) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            val userId = prefs.loggedInUserId ?: return@launch
            val user = repository.observeUser(userId).first()
            val weight = user?.weightKg ?: 70.0
            val unit = prefs.distanceUnit

            if (activityId != null && activityId > 0L) {
                val existing = repository.getActivityById(activityId)
                if (existing != null) {
                    val displayDist = if (existing.distanceKm > 0.0) {
                        val converted = if (unit == DistanceUnit.MI) existing.distanceKm * 0.621371 else existing.distanceKm
                        String.format(java.util.Locale.US, "%.2f", converted)
                    } else ""
                    _uiState.value = ActivityFormUiState(
                        activityId = existing.id,
                        isEditing = true,
                        name = existing.name,
                        exerciseType = ExerciseType.fromName(existing.exerciseType),
                        durationInput = existing.durationMinutes.toString(),
                        caloriesInput = existing.caloriesBurned.toString(),
                        caloriesManuallyEdited = true,
                        distanceInput = displayDist,
                        stepsInput = if (existing.stepsLogged > 0) existing.stepsLogged.toString() else "",
                        timestampMillis = existing.timestamp,
                        userWeightKg = weight,
                        distanceUnit = unit,
                        isLoaded = true
                    )
                    return@launch
                }
            }

            val defaultDuration = 30
            val defaultType = ExerciseType.RUNNING
            val estimatedCal = FitnessCalculator.estimateCalories(defaultType, defaultDuration, weight)
            _uiState.value = ActivityFormUiState(
                activityId = null,
                isEditing = false,
                name = "",
                exerciseType = defaultType,
                durationInput = defaultDuration.toString(),
                caloriesInput = estimatedCal.toString(),
                caloriesManuallyEdited = false,
                distanceInput = "",
                stepsInput = "",
                timestampMillis = System.currentTimeMillis(),
                userWeightKg = weight,
                distanceUnit = unit,
                isLoaded = true
            )
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null) }
    }

    fun onExerciseTypeChange(type: ExerciseType) {
        _uiState.update { state ->
            val duration = state.durationInput.toIntOrNull() ?: 0
            val newCal = if (!state.caloriesManuallyEdited && duration > 0) {
                FitnessCalculator.estimateCalories(type, duration, state.userWeightKg).toString()
            } else {
                state.caloriesInput
            }
            state.copy(exerciseType = type, caloriesInput = newCal)
        }
    }

    fun onDurationChange(value: String) {
        if (!value.all { it.isDigit() } || value.length > 4) return
        _uiState.update { state ->
            val duration = value.toIntOrNull() ?: 0
            val newCal = if (!state.caloriesManuallyEdited) {
                if (duration > 0) {
                    FitnessCalculator.estimateCalories(state.exerciseType, duration, state.userWeightKg).toString()
                } else ""
            } else {
                state.caloriesInput
            }
            state.copy(durationInput = value, caloriesInput = newCal, durationError = null)
        }
    }

    fun onCaloriesChange(value: String) {
        if (!value.all { it.isDigit() } || value.length > 5) return
        _uiState.update { it.copy(caloriesInput = value, caloriesManuallyEdited = true, caloriesError = null) }
    }

    fun recalculateCalories() {
        _uiState.update { state ->
            val duration = state.durationInput.toIntOrNull() ?: 0
            val estimated = if (duration > 0) {
                FitnessCalculator.estimateCalories(state.exerciseType, duration, state.userWeightKg).toString()
            } else ""
            state.copy(caloriesInput = estimated, caloriesManuallyEdited = false, caloriesError = null)
        }
    }

    fun onDistanceChange(value: String) {
        if (value.isEmpty() || value.matches(Regex("^\\d{0,4}(\\.\\d{0,2})?$"))) {
            _uiState.update { it.copy(distanceInput = value, distanceError = null) }
        }
    }

    fun onStepsChange(value: String) {
        if (value.all { it.isDigit() } && value.length <= 6) {
            _uiState.update { it.copy(stepsInput = value, stepsError = null) }
        }
    }

    fun onTimestampChange(newTimestamp: Long) {
        _uiState.update { it.copy(timestampMillis = newTimestamp) }
    }

    fun save(onSaved: (String) -> Unit) {
        val state = _uiState.value
        val nameErr = if (state.name.trim().isEmpty()) "Activity name is required." else null
        val duration = state.durationInput.toIntOrNull()
        val durationErr = if (duration == null || duration !in 1..1440) {
            "Enter duration between 1 and 1440 minutes."
        } else null
        val calories = state.caloriesInput.toIntOrNull()
        val caloriesErr = if (calories == null || calories !in 1..20000) {
            "Enter calories between 1 and 20,000 kcal."
        } else null

        val rawDistance = if (state.distanceInput.isBlank()) 0.0 else state.distanceInput.toDoubleOrNull()
        val distanceErr = if (rawDistance == null || rawDistance < 0.0 || rawDistance > 500.0) {
            "Enter a valid distance up to 500."
        } else null

        val steps = if (state.stepsInput.isBlank()) 0 else state.stepsInput.toIntOrNull()
        val stepsErr = if (steps == null || steps < 0 || steps > 150000) {
            "Enter valid steps (0–150,000)."
        } else null

        if (nameErr != null || durationErr != null || caloriesErr != null || distanceErr != null || stepsErr != null) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    durationError = durationErr,
                    caloriesError = caloriesErr,
                    distanceError = distanceErr,
                    stepsError = stepsErr
                )
            }
            return
        }

        val distanceKm = if (state.distanceUnit == DistanceUnit.MI) {
            (rawDistance ?: 0.0) / 0.621371
        } else {
            rawDistance ?: 0.0
        }

        viewModelScope.launch {
            val userId = preferencesRepository.preferencesFlow.first().loggedInUserId ?: return@launch
            _uiState.update { it.copy(isSaving = true) }
            repository.saveActivity(
                activityId = state.activityId,
                userId = userId,
                name = state.name.trim(),
                exerciseType = state.exerciseType,
                durationMinutes = duration!!,
                caloriesBurned = calories!!,
                distanceKm = distanceKm,
                stepsLogged = steps ?: 0,
                timestamp = state.timestampMillis
            )
            _uiState.update { it.copy(isSaving = false) }
            onSaved(if (state.isEditing) "Activity updated!" else "Activity logged!")
        }
    }

    fun delete(onDeleted: (String) -> Unit) {
        val id = _uiState.value.activityId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            repository.deleteActivity(id)
            _uiState.update { it.copy(isSaving = false) }
            onDeleted("Activity deleted.")
        }
    }
}
