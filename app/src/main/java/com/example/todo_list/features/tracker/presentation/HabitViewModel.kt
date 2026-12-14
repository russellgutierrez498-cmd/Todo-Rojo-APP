package com.example.todo_list.features.tracker.presentation

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.todo_list.R
import com.example.todo_list.features.tracker.data.repository.HabitRepository
import com.example.todo_list.features.tracker.domain.model.CurrentMonthInfo
import com.example.todo_list.features.tracker.domain.model.HabitActivity
import com.example.todo_list.features.tracker.domain.model.HabitCategory
import com.example.todo_list.features.tracker.domain.model.HabitPriority
import com.example.todo_list.features.tracker.domain.model.MonthProgress
import com.example.todo_list.features.tracker.domain.model.SystemDateProvider
import com.example.todo_list.features.tracker.presentation.state.CategoryStatUiModel
import com.example.todo_list.features.tracker.presentation.state.DailyPerformancePointUiModel
import com.example.todo_list.features.tracker.presentation.state.HabitItemUiModel
import com.example.todo_list.features.tracker.presentation.state.HabitStatsUiModel
import com.example.todo_list.features.tracker.presentation.state.HabitTrackerUiState
import com.example.todo_list.features.tracker.presentation.state.MatrixDayRowUiModel
import com.example.todo_list.features.tracker.presentation.state.TrackerTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/**
 * ViewModel central que implementa el patrón Backing Property (_uiState / uiState)
 * y el Flujo Unidireccional de Datos (UDF).
 */
