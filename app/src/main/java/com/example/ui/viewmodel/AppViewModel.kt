package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.UserEntity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FitTrackRepository
import com.example.domain.model.DistanceUnit
import com.example.domain.model.FitnessCalculator
import com.example.domain.model.ThemePreference
import com.example.sensor.StepCounterManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppUiState(
    val isReady: Boolean = false,
    val loggedInUserId: Long? = null,
    val currentUser: UserEntity? = null,
    val preferences: UserPreferences = UserPreferences(),
    val isSensorAvailable: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(
    private val repository: FitTrackRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val stepCounterManager: StepCounterManager
) : ViewModel() {

    private val sensorRefreshTrigger = MutableStateFlow(0)
    private val profileInitialized = MutableStateFlow(false)

    private val currentUserFlow = preferencesRepository.preferencesFlow
        .map { it.loggedInUserId }
        .distinctUntilChanged()
        .flatMapLatest { userId ->
            if (userId != null) repository.observeUser(userId) else flowOf(null)
        }

    val uiState: StateFlow<AppUiState> = combine(
        preferencesRepository.preferencesFlow,
        currentUserFlow,
        profileInitialized
    ) { prefs, user, initialized ->
        AppUiState(
            isReady = initialized && prefs.loggedInUserId != null,
            loggedInUserId = prefs.loggedInUserId,
            currentUser = user,
            preferences = prefs,
            isSensorAvailable = stepCounterManager.isSensorAvailable()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppUiState(isSensorAvailable = stepCounterManager.isSensorAvailable())
    )

    init {
        viewModelScope.launch {
            val savedId = preferencesRepository.preferencesFlow.first().loggedInUserId
            val localUser = repository.ensureLocalProfile(savedId)
            if (savedId != localUser.id) {
                preferencesRepository.setLoggedInUserId(localUser.id)
            }
            profileInitialized.value = true
        }

        viewModelScope.launch {
            combine(
                preferencesRepository.preferencesFlow.map { it.loggedInUserId to it.stepSensorEnabled },
                sensorRefreshTrigger
            ) { pair, _ -> pair }
                .distinctUntilChanged()
                .flatMapLatest { (userId, enabled) ->
                    if (userId != null && enabled &&
                        stepCounterManager.isSensorAvailable() &&
                        stepCounterManager.hasActivityRecognitionPermission()
                    ) {
                        stepCounterManager.stepCounterReadings().map { counter -> userId to counter }
                    } else {
                        flowOf(null)
                    }
                }
                .collect { reading ->
                    if (reading != null) {
                        handleSensorReading(reading.first, reading.second)
                    }
                }
        }
    }

    private suspend fun handleSensorReading(userId: Long, counterSinceBoot: Float) {
        val todayKey = FitnessCalculator.todayDateKey()
        val prefs = uiState.value.preferences
        val lastValue = prefs.lastSensorCounterValue
        val lastDate = prefs.lastSensorDateKey

        if (lastValue < 0f || lastDate != todayKey || counterSinceBoot < lastValue) {
            preferencesRepository.updateSensorBaseline(counterSinceBoot, todayKey)
            return
        }

        val delta = (counterSinceBoot - lastValue).toInt()
        if (delta > 0) {
            repository.addSensorSteps(userId, delta, todayKey)
            preferencesRepository.updateSensorBaseline(counterSinceBoot, todayKey)
        }
    }

    fun onPermissionResultChanged() {
        sensorRefreshTrigger.value += 1
    }

    fun setStepSensorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setStepSensorEnabled(enabled)
            sensorRefreshTrigger.value += 1
        }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUseDynamicColor(enabled)
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            preferencesRepository.setThemePreference(preference)
        }
    }

    fun setDistanceUnit(unit: DistanceUnit) {
        viewModelScope.launch {
            preferencesRepository.setDistanceUnit(unit)
        }
    }
}
