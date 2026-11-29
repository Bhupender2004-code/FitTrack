package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.WorkoutEntity
import com.example.domain.model.ExerciseType
import com.example.domain.model.FitnessCalculator
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.WorkoutItemCard
import com.example.ui.components.exerciseIcon
import com.example.ui.viewmodel.WorkoutsViewModel

@Composable
fun WorkoutHistoryScreen(
    viewModel: WorkoutsViewModel,
    snackbarHostState: SnackbarHostState,
    onAddActivity: () -> Unit,
    onEditActivity: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDeleteWorkout by remember { mutableStateOf<WorkoutEntity?>(null) }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("workout_history_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 900.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Weekly Workout Summary Banner
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Weekly Workout Time",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = FitnessCalculator.formatDuration(state.weeklyTotalMinutes),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${state.weeklyWorkoutCount} sessions in the last 7 days",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "${state.totalCaloriesFiltered} kcal",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Shown",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Exercise Type Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.selectedFilter == null,
                        onClick = { viewModel.selectFilter(null) },
                        label = { Text("All") },
                        modifier = Modifier.testTag("filter_chip_all")
                    )
                    ExerciseType.entries.forEach { type ->
                        FilterChip(
                            selected = state.selectedFilter == type,
                            onClick = { viewModel.selectFilter(type) },
                            label = { Text(type.displayName) },
                            leadingIcon = {
                                Icon(
                                    imageVector = exerciseIcon(type),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("filter_chip_${type.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (state.workouts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.FitnessCenter,
                    title = if (state.selectedFilter == null) "No workouts recorded yet" else "No ${state.selectedFilter?.displayName} workouts",
                    message = "Tap below to log a workout session with automatic calorie calculation.",
                    actionLabel = "Log Workout",
                    onAction = onAddActivity,
                    modifier = Modifier.widthIn(max = 900.dp)
                )
            }
        } else {
            items(state.workouts, key = { it.id }) { workout ->
                WorkoutItemCard(
                    workout = workout,
                    distanceUnit = state.distanceUnit,
                    onEdit = { onEditActivity(workout.activityId) },
                    onDelete = { pendingDeleteWorkout = workout },
                    modifier = Modifier.widthIn(max = 900.dp)
                )
            }
        }
    }

    pendingDeleteWorkout?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteWorkout = null },
            title = { Text("Delete Workout?") },
            text = { Text("Remove \"${target.title}\" from your workout history?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteWorkout(target.activityId)
                        pendingDeleteWorkout = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteWorkout = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