class HabitViewModel(
    private val repository: HabitRepository,
    private val monthInfo: CurrentMonthInfo = SystemDateProvider.currentMonthInfo()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HabitTrackerUiState(
            monthName = monthInfo.monthName,
            formattedCurrentDate = monthInfo.formattedCurrentDate,
            currentDayOfMonth = monthInfo.currentDayOfMonth,
            totalDaysInMonth = monthInfo.totalDaysInMonth
        )
    )
    val uiState: StateFlow<HabitTrackerUiState> = _uiState.asStateFlow()

    private var currentDomainProgress: MonthProgress = MonthProgress(
        monthName = monthInfo.monthName,
        totalDaysInMonth = monthInfo.totalDaysInMonth
    )

    init {
        observePersistedProgress()
    }

    private fun observePersistedProgress() {
        viewModelScope.launch {
            repository.progressFlow.collect { domainProgress ->
                val synchronizedProgress = domainProgress.copy(
                    monthName = monthInfo.monthName,
                    totalDaysInMonth = monthInfo.totalDaysInMonth
                )
                currentDomainProgress = synchronizedProgress
                _uiState.update { previousState ->
                    recomputeDerivedState(
                        baseState = previousState.copy(isLoading = false),
                        progress = synchronizedProgress
                    )
                }
            }
        }
    }

    fun onTabSelected(tab: TrackerTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onToggleFormExpanded() {
        _uiState.update { it.copy(isFormExpanded = !it.isFormExpanded) }
    }

    fun onDraftNameChanged(newName: String) {
        _uiState.update {
            it.copy(
                draftHabitName = newName,
                nameErrorResId = null
            )
        }
    }

    fun onDraftCategorySelected(category: HabitCategory) {
        _uiState.update { it.copy(draftCategory = category) }
    }

    fun onDraftPrioritySelected(priority: HabitPriority) {
        _uiState.update { it.copy(draftPriority = priority) }
    }

    fun onDraftTargetDaysChanged(targetDays: Float) {
        val maxDays = _uiState.value.totalDaysInMonth.coerceAtLeast(HabitActivity.MIN_TARGET_DAYS)
        val coercedDays = targetDays.roundToInt().coerceIn(
            HabitActivity.MIN_TARGET_DAYS,
            maxDays
        )
        _uiState.update { it.copy(draftTargetDays = coercedDays) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { previous ->
            recomputeDerivedState(
                baseState = previous.copy(searchQuery = query),
                progress = currentDomainProgress
            )
        }
    }

    fun onCategoryFilterSelected(category: HabitCategory?) {
        _uiState.update { previous ->
            val toggledFilter = if (previous.selectedCategoryFilter == category) null else category
            recomputeDerivedState(
                baseState = previous.copy(selectedCategoryFilter = toggledFilter),
                progress = currentDomainProgress
            )
        }
    }

    fun onSubmitNewHabit() {
        val snapshot = _uiState.value
        val trimmedName = snapshot.draftHabitName.trim()

        val validationError = validateHabitName(
            candidateName = trimmedName,
            existingActivities = currentDomainProgress.activities
        )
        if (validationError != null) {
            _uiState.update { it.copy(nameErrorResId = validationError) }
            return
        }

        val newHabit = HabitActivity(
            name = trimmedName,
            category = snapshot.draftCategory,
            priority = snapshot.draftPriority,
            targetDaysPerMonth = snapshot.draftTargetDays.coerceIn(
                HabitActivity.MIN_TARGET_DAYS,
                currentDomainProgress.totalDaysInMonth
            )
        )

        val updatedProgress = currentDomainProgress.copy(
            activities = currentDomainProgress.activities + newHabit
        )

        _uiState.update {
            it.copy(
                draftHabitName = "",
                nameErrorResId = null,
                snackbarMessageResId = R.string.msg_habit_added
            )
        }

        viewModelScope.launch {
            repository.saveProgress(updatedProgress)
        }
    }

    fun onRemoveHabit(activityId: String) {
        val updatedActivities = currentDomainProgress.activities.filterNot { it.id == activityId }
        val updatedCompletions = currentDomainProgress.dailyCompletions
            .mapValues { (_, completedIds) -> completedIds.filterNot { it == activityId } }
            .filterValues { it.isNotEmpty() }

        val updatedProgress = currentDomainProgress.copy(
            activities = updatedActivities,
            dailyCompletions = updatedCompletions
        )

        _uiState.update { it.copy(snackbarMessageResId = R.string.msg_habit_removed) }

        viewModelScope.launch {
            repository.saveProgress(updatedProgress)
        }
    }

    fun onToggleActivityCompletion(day: Int, activityId: String) {
        if (day !in 1..currentDomainProgress.totalDaysInMonth) return

        val dayCompletions = currentDomainProgress.dailyCompletions[day].orEmpty()
        val updatedDayList = if (activityId in dayCompletions) {
            dayCompletions - activityId
        } else {
            dayCompletions + activityId
        }

        val updatedMap = if (updatedDayList.isEmpty()) {
            currentDomainProgress.dailyCompletions - day
        } else {
            currentDomainProgress.dailyCompletions + (day to updatedDayList)
        }

        val updatedProgress = currentDomainProgress.copy(dailyCompletions = updatedMap)

        viewModelScope.launch {
            repository.saveProgress(updatedProgress)
        }
    }

    fun onRequestResetToSeed() {
        _uiState.update { it.copy(isResetDialogVisible = true) }
    }

    fun onDismissResetDialog() {
        _uiState.update { it.copy(isResetDialogVisible = false) }
    }

    fun onConfirmResetToSeed() {
        _uiState.update {
            it.copy(
                isResetDialogVisible = false,
                searchQuery = "",
                selectedCategoryFilter = null,
                snackbarMessageResId = R.string.msg_seed_restored
            )
        }
        viewModelScope.launch {
            repository.resetToSeedData()
        }
    }

    fun onSnackbarConsumed() {
        _uiState.update { it.copy(snackbarMessageResId = null) }
    }

    @StringRes
    private fun validateHabitName(
        candidateName: String,
        existingActivities: List<HabitActivity>
    ): Int? {
        return when {
            candidateName.isEmpty() -> R.string.error_empty_habit_name
            candidateName.length < MIN_HABIT_NAME_LENGTH -> R.string.error_habit_name_too_short
            existingActivities.any { it.name.equals(candidateName, ignoreCase = true) } ->
                R.string.error_duplicate_habit_name
            else -> null
        }
    }

    private fun recomputeDerivedState(
        baseState: HabitTrackerUiState,
        progress: MonthProgress
    ): HabitTrackerUiState {
        val totalDays = monthInfo.totalDaysInMonth.coerceAtLeast(1)
        val todayDay = monthInfo.currentDayOfMonth.coerceIn(1, totalDays)
        val activeIds = progress.activities.map { it.id }.toSet()

        val completionsByDay: Map<Int, Set<String>> = (1..totalDays).associateWith { day ->
            progress.dailyCompletions[day].orEmpty()
                .filter { it in activeIds }
                .toSet()
        }

        val allHabitUiModels = progress.activities.map { activity ->
            val completedCount = completionsByDay.values.count { activity.id in it }
            val safeTarget = activity.targetDaysPerMonth.coerceIn(1, totalDays)
            val fraction = (completedCount.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
            HabitItemUiModel(
                id = activity.id,
                name = activity.name,
                category = activity.category,
                priority = activity.priority,
                targetDays = safeTarget,
                completedDays = completedCount,
                progressFraction = fraction,
                formattedDaysRatio = "$completedCount/$safeTarget",
                formattedPercentage = formatPercentage(fraction),
                isGoalReached = completedCount >= safeTarget
            )
        }

        val normalizedQuery = baseState.searchQuery.trim().lowercase()
        val filteredHabits = allHabitUiModels.filter { item ->
            val matchesCategory = baseState.selectedCategoryFilter == null ||
                item.category == baseState.selectedCategoryFilter
            val matchesQuery = normalizedQuery.isEmpty() ||
                item.name.lowercase().contains(normalizedQuery)
            matchesCategory && matchesQuery
        }

        val filteredIds = filteredHabits.map { it.id }.toSet()
        val matrixRows = (1..totalDays).map { day ->
            val completedInDay = completionsByDay[day].orEmpty()
            val completedVisibleCount = if (filteredIds.isEmpty()) {
                0
            } else {
                completedInDay.count { it in filteredIds }
            }
            val dailyFraction = if (filteredIds.isEmpty()) {
                0f
            } else {
                (completedVisibleCount.toFloat() / filteredIds.size.toFloat()).coerceIn(0f, 1f)
            }
            MatrixDayRowUiModel(
                dayNumber = day,
                isToday = day == todayDay,
                completedHabitIds = completedInDay,
                dailyCompletionFraction = dailyFraction,
                formattedDailyPercentage = formatPercentage(dailyFraction),
                isAllVisibleCompleted = filteredIds.isNotEmpty() &&
                    completedVisibleCount == filteredIds.size
            )
        }

        val stats = buildMonthlyStats(
            allHabits = allHabitUiModels,
            completionsByDay = completionsByDay,
            totalDays = totalDays,
            todayDay = todayDay
        )

        return baseState.copy(
            monthName = monthInfo.monthName,
            formattedCurrentDate = monthInfo.formattedCurrentDate,
            currentDayOfMonth = todayDay,
            totalDaysInMonth = totalDays,
            draftTargetDays = baseState.draftTargetDays.coerceIn(
                HabitActivity.MIN_TARGET_DAYS,
                totalDays
            ),
            totalHabitsCount = allHabitUiModels.size,
            visibleHabits = filteredHabits,
            matrixRows = matrixRows,
            stats = stats
        )
    }

    private fun buildMonthlyStats(
        allHabits: List<HabitItemUiModel>,
        completionsByDay: Map<Int, Set<String>>,
        totalDays: Int,
        todayDay: Int
    ): HabitStatsUiModel {
        if (allHabits.isEmpty()) {
            return HabitStatsUiModel(
                formattedActiveDays = "0 / $totalDays"
            )
        }

        val totalTargetDays = allHabits.sumOf { it.targetDays }.coerceAtLeast(1)
        val cappedCompletedForGoals = allHabits.sumOf { minOf(it.completedDays, it.targetDays) }
        val goalCompletionFraction =
            (cappedCompletedForGoals.toFloat() / totalTargetDays.toFloat()).coerceIn(0f, 1f)

        val maxWeightedPoints = allHabits.sumOf { it.targetDays * it.priority.weight }.coerceAtLeast(1)
        val earnedWeightedPoints = allHabits.sumOf {
            minOf(it.completedDays, it.targetDays) * it.priority.weight
        }
        val weightedFraction =
            (earnedWeightedPoints.toFloat() / maxWeightedPoints.toFloat()).coerceIn(0f, 1f)

        val totalCheckmarks = allHabits.sumOf { it.completedDays }
        val totalMatrixSlots = (allHabits.size * totalDays).coerceAtLeast(1)
        val occupancyFraction =
            (totalCheckmarks.toFloat() / totalMatrixSlots.toFloat()).coerceIn(0f, 1f)

        val activeDaysCount = completionsByDay.values.count { it.isNotEmpty() }
        val (currentStreak, bestStreak) = calculateStreaks(
            completionsByDay = completionsByDay,
            totalDays = totalDays,
            todayDay = todayDay
        )

        val maxActivitiesAxis = allHabits.size.coerceAtLeast(1)
        val dailyCurvePoints = (1..totalDays).map { day ->
            val count = completionsByDay[day].orEmpty().size
            val ratio = (count.toFloat() / maxActivitiesAxis.toFloat()).coerceIn(0f, 1f)
            DailyPerformancePointUiModel(
                dayNumber = day,
                completedCount = count,
                normalizedRatio = ratio
            )
        }
        val peakPoint = dailyCurvePoints
            .filter { it.completedCount > 0 }
            .maxByOrNull { it.completedCount }
        val peakSummary = if (peakPoint != null) {
            "D${peakPoint.dayNumber} (${peakPoint.completedCount})"
        } else {
            "0"
        }
        val midAxisLabel = if (maxActivitiesAxis >= 2) {
            (maxActivitiesAxis / 2.0).let { half ->
                if (maxActivitiesAxis % 2 == 0) {
                    half.toInt().toString()
                } else {
                    String.format(Locale.US, "%.1f", half)
                }
            }
        } else {
            "0.5"
        }

        val categoryBreakdown = allHabits
            .groupBy { it.category }
            .map { (category, habitsInCategory) ->
                val catTarget = habitsInCategory.sumOf { it.targetDays }.coerceAtLeast(1)
                val catDone = habitsInCategory.sumOf { minOf(it.completedDays, it.targetDays) }
                val catFraction = (catDone.toFloat() / catTarget.toFloat()).coerceIn(0f, 1f)
                CategoryStatUiModel(
                    category = category,
                    habitCount = habitsInCategory.size,
                    progressFraction = catFraction,
                    formattedPercentage = formatPercentage(catFraction)
                )
            }
            .sortedByDescending { it.progressFraction }

        val rankedHabits = allHabits.sortedWith(
            compareByDescending<HabitItemUiModel> { it.progressFraction }
                .thenByDescending { it.priority.weight }
                .thenBy { it.name }
        )

        return HabitStatsUiModel(
            goalCompletionFraction = goalCompletionFraction,
            formattedGoalPercentage = formatPercentage(goalCompletionFraction),
            weightedScoreFraction = weightedFraction,
            formattedWeightedPercentage = formatPercentage(weightedFraction),
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            formattedTotalCheckmarks = totalCheckmarks.toString(),
            formattedMatrixOccupancy = formatPercentage(occupancyFraction),
            formattedActiveDays = "$activeDaysCount / $totalDays",
            dailyCurvePoints = dailyCurvePoints,
            formattedMaxYAxis = maxActivitiesAxis.toString(),
            formattedMidYAxis = midAxisLabel,
            formattedPeakDaySummary = peakSummary,
            categoryBreakdown = categoryBreakdown,
            rankedHabits = rankedHabits
        )
    }

    /**
     * Calcula la mejor racha del mes y la racha vigente respecto al día actual (hoy o ayer).
     */
    private fun calculateStreaks(
        completionsByDay: Map<Int, Set<String>>,
        totalDays: Int,
        todayDay: Int
    ): Pair<Int, Int> {
        var bestStreak = 0
        var runningStreak = 0

        for (day in 1..totalDays) {
            if (completionsByDay[day].orEmpty().isNotEmpty()) {
                runningStreak++
                if (runningStreak > bestStreak) {
                    bestStreak = runningStreak
                }
            } else {
                runningStreak = 0
            }
        }

        val safeToday = todayDay.coerceIn(1, totalDays)
        val anchorDay = when {
            completionsByDay[safeToday].orEmpty().isNotEmpty() -> safeToday
            safeToday > 1 && completionsByDay[safeToday - 1].orEmpty().isNotEmpty() -> safeToday - 1
            else -> return 0 to bestStreak
        }

        var currentStreak = 0
        for (day in anchorDay downTo 1) {
            if (completionsByDay[day].orEmpty().isNotEmpty()) {
                currentStreak++
            } else {
                break
            }
        }

        return currentStreak to bestStreak
    }

    private fun formatPercentage(fraction: Float): String {
        val percent = (fraction.coerceIn(0f, 1f) * 100f).roundToInt()
        return "$percent%"
    }

    companion object {
        private const val MIN_HABIT_NAME_LENGTH = 3

        fun provideFactory(repository: HabitRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(HabitViewModel::class.java)) {
                        return HabitViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
