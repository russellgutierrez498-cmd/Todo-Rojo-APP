package com.example.todo_list.features.tracker.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.todo_list.R
import com.example.todo_list.features.tracker.domain.model.HabitCategory
import com.example.todo_list.features.tracker.domain.model.HabitPriority
import com.example.todo_list.features.tracker.presentation.components.EmptyStateCard
import com.example.todo_list.features.tracker.presentation.components.HabitFilterSection
import com.example.todo_list.features.tracker.presentation.components.HabitFormCard
import com.example.todo_list.features.tracker.presentation.components.HabitItemCard
import com.example.todo_list.features.tracker.presentation.components.MonthOverviewBanner
import com.example.todo_list.features.tracker.presentation.state.HabitItemUiModel

/**
 * Pantalla de gestión de hábitos 100% stateless (desacoplada del ViewModel).
 * Recibe estado inmutable y emite eventos hacia arriba mediante State Hoisting.
 */
@Composable
fun ActivitiesScreen(
    monthName: String,
    formattedCurrentDate: String,
    totalDaysInMonth: Int,
    totalHabitsCount: Int,
    formattedGoalPercentage: String,
    currentStreakDays: Int,
    isFormExpanded: Boolean,
    draftHabitName: String,
    draftCategory: HabitCategory,
    draftPriority: HabitPriority,
    draftTargetDays: Int,
    @StringRes nameErrorResId: Int?,
    searchQuery: String,
    selectedCategoryFilter: HabitCategory?,
    visibleHabits: List<HabitItemUiModel>,
    onToggleFormExpanded: () -> Unit,
    onDraftNameChange: (String) -> Unit,
    onDraftCategorySelect: (HabitCategory) -> Unit,
    onDraftPrioritySelect: (HabitPriority) -> Unit,
    onDraftTargetDaysChange: (Float) -> Unit,
    onSubmitHabit: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCategoryFilterSelect: (HabitCategory?) -> Unit,
    onRemoveHabit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "overview_banner") {
            MonthOverviewBanner(
                monthName = monthName,
                formattedCurrentDate = formattedCurrentDate,
                activeHabitsCount = totalHabitsCount,
                formattedGoalPercentage = formattedGoalPercentage,
                currentStreakDays = currentStreakDays
            )
        }

        item(key = "habit_form") {
            HabitFormCard(
                isExpanded = isFormExpanded,
                draftName = draftHabitName,
                selectedCategory = draftCategory,
                selectedPriority = draftPriority,
                targetDays = draftTargetDays,
                maxTargetDays = totalDaysInMonth,
                nameErrorResId = nameErrorResId,
                onToggleExpanded = onToggleFormExpanded,
                onNameChange = onDraftNameChange,
                onCategorySelect = onDraftCategorySelect,
                onPrioritySelect = onDraftPrioritySelect,
                onTargetDaysChange = onDraftTargetDaysChange,
                onSubmit = onSubmitHabit
            )
        }

        item(key = "filter_bar") {
            HabitFilterSection(
                searchQuery = searchQuery,
                selectedCategoryFilter = selectedCategoryFilter,
                visibleCount = visibleHabits.size,
                totalCount = totalHabitsCount,
                onSearchQueryChange = onSearchQueryChange,
                onCategoryFilterSelect = onCategoryFilterSelect
            )
        }

        if (visibleHabits.isEmpty()) {
            item(key = "empty_state") {
                if (totalHabitsCount == 0) {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Outlined.PlaylistAdd,
                        title = stringResource(R.string.empty_habits_title),
                        subtitle = stringResource(R.string.empty_habits_subtitle)
                    )
                } else {
                    EmptyStateCard(
                        icon = Icons.Outlined.FilterAltOff,
                        title = stringResource(R.string.empty_filtered_title),
                        subtitle = stringResource(R.string.empty_filtered_subtitle)
                    )
                }
            }
        } else {
            items(
                items = visibleHabits,
                key = { it.id }
            ) { habit ->
                HabitItemCard(
                    habit = habit,
                    onDeleteClick = { onRemoveHabit(habit.id) }
                )
            }
        }
    }
}
