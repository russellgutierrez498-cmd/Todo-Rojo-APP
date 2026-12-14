package com.example.todo_list.features.tracker.data.datasource

import android.content.Context
import com.example.todo_list.R
import com.example.todo_list.features.tracker.domain.model.HabitActivity
import com.example.todo_list.features.tracker.domain.model.HabitCategory
import com.example.todo_list.features.tracker.domain.model.HabitPriority
import com.example.todo_list.features.tracker.domain.model.MonthProgress
import com.example.todo_list.features.tracker.domain.model.SystemDateProvider
import com.google.gson.Gson

/**
 * Fuente de datos local encargada de proveer la carga inicial (datos base/semilla)
 * desde el archivo de recursos JSON local (res/raw/seed_habits.json).
 */
class SeedHabitDataSource(
    private val context: Context,
    private val gson: Gson = Gson()
) {

    fun loadSeedProgress(): MonthProgress {
        val jsonText = runCatching {
            context.resources
                .openRawResource(R.raw.seed_habits)
                .bufferedReader()
                .use { it.readText() }
        }.getOrNull()

        return jsonText?.let { HabitJsonMapper.fromJsonOrNull(it, gson) }
            ?: createFallbackSeedProgress()
    }

    companion object {
        fun createFallbackSeedProgress(): MonthProgress {
            val monthInfo = SystemDateProvider.currentMonthInfo()
            val today = monthInfo.currentDayOfMonth

            val reading = HabitActivity(
                id = "seed-habit-reading",
                name = "Leer 20 mins",
                category = HabitCategory.STUDY,
                priority = HabitPriority.HIGH,
                targetDaysPerMonth = 22
            )
            val running = HabitActivity(
                id = "seed-habit-running",
                name = "Correr",
                category = HabitCategory.FITNESS,
                priority = HabitPriority.HIGH,
                targetDaysPerMonth = 18
            )
            val workout = HabitActivity(
                id = "seed-habit-workout",
                name = "Hacer ejercicio",
                category = HabitCategory.FITNESS,
                priority = HabitPriority.MEDIUM,
                targetDaysPerMonth = 20
            )

            val completions = buildMap<Int, List<String>> {
                if (today - 2 >= 1) put(today - 2, listOf(reading.id, workout.id))
                if (today - 1 >= 1) put(today - 1, listOf(reading.id, running.id, workout.id))
                put(today, listOf(reading.id, running.id))
            }

            return MonthProgress(
                monthName = monthInfo.monthName,
                totalDaysInMonth = monthInfo.totalDaysInMonth,
                activities = listOf(reading, running, workout),
                dailyCompletions = completions
            )
        }
    }
}
