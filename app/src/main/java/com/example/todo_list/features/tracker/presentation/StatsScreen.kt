package com.example.todo_list.features.tracker.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.todo_list.R
import com.example.todo_list.features.tracker.presentation.components.AnimatedProgressRing
import com.example.todo_list.features.tracker.presentation.components.CategoryBreakdownRow
import com.example.todo_list.features.tracker.presentation.components.EmptyStateCard
import com.example.todo_list.features.tracker.presentation.components.HabitItemCard
import com.example.todo_list.features.tracker.presentation.components.MonthlyPerformanceCurveCard
import com.example.todo_list.features.tracker.presentation.components.StatMetricCard
import com.example.todo_list.features.tracker.presentation.state.HabitStatsUiModel

/**
 * Pantalla de Estadísticas 100% stateless ("vista tonta").
 * No ejecuta ningún cálculo matemático ni formato; renderiza exclusivamente HabitStatsUiModel.
 */
@Composable
fun StatsScreen(
    totalHabitsCount: Int,
    totalDaysInMonth: Int,
    stats: HabitStatsUiModel,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "stats_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.stats_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.stats_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (totalHabitsCount == 0) {
            item(key = "stats_empty") {
                EmptyStateCard(
                    icon = Icons.Outlined.QueryStats,
                    title = stringResource(R.string.stats_empty_title),
                    subtitle = stringResource(R.string.stats_empty_subtitle)
                )
            }
            return@LazyColumn
        }

        item(key = "daily_performance_curve") {
            MonthlyPerformanceCurveCard(
                points = stats.dailyCurvePoints,
                totalDaysInMonth = totalDaysInMonth,
                maxYLabel = stats.formattedMaxYAxis,
                midYLabel = stats.formattedMidYAxis,
                peakDaySummary = stats.formattedPeakDaySummary
            )
        }

        item(key = "progress_ring") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedProgressRing(
                        progressFraction = stats.goalCompletionFraction,
                        formattedPercentage = stats.formattedGoalPercentage,
                        caption = stringResource(R.string.stats_ring_caption)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(
                            R.string.stats_active_days_helper,
                            stats.formattedActiveDays
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "kpi_row_1") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatMetricCard(
                    icon = Icons.Outlined.AutoGraph,
                    label = stringResource(R.string.stats_weighted_score_label),
                    value = stats.formattedWeightedPercentage,
                    helperText = stringResource(R.string.stats_weighted_score_helper),
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    icon = Icons.Outlined.CheckCircleOutline,
                    label = stringResource(R.string.stats_total_checkmarks_label),
                    value = stats.formattedTotalCheckmarks,
                    helperText = stringResource(
                        R.string.stats_matrix_occupancy_helper,
                        stats.formattedMatrixOccupancy
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "kpi_row_2") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatMetricCard(
                    icon = Icons.Outlined.LocalFireDepartment,
                    label = stringResource(R.string.stats_current_streak_label),
                    value = stats.currentStreakDays.toString(),
                    helperText = stringResource(R.string.stats_streak_helper),
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    icon = Icons.Outlined.EmojiEvents,
                    label = stringResource(R.string.stats_best_streak_label),
                    value = stats.bestStreakDays.toString(),
                    helperText = stringResource(R.string.stats_streak_helper),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (stats.categoryBreakdown.isNotEmpty()) {
            item(key = "category_breakdown") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.stats_category_breakdown_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        stats.categoryBreakdown.forEach { categoryStat ->
                            CategoryBreakdownRow(item = categoryStat)
                        }
                    }
                }
            }
        }

        if (stats.rankedHabits.isNotEmpty()) {
            item(key = "ranking_title") {
                Text(
                    text = stringResource(R.string.stats_ranking_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(
                items = stats.rankedHabits,
                key = { "rank_${it.id}" }
            ) { rankedHabit ->
                HabitItemCard(
                    habit = rankedHabit,
                    onDeleteClick = {},
                    showDeleteButton = false
                )
            }
        }
    }
}
