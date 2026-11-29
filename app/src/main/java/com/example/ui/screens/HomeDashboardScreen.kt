package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.WorkoutEntity
import com.example.domain.model.FitnessCalculator
import com.example.ui.components.ActivityProgressRing
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PastelMetricCard
import com.example.ui.components.WeeklyDayStrip
import com.example.ui.components.WorkoutItemCard
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.DashboardViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    dashboardViewModel: DashboardViewModel,
    appViewModel: AppViewModel,
    snackbarHostState: SnackbarHostState,
    onAddActivity: () -> Unit,
    onEditActivity: (Long) -> Unit,
    onOpenGoals: () -> Unit
) {
    val state by dashboardViewModel.uiState.collectAsStateWithLifecycle()
    val appState by appViewModel.uiState.collectAsStateWithLifecycle()
    var showStepDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        appViewModel.onPermissionResultChanged()
        appViewModel.setStepSensorEnabled(granted)
    }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            dashboardViewModel.clearFeedback()
        }
    }

    val userId = appState.loggedInUserId

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_dashboard_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 900.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Hero Daily Goal Ring Card
                    Card(
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Whatshot,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${state.currentStreakDays}-day streak",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Daily Activity Goal",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${state.todaySteps} / ${state.stepGoal} steps today",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                ActivityProgressRing(
                                    progress = state.overallProgress,
                                    centerValue = "${(state.overallProgress * 100).toInt()}%",
                                    centerLabel = "Daily Goal",
                                    size = 112.dp,
                                    strokeWidth = 12.dp,
                                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                                    indicatorColor = MaterialTheme.colorScheme.primary
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { showStepDialog = true },
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("log_steps_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Steps", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = onOpenGoals,
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("edit_goals_shortcut")
                                ) {
                                    Text("Goals", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    // 2x2 or 4-column Pastel Metric Grid
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DashboardMetricsRow1(state, Modifier.weight(1f))
                            DashboardMetricsRow2(state, Modifier.weight(1f))
                        }
                    } else {
                        DashboardMetricsRow1(state, Modifier.fillMaxWidth())
                        DashboardMetricsRow2(state, Modifier.fillMaxWidth())
                    }

                    // Step Sensor Card
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Sensors,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Live Step Counter Sensor",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = when {
                                            !appState.isSensorAvailable -> "Hardware step sensor unavailable; use manual logging"
                                            appState.preferences.stepSensorEnabled -> "Tracking steps automatically while active"
                                            else -> "Turn on to count steps from your device sensor"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = appState.preferences.stepSensorEnabled && appState.isSensorAvailable,
                                enabled = appState.isSensorAvailable,
                                onCheckedChange = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                    } else {
                                        appViewModel.setStepSensorEnabled(enable)
                                    }
                                },
                                modifier = Modifier.testTag("dashboard_sensor_switch")
                            )
                        }
                    }

                    // Weekly Summary Card
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Weekly Fitness Summary",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${state.weeklyTotalSteps} steps • ${FitnessCalculator.formatDuration(state.weeklyTotalMinutes)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            WeeklyDayStrip(
                                days = state.weeklySummary,
                                stepGoal = state.stepGoal
                            )
                        }
                    }

                    // Today's Activities Section Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today's Activities",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = onAddActivity,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("+ Log Activity")
                        }
                    }
                }
            }

            if (state.todayActivities.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                        title = "No activities logged today",
                        message = "Record a run, walk, gym session, or yoga flow to start filling your daily rings.",
                        actionLabel = "Log First Activity",
                        onAction = onAddActivity,
                        modifier = Modifier.widthIn(max = 900.dp)
                    )
                }
            } else {
                items(state.todayActivities, key = { it.id }) { activity ->
                    val workoutProxy = WorkoutEntity(
                        id = activity.id,
                        userId = activity.userId,
                        activityId = activity.id,
                        title = activity.name,
                        exerciseType = activity.exerciseType,
                        durationMinutes = activity.durationMinutes,
                        caloriesBurned = activity.caloriesBurned,
                        distanceKm = activity.distanceKm,
                        completedAt = activity.timestamp,
                        dateKey = activity.dateKey
                    )
                    WorkoutItemCard(
                        workout = workoutProxy,
                        distanceUnit = state.distanceUnit,
                        onEdit = { onEditActivity(activity.id) },
                        onDelete = { onEditActivity(activity.id) },
                        modifier = Modifier.widthIn(max = 900.dp)
                    )
                }
            }
        }
    }

    if (showStepDialog && userId != null) {
        AlertDialog(
            onDismissRequest = { showStepDialog = false },
            title = { Text("Log Steps Manually") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Add steps to today's progress or pick a quick preset.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(500, 1000, 2500).forEach { preset ->
                            FilledTonalButton(
                                onClick = {
                                    dashboardViewModel.addQuickSteps(userId, preset)
                                    showStepDialog = false
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("+$preset", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = state.manualStepsInput,
                        onValueChange = dashboardViewModel::onManualStepsInputChange,
                        label = { Text("Custom steps") },
                        isError = state.manualStepsError != null,
                        supportingText = state.manualStepsError?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_steps_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = state.manualStepsInput.toIntOrNull()
                        dashboardViewModel.submitManualSteps(userId)
                        if (parsed != null && parsed in 1..100_000) {
                            showStepDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_steps_button")
                ) {
                    Text("Add Steps")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStepDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DashboardMetricsRow1(state: com.example.ui.viewmodel.DashboardUiState, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PastelMetricCard(
            title = "Steps",
            value = "${state.todaySteps}",
            subtitle = "Goal: ${state.stepGoal}",
            progress = state.stepProgress,
            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f)
        )
        PastelMetricCard(
            title = "Calories",
            value = "${state.todayCalories} kcal",
            subtitle = "Goal: ${state.calorieGoal} kcal",
            progress = state.calorieProgress,
            icon = Icons.Rounded.LocalFireDepartment,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DashboardMetricsRow2(state: com.example.ui.viewmodel.DashboardUiState, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PastelMetricCard(
            title = "Workout Time",
            value = FitnessCalculator.formatDuration(state.todayWorkoutMinutes),
            subtitle = "Goal: ${state.workoutMinutesGoal}m",
            progress = state.durationProgress,
            icon = Icons.Rounded.Schedule,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.weight(1f)
        )
        PastelMetricCard(
            title = "Distance",
            value = FitnessCalculator.formatDistance(state.todayDistanceKm, state.distanceUnit),
            subtitle = "Walk + workouts",
            progress = (state.todayDistanceKm / 5.0).toFloat().coerceIn(0f, 1f),
            icon = Icons.Rounded.Route,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}
