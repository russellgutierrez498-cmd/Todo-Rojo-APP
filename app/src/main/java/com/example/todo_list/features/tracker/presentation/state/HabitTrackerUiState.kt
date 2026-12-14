package com.example.todo_list.features.tracker.presentation.state

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.todo_list.R
import com.example.todo_list.features.tracker.domain.model.HabitActivity
import com.example.todo_list.features.tracker.domain.model.HabitCategory
import com.example.todo_list.features.tracker.domain.model.HabitPriority
import com.example.todo_list.features.tracker.domain.model.SystemDateProvider

/**
 * Pestañas de navegación principal controladas desde el estado único.
 */
enum class TrackerTab(@param:StringRes val titleResId: Int) {
    ACTIVITIES(R.string.nav_activities),
    MATRIX(R.string.nav_matrix),
    STATS(R.string.nav_stats)
}

/**
 * Mapeo de recursos de texto para categorías y prioridades evitando cadenas fijas en la UI.
 */
@get:StringRes
val HabitCategory.labelResId: Int
    get() = when (this) {
        HabitCategory.HEALTH -> R.string.category_health
        HabitCategory.FITNESS -> R.string.category_fitness
        HabitCategory.STUDY -> R.string.category_study
        HabitCategory.PRODUCTIVITY -> R.string.category_productivity
        HabitCategory.MINDFULNESS -> R.string.category_mindfulness
    }

@get:StringRes
val HabitPriority.labelResId: Int
    get() = when (this) {
        HabitPriority.LOW -> R.string.priority_low
        HabitPriority.MEDIUM -> R.string.priority_medium
        HabitPriority.HIGH -> R.string.priority_high
    }

@get:StringRes
val HabitPriority.shortLabelResId: Int
    get() = when (this) {
        HabitPriority.LOW -> R.string.priority_short_low
        HabitPriority.MEDIUM -> R.string.priority_short_medium
        HabitPriority.HIGH -> R.string.priority_short_high
    }

/**
 * Modelo inmutable precalculado para renderizar una tarjeta de hábito sin lógica en la UI.
 */
@Immutable
data class HabitItemUiModel(
    val id: String,
    val name: String,
    val category: HabitCategory,
    val priority: HabitPriority,
    val targetDays: Int,
    val completedDays: Int,
    val progressFraction: Float,
    val formattedDaysRatio: String,
    val formattedPercentage: String,
    val isGoalReached: Boolean
)

/**
 * Modelo inmutable de una fila diaria para la cuadrícula de progreso mensual.
 */
@Immutable
data class MatrixDayRowUiModel(
    val dayNumber: Int,
    val isToday: Boolean,
    val completedHabitIds: Set<String>,
    val dailyCompletionFraction: Float,
    val formattedDailyPercentage: String,
    val isAllVisibleCompleted: Boolean
)

/**
 * Modelo inmutable de rendimiento agrupado por categoría.
 */
@Immutable
data class CategoryStatUiModel(
    val category: HabitCategory,
    val habitCount: Int,
    val progressFraction: Float,
    val formattedPercentage: String
)

/**
 * Punto diario pre-normalizado para trazar la curva de rendimiento mensual en Compose Canvas (RF-5).
 */
@Immutable
data class DailyPerformancePointUiModel(
    val dayNumber: Int,
    val completedCount: Int,
    val normalizedRatio: Float
)

/**
 * Resumen analítico pre-formateado por el ViewModel para consumo directo en la vista.
 */
@Immutable
data class HabitStatsUiModel(
    val goalCompletionFraction: Float = 0f,
    val formattedGoalPercentage: String = "0%",
    val weightedScoreFraction: Float = 0f,
    val formattedWeightedPercentage: String = "0%",
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val formattedTotalCheckmarks: String = "0",
    val formattedMatrixOccupancy: String = "0%",
    val formattedActiveDays: String = "0 / 31",
    val dailyCurvePoints: List<DailyPerformancePointUiModel> = emptyList(),
    val formattedMaxYAxis: String = "0",
    val formattedMidYAxis: String = "0",
    val formattedPeakDaySummary: String = "—",
    val categoryBreakdown: List<CategoryStatUiModel> = emptyList(),
    val rankedHabits: List<HabitItemUiModel> = emptyList()
)

/**
 * Estado único e inmutable (Single UI State) expuesto mediante StateFlow bajo el ciclo UDF.
 */
@Immutable
data class HabitTrackerUiState(
    val isLoading: Boolean = true,
    val monthName: String = SystemDateProvider.currentMonthInfo().monthName,
    val formattedCurrentDate: String = SystemDateProvider.currentMonthInfo().formattedCurrentDate,
    val currentDayOfMonth: Int = SystemDateProvider.currentMonthInfo().currentDayOfMonth,
    val totalDaysInMonth: Int = SystemDateProvider.currentMonthInfo().totalDaysInMonth,
    val selectedTab: TrackerTab = TrackerTab.ACTIVITIES,
    val isFormExpanded: Boolean = true,
    val draftHabitName: String = "",
    val draftCategory: HabitCategory = HabitCategory.STUDY,
    val draftPriority: HabitPriority = HabitPriority.MEDIUM,
    val draftTargetDays: Int = HabitActivity.DEFAULT_TARGET_DAYS,
    @param:StringRes val nameErrorResId: Int? = null,
    val searchQuery: String = "",
    val selectedCategoryFilter: HabitCategory? = null,
    val isResetDialogVisible: Boolean = false,
    val totalHabitsCount: Int = 0,
    val visibleHabits: List<HabitItemUiModel> = emptyList(),
    val matrixRows: List<MatrixDayRowUiModel> = emptyList(),
    val stats: HabitStatsUiModel = HabitStatsUiModel(),
    @param:StringRes val snackbarMessageResId: Int? = null
)
