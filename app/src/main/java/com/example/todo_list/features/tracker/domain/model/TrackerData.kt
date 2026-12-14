package com.example.todo_list.features.tracker.domain.model

import java.util.UUID

/**
 * Categorías de clasificación para los hábitos del usuario.
 */
enum class HabitCategory {
    HEALTH,
    FITNESS,
    STUDY,
    PRODUCTIVITY,
    MINDFULNESS
}

/**
 * Nivel de prioridad e impacto del hábito para el cálculo de puntaje ponderado.
 *
 * @property weight Factor multiplicador en el índice de rendimiento mensual.
 */
enum class HabitPriority(val weight: Int) {
    LOW(weight = 1),
    MEDIUM(weight = 2),
    HIGH(weight = 3)
}

/**
 * Entidad de dominio inmutable que representa un hábito configurado por el usuario.
 */
data class HabitActivity(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: HabitCategory = HabitCategory.PRODUCTIVITY,
    val priority: HabitPriority = HabitPriority.MEDIUM,
    val targetDaysPerMonth: Int = DEFAULT_TARGET_DAYS
) {
    companion object {
        const val MIN_TARGET_DAYS = 5
        const val MAX_TARGET_DAYS = 30
        const val DEFAULT_TARGET_DAYS = 20
    }
}

/**
 * Estado persistente global del seguimiento mensual de hábitos.
 */
data class MonthProgress(
    val monthName: String = DEFAULT_MONTH_NAME,
    val totalDaysInMonth: Int = DEFAULT_DAYS_IN_MONTH,
    val activities: List<HabitActivity> = emptyList(),
    val dailyCompletions: Map<Int, List<String>> = emptyMap()
) {
    companion object {
        const val DEFAULT_MONTH_NAME = "Octubre 2026"
        const val DEFAULT_DAYS_IN_MONTH = 30
    }
}
