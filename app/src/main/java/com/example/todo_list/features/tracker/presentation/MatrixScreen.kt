package com.example.todo_list.features.tracker.presentation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.todo_list.R
import com.example.todo_list.features.tracker.domain.model.HabitCategory
import com.example.todo_list.features.tracker.presentation.components.EmptyStateCard
import com.example.todo_list.features.tracker.presentation.components.HabitFilterSection
import com.example.todo_list.features.tracker.presentation.state.HabitItemUiModel
import com.example.todo_list.features.tracker.presentation.state.MatrixDayRowUiModel

/**
 * Pantalla de Matriz de Cumplimiento Mensual 100% stateless.
 * Renderiza únicamente modelos precalculados del ViewModel y delega eventos por lambdas.
 */
@Composable
fun MatrixScreen(
    visibleHabits: List<HabitItemUiModel>,
    totalHabitsCount: Int,
    matrixRows: List<MatrixDayRowUiModel>,
    selectedCategoryFilter: HabitCategory?,
    onCategoryFilterSelect: (HabitCategory?) -> Unit,
    onToggleCompletion: (day: Int, activityId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val horizontalScrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.matrix_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.matrix_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        HabitFilterSection(
            searchQuery = "",
            selectedCategoryFilter = selectedCategoryFilter,
            visibleCount = visibleHabits.size,
            totalCount = totalHabitsCount,
            onSearchQueryChange = {},
            onCategoryFilterSelect = onCategoryFilterSelect,
            showSearchField = false
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (visibleHabits.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.GridOff,
                title = stringResource(R.string.matrix_empty_title),
                subtitle = stringResource(R.string.matrix_empty_subtitle)
            )
            return@Column
        }

        Card(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(horizontalScrollState)
                    .padding(12.dp)
            ) {
                MatrixHeaderRow(visibleHabits = visibleHabits)

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(
                        items = matrixRows,
                        key = { it.dayNumber }
                    ) { row ->
                        MatrixDayRow(
                            row = row,
                            visibleHabits = visibleHabits,
                            onToggleCompletion = onToggleCompletion
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MatrixHeaderRow(
    visibleHabits: List<HabitItemUiModel>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.matrix_day_header),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(82.dp)
        )

        visibleHabits.forEach { habit ->
            Column(
                modifier = Modifier
                    .width(104.dp)
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.matrix_habit_target_caption, habit.targetDays),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = stringResource(R.string.matrix_daily_rate_header),
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(64.dp)
        )
    }
}

@Composable
private fun MatrixDayRow(
    row: MatrixDayRowUiModel,
    visibleHabits: List<HabitItemUiModel>,
    onToggleCompletion: (day: Int, activityId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val rowBackground by animateColorAsState(
        targetValue = when {
            row.isAllVisibleCompleted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            row.isToday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
            else -> Color.Transparent
        },
        label = "matrixRowBg"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(rowBackground)
            .padding(vertical = 2.dp, horizontal = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.width(78.dp)
        ) {
            Text(
                text = stringResource(R.string.matrix_day_label, row.dayNumber),
                style = MaterialTheme.typography.labelLarge,
                color = if (row.isToday) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            if (row.isToday) {
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(
                        text = stringResource(R.string.matrix_today_tag),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }

        visibleHabits.forEach { habit ->
            val isCompleted = habit.id in row.completedHabitIds
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.width(104.dp)
            ) {
                Checkbox(
                    checked = isCompleted,
                    onCheckedChange = {
                        onToggleCompletion(row.dayNumber, habit.id)
                    },
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary,
                        checkmarkColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.width(64.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (row.isAllVisibleCompleted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                contentColor = if (row.isAllVisibleCompleted) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            ) {
                Text(
                    text = row.formattedDailyPercentage,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
