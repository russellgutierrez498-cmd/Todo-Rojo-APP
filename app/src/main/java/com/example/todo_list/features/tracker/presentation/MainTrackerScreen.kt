package com.example.todo_list.features.tracker.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todo_list.R
import com.example.todo_list.features.tracker.domain.model.HabitCategory
import com.example.todo_list.features.tracker.domain.model.HabitPriority
import com.example.todo_list.features.tracker.presentation.state.HabitTrackerUiState
import com.example.todo_list.features.tracker.presentation.state.TrackerTab

/**
 * Punto de conexión único entre el ViewModel y la jerarquía de Composables stateless.
 * Consume el StateFlow respetando el ciclo de vida mediante collectAsStateWithLifecycle().
 */
@Composable
fun MainTrackerScreen(
    viewModel: HabitViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.snackbarMessageResId) {
        val messageResId = uiState.snackbarMessageResId ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = context.getString(messageResId))
        viewModel.onSnackbarConsumed()
    }

    MainTrackerContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onTabSelect = viewModel::onTabSelected,
        onToggleFormExpanded = viewModel::onToggleFormExpanded,
        onDraftNameChange = viewModel::onDraftNameChanged,
        onDraftCategorySelect = viewModel::onDraftCategorySelected,
        onDraftPrioritySelect = viewModel::onDraftPrioritySelected,
        onDraftTargetDaysChange = viewModel::onDraftTargetDaysChanged,
        onSubmitHabit = viewModel::onSubmitNewHabit,
        onSearchQueryChange = viewModel::onSearchQueryChanged,
        onCategoryFilterSelect = viewModel::onCategoryFilterSelected,
        onRemoveHabit = viewModel::onRemoveHabit,
        onToggleCompletion = viewModel::onToggleActivityCompletion,
        onRequestResetSeed = viewModel::onRequestResetToSeed,
        onDismissResetDialog = viewModel::onDismissResetDialog,
        onConfirmResetSeed = viewModel::onConfirmResetToSeed,
        modifier = modifier
    )
}

/**
 * Contenedor principal 100% stateless desacoplado del ViewModel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTrackerContent(
    uiState: HabitTrackerUiState,
    snackbarHostState: SnackbarHostState,
    onTabSelect: (TrackerTab) -> Unit,
    onToggleFormExpanded: () -> Unit,
    onDraftNameChange: (String) -> Unit,
    onDraftCategorySelect: (HabitCategory) -> Unit,
    onDraftPrioritySelect: (HabitPriority) -> Unit,
    onDraftTargetDaysChange: (Float) -> Unit,
    onSubmitHabit: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCategoryFilterSelect: (HabitCategory?) -> Unit,
    onRemoveHabit: (String) -> Unit,
    onToggleCompletion: (Int, String) -> Unit,
    onRequestResetSeed: () -> Unit,
    onDismissResetDialog: () -> Unit,
    onConfirmResetSeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.isResetDialogVisible) {
        AlertDialog(
            onDismissRequest = onDismissResetDialog,
            title = { Text(text = stringResource(R.string.dialog_reset_title)) },
            text = { Text(text = stringResource(R.string.dialog_reset_message)) },
            confirmButton = {
                TextButton(onClick = onConfirmResetSeed) {
                    Text(text = stringResource(R.string.dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissResetDialog) {
                    Text(text = stringResource(R.string.dialog_cancel))
                }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(R.string.top_bar_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRequestResetSeed) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = stringResource(R.string.action_reset_seed),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                TrackerTab.entries.forEach { tab ->
                    val label = stringResource(tab.titleResId)
                    NavigationBarItem(
                        selected = uiState.selectedTab == tab,
                        onClick = { onTabSelect(tab) },
                        icon = {
                            Icon(
                                imageVector = tab.iconVector(),
                                contentDescription = label
                            )
                        },
                        label = { Text(text = label) }
                    )
                }
            }
        }
    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            color = MaterialTheme.colorScheme.background
        ) {
            when (uiState.selectedTab) {
                TrackerTab.ACTIVITIES -> ActivitiesScreen(
                    monthName = uiState.monthName,
                    formattedCurrentDate = uiState.formattedCurrentDate,
                    totalDaysInMonth = uiState.totalDaysInMonth,
                    totalHabitsCount = uiState.totalHabitsCount,
                    formattedGoalPercentage = uiState.stats.formattedGoalPercentage,
                    currentStreakDays = uiState.stats.currentStreakDays,
                    isFormExpanded = uiState.isFormExpanded,
                    draftHabitName = uiState.draftHabitName,
                    draftCategory = uiState.draftCategory,
                    draftPriority = uiState.draftPriority,
                    draftTargetDays = uiState.draftTargetDays,
                    nameErrorResId = uiState.nameErrorResId,
                    searchQuery = uiState.searchQuery,
                    selectedCategoryFilter = uiState.selectedCategoryFilter,
                    visibleHabits = uiState.visibleHabits,
                    onToggleFormExpanded = onToggleFormExpanded,
                    onDraftNameChange = onDraftNameChange,
                    onDraftCategorySelect = onDraftCategorySelect,
                    onDraftPrioritySelect = onDraftPrioritySelect,
                    onDraftTargetDaysChange = onDraftTargetDaysChange,
                    onSubmitHabit = onSubmitHabit,
                    onSearchQueryChange = onSearchQueryChange,
                    onCategoryFilterSelect = onCategoryFilterSelect,
                    onRemoveHabit = onRemoveHabit
                )

                TrackerTab.MATRIX -> MatrixScreen(
                    visibleHabits = uiState.visibleHabits,
                    totalHabitsCount = uiState.totalHabitsCount,
                    matrixRows = uiState.matrixRows,
                    selectedCategoryFilter = uiState.selectedCategoryFilter,
                    onCategoryFilterSelect = onCategoryFilterSelect,
                    onToggleCompletion = onToggleCompletion
                )

                TrackerTab.STATS -> StatsScreen(
                    totalHabitsCount = uiState.totalHabitsCount,
                    totalDaysInMonth = uiState.totalDaysInMonth,
                    stats = uiState.stats
                )
            }
        }
    }
}

private fun TrackerTab.iconVector(): ImageVector = when (this) {
    TrackerTab.ACTIVITIES -> Icons.Outlined.Checklist
    TrackerTab.MATRIX -> Icons.Outlined.CalendarMonth
    TrackerTab.STATS -> Icons.Outlined.Insights
}
