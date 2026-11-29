package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.ActivityEntity
import com.example.data.local.entity.ProgressRecordEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FitTrackRepository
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

enum class ProgressTimeframe(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

data class ChartDataPoint(
    val label: String,
    val detailLabel: String,
    val value: Float
)

data class ProgressUiState(
    val timeframe: ProgressTimeframe = ProgressTimeframe.WEEKLY,
    val totalSteps: Int = 0,
    val totalCalories: Int = 0,
    val totalWorkoutMinutes: Int = 0,
    val totalDistanceKm: Double = 0.0,
    val avgDailySteps: Int = 0,
    val activeDaysCount: Int = 0,
    val stepGoal: Int = 8000,
    val calorieGoal: Int = 450,
    val durationGoal: Int = 45,
    val stepSeries: List<ChartDataPoint> = emptyList(),
    val calorieSeries: List<ChartDataPoint> = emptyList(),
    val durationSeries: List<ChartDataPoint> = emptyList(),
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val hasAnyData: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModel(
    private val repository: FitTrackRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _timeframe = MutableStateFlow(ProgressTimeframe.WEEKLY)

    private val userIdFlow = preferencesRepository.preferencesFlow
        .map { it.loggedInUserId }
        .distinctUntilChanged()

    val uiState: StateFlow<ProgressUiState> = userIdFlow.flatMapLatest { userId ->
        if (userId == null) {
            flowOf(ProgressUiState())
        } else {
            combine(
                repository.observeAllProgress(userId),
                repository.observeActivities(userId),
                repository.observeGoal(userId),
                preferencesRepository.preferencesFlow,
                _timeframe
            ) { records, activities, goal, prefs, timeframe ->
                buildProgressState(
                    records = records,
                    activities = activities,
                    stepGoal = goal?.dailyStepGoal ?: 8000,
                    calorieGoal = goal?.dailyCalorieGoal ?: 450,
                    durationGoal = goal?.dailyWorkoutMinutesGoal ?: 45,
                    distanceUnit = prefs.distanceUnit,
                    timeframe = timeframe
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProgressUiState()
    )

    fun selectTimeframe(timeframe: ProgressTimeframe) {
        _timeframe.value = timeframe
    }

    private fun buildProgressState(
        records: List<ProgressRecordEntity>,
        activities: List<ActivityEntity>,
        stepGoal: Int,
        calorieGoal: Int,
        durationGoal: Int,
        distanceUnit: DistanceUnit,
        timeframe: ProgressTimeframe
    ): ProgressUiState {
        val todayKey = FitnessCalculator.todayDateKey()
        val recordMap = records.associateBy { it.dateKey }
        val hasAnyData = records.any { it.totalSteps > 0 || it.totalCalories > 0 || it.totalWorkoutMinutes > 0 } ||
            activities.isNotEmpty()

        return when (timeframe) {
            ProgressTimeframe.DAILY -> {
                val todayRec = recordMap[todayKey]
                val todayActivities = activities.filter { it.dateKey == todayKey }.sortedBy { it.timestamp }
                val stepSeries = if (todayActivities.isNotEmpty()) {
                    val activityStepPoints = todayActivities.mapIndexed { idx, act ->
                        ChartDataPoint(
                            label = act.name.take(6).ifBlank { "#${idx + 1}" },
                            detailLabel = "${act.name} (${act.stepsLogged} steps)",
                            value = act.stepsLogged.toFloat()
                        )
                    }
                    val deviceSteps = (todayRec?.sensorSteps ?: 0) + (todayRec?.manualSteps ?: 0)
                    if (deviceSteps > 0) {
                        listOf(
                            ChartDataPoint(
                                label = "Daily",
                                detailLabel = "Sensor & Manual ($deviceSteps steps)",
                                value = deviceSteps.toFloat()
                            )
                        ) + activityStepPoints
                    } else {
                        activityStepPoints
                    }
                } else {
                    listOf(
                        ChartDataPoint(
                            label = "Today",
                            detailLabel = "Today (${todayRec?.totalSteps ?: 0} steps)",
                            value = (todayRec?.totalSteps ?: 0).toFloat()
                        )
                    )
                }

                val calSeries = if (todayActivities.isNotEmpty()) {
                    todayActivities.map { act ->
                        ChartDataPoint(
                            label = act.name.take(7),
                            detailLabel = "${act.name}: ${act.caloriesBurned} kcal",
                            value = act.caloriesBurned.toFloat()
                        )
                    }
                } else {
                    listOf(
                        ChartDataPoint(
                            label = "Today",
                            detailLabel = "Today: ${todayRec?.totalCalories ?: 0} kcal",
                            value = (todayRec?.totalCalories ?: 0).toFloat()
                        )
                    )
                }

                val durSeries = if (todayActivities.isNotEmpty()) {
                    todayActivities.map { act ->
                        ChartDataPoint(
                            label = act.name.take(7),
                            detailLabel = "${act.name}: ${act.durationMinutes} min",
                            value = act.durationMinutes.toFloat()
                        )
                    }
                } else {
                    listOf(
                        ChartDataPoint(
                            label = "Today",
                            detailLabel = "Today: ${todayRec?.totalWorkoutMinutes ?: 0} min",
                            value = (todayRec?.totalWorkoutMinutes ?: 0).toFloat()
                        )
                    )
                }

                ProgressUiState(
                    timeframe = timeframe,
                    totalSteps = todayRec?.totalSteps ?: 0,
                    totalCalories = todayRec?.totalCalories ?: 0,
                    totalWorkoutMinutes = todayRec?.totalWorkoutMinutes ?: 0,
                    totalDistanceKm = todayRec?.totalDistanceKm ?: 0.0,
                    avgDailySteps = todayRec?.totalSteps ?: 0,
                    activeDaysCount = if ((todayRec?.totalSteps ?: 0) > 0 || (todayRec?.totalWorkoutMinutes ?: 0) > 0) 1 else 0,
                    stepGoal = stepGoal,
                    calorieGoal = calorieGoal,
                    durationGoal = durationGoal,
                    stepSeries = stepSeries,
                    calorieSeries = calSeries,
                    durationSeries = durSeries,
                    distanceUnit = distanceUnit,
                    hasAnyData = hasAnyData
                )
            }

            ProgressTimeframe.WEEKLY -> {
                val keys = FitnessCalculator.dateKeysForPastDays(7)
                val dayRecs = keys.map { key -> key to recordMap[key] }
                val totalSteps = dayRecs.sumOf { it.second?.totalSteps ?: 0 }
                val totalCalories = dayRecs.sumOf { it.second?.totalCalories ?: 0 }
                val totalMinutes = dayRecs.sumOf { it.second?.totalWorkoutMinutes ?: 0 }
                val totalDistance = dayRecs.sumOf { it.second?.totalDistanceKm ?: 0.0 }
                val activeDays = dayRecs.count { (it.second?.totalSteps ?: 0) > 0 || (it.second?.totalWorkoutMinutes ?: 0) > 0 }

                ProgressUiState(
                    timeframe = timeframe,
                    totalSteps = totalSteps,
                    totalCalories = totalCalories,
                    totalWorkoutMinutes = totalMinutes,
                    totalDistanceKm = totalDistance,
                    avgDailySteps = totalSteps / 7,
                    activeDaysCount = activeDays,
                    stepGoal = stepGoal,
                    calorieGoal = calorieGoal,
                    durationGoal = durationGoal,
                    stepSeries = dayRecs.map { (key, rec) ->
                        val v = rec?.totalSteps ?: 0
                        ChartDataPoint(
                            label = FitnessCalculator.shortDayLabel(key),
                            detailLabel = "${FitnessCalculator.shortMonthDayLabel(key)}: $v steps",
                            value = v.toFloat()
                        )
                    },
                    calorieSeries = dayRecs.map { (key, rec) ->
                        val v = rec?.totalCalories ?: 0
                        ChartDataPoint(
                            label = FitnessCalculator.shortDayLabel(key),
                            detailLabel = "${FitnessCalculator.shortMonthDayLabel(key)}: $v kcal",
                            value = v.toFloat()
                        )
                    },
                    durationSeries = dayRecs.map { (key, rec) ->
                        val v = rec?.totalWorkoutMinutes ?: 0
                        ChartDataPoint(
                            label = FitnessCalculator.shortDayLabel(key),
                            detailLabel = "${FitnessCalculator.shortMonthDayLabel(key)}: $v min",
                            value = v.toFloat()
                        )
                    },
                    distanceUnit = distanceUnit,
                    hasAnyData = hasAnyData
                )
            }

            ProgressTimeframe.MONTHLY -> {
                val keys = FitnessCalculator.dateKeysForPastDays(30)
                val dayRecs = keys.map { key -> key to recordMap[key] }
                val totalSteps = dayRecs.sumOf { it.second?.totalSteps ?: 0 }
                val totalCalories = dayRecs.sumOf { it.second?.totalCalories ?: 0 }
                val totalMinutes = dayRecs.sumOf { it.second?.totalWorkoutMinutes ?: 0 }
                val totalDistance = dayRecs.sumOf { it.second?.totalDistanceKm ?: 0.0 }
                val activeDays = dayRecs.count { (it.second?.totalSteps ?: 0) > 0 || (it.second?.totalWorkoutMinutes ?: 0) > 0 }

                ProgressUiState(
                    timeframe = timeframe,
                    totalSteps = totalSteps,
                    totalCalories = totalCalories,
                    totalWorkoutMinutes = totalMinutes,
                    totalDistanceKm = totalDistance,
                    avgDailySteps = totalSteps / 30,
                    activeDaysCount = activeDays,
                    stepGoal = stepGoal,
                    calorieGoal = calorieGoal,
                    durationGoal = durationGoal,
                    stepSeries = dayRecs.mapIndexed { idx, (key, rec) ->
                        val v = rec?.totalSteps ?: 0
                        val axisLabel = if (idx == 0 || idx == 9 || idx == 19 || idx == 29) {
                            FitnessCalculator.shortMonthDayLabel(key)
                        } else ""
                        ChartDataPoint(
                            label = axisLabel,
                            detailLabel = "${FitnessCalculator.shortMonthDayLabel(key)}: $v steps",
                            value = v.toFloat()
                        )
                    },
                    calorieSeries = dayRecs.mapIndexed { idx, (key, rec) ->
                        val v = rec?.totalCalories ?: 0
                        val axisLabel = if (idx == 0 || idx == 9 || idx == 19 || idx == 29) {
                            FitnessCalculator.shortMonthDayLabel(key)
                        } else ""
                        ChartDataPoint(
                            label = axisLabel,
                            detailLabel = "${FitnessCalculator.shortMonthDayLabel(key)}: $v kcal",
                            value = v.toFloat()
                        )
                    },
                    durationSeries = dayRecs.mapIndexed { idx, (key, rec) ->
                        val v = rec?.totalWorkoutMinutes ?: 0
                        val axisLabel = if (idx == 0 || idx == 9 || idx == 19 || idx == 29) {
                            FitnessCalculator.shortMonthDayLabel(key)
                        } else ""
                        ChartDataPoint(
                            label = axisLabel,
                            detailLabel = "${FitnessCalculator.shortMonthDayLabel(key)}: $v min",
                            value = v.toFloat()
                        )
                    },
                    distanceUnit = distanceUnit,
                    hasAnyData = hasAnyData
                )
            }
        }
    }
}
