package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FitTrackRepository
import com.example.domain.model.FitnessCalculator
import com.example.sensor.StepCounterManager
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

data class ProfileUiState(
    val userId: Long? = null,
    val fullName: String = "",
    val email: String = "",
    val weightKg: Double = 70.0,
    val totalWorkoutsCount: Int = 0,
    val totalActivitiesCount: Int = 0,
    val totalProgressDaysCount: Int = 0,
    val stepGoal: Int = 8000,
    val calorieGoal: Int = 450,
    val workoutMinutesGoal: Int = 45,
    val preferences: UserPreferences = UserPreferences(),
    val isSensorAvailable: Boolean = false,
    val hasSensorPermission: Boolean = false,
    val editName: String = "",
    val editEmail: String = "",
    val editWeight: String = "70",
    val editNameError: String? = null,
    val editEmailError: String? = null,
    val editWeightError: String? = null,
    val feedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val repository: FitTrackRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val stepCounterManager: StepCounterManager
) : ViewModel() {

    private val _editName = MutableStateFlow<String?>(null)
    private val _editEmail = MutableStateFlow<String?>(null)
    private val _editWeight = MutableStateFlow<String?>(null)
    private val _nameError = MutableStateFlow<String?>(null)
    private val _emailError = MutableStateFlow<String?>(null)
    private val _weightError = MutableStateFlow<String?>(null)
    private val _feedback = MutableStateFlow<String?>(null)

    private val userIdFlow = preferencesRepository.preferencesFlow
        .map { it.loggedInUserId }
        .distinctUntilChanged()

    val uiState: StateFlow<ProfileUiState> = userIdFlow.flatMapLatest { userId ->
        if (userId == null) {
            flowOf(ProfileUiState())
        } else {
            combine(
                repository.observeUser(userId),
                repository.observeGoal(userId),
                repository.observeWorkouts(userId),
                repository.observeActivities(userId),
                repository.observeAllProgress(userId),
                preferencesRepository.preferencesFlow,
                _editName,
                _editEmail,
                _editWeight,
                _nameError,
                _emailError,
                _weightError,
                _feedback
            ) { values ->
                val user = values[0] as? com.example.data.local.entity.UserEntity
                val goal = values[1] as? com.example.data.local.entity.FitnessGoalEntity
                @Suppress("UNCHECKED_CAST")
                val workouts = values[2] as List<com.example.data.local.entity.WorkoutEntity>
                @Suppress("UNCHECKED_CAST")
                val activities = values[3] as List<com.example.data.local.entity.ActivityEntity>
                @Suppress("UNCHECKED_CAST")
                val progressRecords = values[4] as List<com.example.data.local.entity.ProgressRecordEntity>
                val prefs = values[5] as UserPreferences
                val eName = values[6] as String?
                val eEmail = values[7] as String?
                val eWeight = values[8] as String?
                val nErr = values[9] as String?
                val emErr = values[10] as String?
                val wErr = values[11] as String?
                val fb = values[12] as String?

                val currentName = user?.fullName ?: ""
                val currentEmail = user?.email ?: ""
                val currentWeight = user?.weightKg ?: 70.0

                ProfileUiState(
                    userId = userId,
                    fullName = currentName,
                    email = currentEmail,
                    weightKg = currentWeight,
                    totalWorkoutsCount = workouts.size,
                    totalActivitiesCount = activities.size,
                    totalProgressDaysCount = progressRecords.count { it.totalSteps > 0 || it.totalWorkoutMinutes > 0 },
                    stepGoal = goal?.dailyStepGoal ?: 8000,
                    calorieGoal = goal?.dailyCalorieGoal ?: 450,
                    workoutMinutesGoal = goal?.dailyWorkoutMinutesGoal ?: 45,
                    preferences = prefs,
                    isSensorAvailable = stepCounterManager.isSensorAvailable(),
                    hasSensorPermission = stepCounterManager.hasActivityRecognitionPermission(),
                    editName = eName ?: currentName,
                    editEmail = eEmail ?: currentEmail,
                    editWeight = eWeight ?: currentWeight.toInt().toString(),
                    editNameError = nErr,
                    editEmailError = emErr,
                    editWeightError = wErr,
                    feedbackMessage = fb
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProfileUiState()
    )

    fun startEditing() {
        val state = uiState.value
        _editName.value = state.fullName
        _editEmail.value = state.email
        _editWeight.value = state.weightKg.toInt().toString()
        _nameError.value = null
        _emailError.value = null
        _weightError.value = null
    }

    fun onEditNameChange(value: String) {
        _editName.value = value
        _nameError.value = null
    }

    fun onEditEmailChange(value: String) {
        _editEmail.value = value
        _emailError.value = null
    }

    fun onEditWeightChange(value: String) {
        _editWeight.value = value
        _weightError.value = null
    }

    fun saveProfile(onSaved: () -> Unit) {
        val current = uiState.value
        val userId = current.userId ?: return
        val nameErr = if (current.editName.trim().length < 2) "Enter a valid name." else null
        val emailErr = if (!FitnessCalculator.isValidEmail(current.editEmail)) "Enter a valid email address." else null
        val weight = current.editWeight.trim().toDoubleOrNull()
        val weightErr = if (weight == null || weight !in 25.0..250.0) "Enter weight between 25 and 250 kg." else null

        if (nameErr != null || emailErr != null || weightErr != null) {
            _nameError.value = nameErr
            _emailError.value = emailErr
            _weightError.value = weightErr
            return
        }

        viewModelScope.launch {
            val result = repository.updateUserProfile(userId, current.editName, current.editEmail, weight!!)
            result.onSuccess {
                _editName.value = null
                _editEmail.value = null
                _editWeight.value = null
                _feedback.value = "Profile updated!"
                onSaved()
            }.onFailure { err ->
                _emailError.value = err.message ?: "Could not update profile."
            }
        }
    }

    fun resetSensorBaseline() {
        viewModelScope.launch {
            preferencesRepository.resetSensorBaseline()
            _feedback.value = "Step sensor baseline reset."
        }
    }

    fun seedDemoWeek() {
        val userId = uiState.value.userId ?: return
        viewModelScope.launch {
            repository.seedDemoWeek(userId)
            _feedback.value = "Loaded 7 days of sample workouts."
        }
    }

    fun clearFitnessData() {
        val userId = uiState.value.userId ?: return
        viewModelScope.launch {
            repository.clearUserFitnessData(userId)
            preferencesRepository.resetSensorBaseline()
            _feedback.value = "All workout and step logs cleared."
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
