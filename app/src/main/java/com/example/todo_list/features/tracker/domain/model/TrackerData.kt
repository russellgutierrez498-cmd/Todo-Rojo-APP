package com.example.todo_list.features.tracker.domain.model

import java.util.Calendar
import java.util.UUID

/**
 * Información de calendario sincronizada con la fecha local del dispositivo (minSdk 24 compatible).
 */
data class CurrentMonthInfo(
    val monthName: String,
    val totalDaysInMonth: Int,
    val currentDayOfMonth: Int,
    val formattedCurrentDate: String
)

object SystemDateProvider {

    private val spanishMonths = arrayOf(
        "Enero",
        "Febrero",
        "Marzo",
        "Abril",
        "Mayo",
        "Junio",
        "Julio",
        "Agosto",
        "Septiembre",
        "Octubre",
        "Noviembre",
        "Diciembre"
    )

    private val spanishShortMonths = arrayOf(
        "ene",
        "feb",
        "mar",
        "abr",
        "may",
        "jun",
        "jul",
        "ago",
        "sep",
        "oct",
        "nov",
        "dic"
    )

    fun currentMonthInfo(calendar: Calendar = Calendar.getInstance()): CurrentMonthInfo {
        val monthIndex = calendar.get(Calendar.MONTH).coerceIn(0, 11)
        val year = calendar.get(Calendar.YEAR)
        val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
        val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH).coerceIn(28, 31)

        val monthLabel = "${spanishMonths[monthIndex]} $year"
        val shortDateLabel = "$dayOfMonth ${spanishShortMonths[monthIndex]} $year"

        return CurrentMonthInfo(
            monthName = monthLabel,
            totalDaysInMonth = maxDays,
            currentDayOfMonth = dayOfMonth.coerceIn(1, maxDays),
            formattedCurrentDate = shortDateLabel
        )
    }
}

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
        const val MAX_TARGET_DAYS = 31
        const val DEFAULT_TARGET_DAYS = 20
    }
}

/**
 * Estado persistente global del seguimiento mensual de hábitos.
 */
data class MonthProgress(
    val monthName: String = SystemDateProvider.currentMonthInfo().monthName,
    val totalDaysInMonth: Int = SystemDateProvider.currentMonthInfo().totalDaysInMonth,
    val activities: List<HabitActivity> = emptyList(),
    val dailyCompletions: Map<Int, List<String>> = emptyMap()
)
