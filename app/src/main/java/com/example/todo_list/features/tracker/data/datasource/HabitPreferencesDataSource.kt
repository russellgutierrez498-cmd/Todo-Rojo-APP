package com.example.todo_list.features.tracker.data.datasource

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.todo_list.features.tracker.domain.model.HabitActivity
import com.example.todo_list.features.tracker.domain.model.HabitCategory
import com.example.todo_list.features.tracker.domain.model.HabitPriority
import com.example.todo_list.features.tracker.domain.model.MonthProgress
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.habitDataStore by preferencesDataStore(name = "habit_prefs")

/**
 * Fuente de datos de persistencia clave-valor basada en Jetpack DataStore (Preferences).
 * Cumple con la restricción estricta de almacenamiento sin SQLite/Room ni APIs externas.
 */
class HabitPreferencesDataSource(
    private val context: Context,
    private val gson: Gson = Gson()
) {

    val storedProgressFlow: Flow<MonthProgress?> = context.habitDataStore.data.map { preferences ->
        val rawJson = preferences[PROGRESS_KEY]
        if (rawJson.isNullOrBlank()) {
            null
        } else {
            HabitJsonMapper.fromJsonOrNull(rawJson, gson)
        }
    }

    suspend fun saveProgress(progress: MonthProgress) {
        context.habitDataStore.edit { preferences ->
            preferences[PROGRESS_KEY] = gson.toJson(progress)
        }
    }

    suspend fun clearProgress() {
        context.habitDataStore.edit { preferences ->
            preferences.remove(PROGRESS_KEY)
        }
    }

    companion object {
        private val PROGRESS_KEY = stringPreferencesKey("month_progress")
    }
}

/**
 * DTOs anulables y mapeador defensivo para deserializar JSON con seguridad de tipos en Kotlin,
 * garantizando retrocompatibilidad con datos previos y cero advertencias de compilación.
 */
internal object HabitJsonMapper {

    private data class HabitActivityDto(
        val id: String? = null,
        val name: String? = null,
        val category: String? = null,
        val priority: String? = null,
        val targetDaysPerMonth: Int? = null
    )

    private data class MonthProgressDto(
        val monthName: String? = null,
        val totalDaysInMonth: Int? = null,
        val activities: List<HabitActivityDto?>? = null,
        val dailyCompletions: Map<String, List<String?>?>? = null
    )

    fun fromJsonOrNull(json: String, gson: Gson): MonthProgress? {
        return runCatching {
            val dto = gson.fromJson(json, MonthProgressDto::class.java) ?: return null
            mapToDomain(dto)
        }.getOrNull()
    }

    private fun mapToDomain(dto: MonthProgressDto): MonthProgress {
        val safeMonthName = dto.monthName?.takeIf { it.isNotBlank() }
            ?: MonthProgress.DEFAULT_MONTH_NAME

        val safeTotalDays = (dto.totalDaysInMonth ?: MonthProgress.DEFAULT_DAYS_IN_MONTH)
            .takeIf { it > 0 }
            ?: MonthProgress.DEFAULT_DAYS_IN_MONTH

        val safeActivities = dto.activities.orEmpty().mapNotNull { item ->
            val trimmedName = item?.name?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val parsedCategory = item.category?.let { rawCategory ->
                HabitCategory.entries.firstOrNull { it.name == rawCategory }
            } ?: HabitCategory.PRODUCTIVITY

            val parsedPriority = item.priority?.let { rawPriority ->
                HabitPriority.entries.firstOrNull { it.name == rawPriority }
            } ?: HabitPriority.MEDIUM

            val rawTarget = item.targetDaysPerMonth ?: HabitActivity.DEFAULT_TARGET_DAYS
            val safeTarget = if (rawTarget <= 0) {
                HabitActivity.DEFAULT_TARGET_DAYS
            } else {
                rawTarget.coerceIn(HabitActivity.MIN_TARGET_DAYS, safeTotalDays)
            }

            HabitActivity(
                id = item.id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                name = trimmedName,
                category = parsedCategory,
                priority = parsedPriority,
                targetDaysPerMonth = safeTarget
            )
        }

        val activeIds = safeActivities.map { it.id }.toSet()
        val safeCompletions = buildMap<Int, List<String>> {
            dto.dailyCompletions.orEmpty().forEach { (dayKey, rawIds) ->
                val day = dayKey.toIntOrNull()
                if (day != null && day in 1..safeTotalDays) {
                    val cleanIds = rawIds.orEmpty()
                        .filterNotNull()
                        .filter { it in activeIds }
                        .distinct()
                    if (cleanIds.isNotEmpty()) {
                        put(day, cleanIds)
                    }
                }
            }
        }

        return MonthProgress(
            monthName = safeMonthName,
            totalDaysInMonth = safeTotalDays,
            activities = safeActivities,
            dailyCompletions = safeCompletions
        )
    }
}
