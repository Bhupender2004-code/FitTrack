package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.FitnessCalculator
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InteractiveAreaLineChartCard
import com.example.ui.components.InteractiveBarChartCard
import com.example.ui.viewmodel.ProgressTimeframe
import com.example.ui.viewmodel.ProgressViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel,
    onAddActivity: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("progress_screen_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 920.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Timeframe Segmented Switcher
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("progress_timeframe_selector")
                    ) {
                        ProgressTimeframe.entries.forEachIndexed { index, tf ->
                            SegmentedButton(
                                selected = state.timeframe == tf,
                                onClick = { viewModel.selectTimeframe(tf) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = ProgressTimeframe.entries.size
                                ),
                                modifier = Modifier.testTag("timeframe_${tf.name.lowercase()}")
                            ) {
                                Text(tf.label)
                            }
                        }
                    }

                    // Summary KPI Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProgressKpiTile(
                            label = "Steps",
                            value = "${state.totalSteps}",
                            helper = if (state.timeframe == ProgressTimeframe.DAILY) "Today" else "${state.avgDailySteps}/day avg",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        ProgressKpiTile(
                            label = "Calories",
                            value = "${state.totalCalories}",
                            helper = "kcal burned",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        ProgressKpiTile(
                            label = "Workouts",
                            value = FitnessCalculator.formatDuration(state.totalWorkoutMinutes),
                            helper = FitnessCalculator.formatDistance(state.totalDistanceKm, state.distanceUnit),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!state.hasAnyData) {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Rounded.ShowChart,
                            title = "Your progress charts await",
                            message = "Log your first workout or daily steps to see interactive step, calorie, and duration trends.",
                            actionLabel = "Log Activity",
                            onAction = onAddActivity
                        )
                    }

                    val stepTarget = if (state.timeframe == ProgressTimeframe.DAILY) null else state.stepGoal.toFloat()
                    val durationTarget = if (state.timeframe == ProgressTimeframe.DAILY) null else state.durationGoal.toFloat()

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            InteractiveBarChartCard(
                                title = "Step-Count Progress",
                                subtitle = "Tap any bar to inspect exact steps",
                                points = state.stepSeries,
                                targetValue = stepTarget,
                                barColor = MaterialTheme.colorScheme.primary,
                                barContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            InteractiveAreaLineChartCard(
                                title = "Calories Burned",
                                subtitle = "Tap a point to view kcal burned",
                                points = state.calorieSeries,
                                targetValue = if (state.timeframe == ProgressTimeframe.DAILY) null else state.calorieGoal.toFloat(),
                                lineColor = MaterialTheme.colorScheme.secondary,
                                fillContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        InteractiveBarChartCard(
                            title = "Step-Count Progress",
                            subtitle = "Tap any bar to inspect exact steps",
                            points = state.stepSeries,
                            targetValue = stepTarget,
                            barColor = MaterialTheme.colorScheme.primary,
                            barContainerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        InteractiveAreaLineChartCard(
                            title = "Calories Burned",
                            subtitle = "Tap a point to view kcal burned",
                            points = state.calorieSeries,
                            targetValue = if (state.timeframe == ProgressTimeframe.DAILY) null else state.calorieGoal.toFloat(),
                            lineColor = MaterialTheme.colorScheme.secondary,
                            fillContainerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    }

                    InteractiveBarChartCard(
                        title = "Workout Duration",
                        subtitle = "${state.activeDaysCount} active day(s) in ${state.timeframe.label.lowercase()} view",
                        points = state.durationSeries,
                        targetValue = durationTarget,
                        barColor = MaterialTheme.colorScheme.tertiary,
                        barContainerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressKpiTile(
    label: String,
    value: String,
    helper: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor.copy(alpha = 0.8f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Text(
                text = helper,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.78f)
            )
        }
    }
}
