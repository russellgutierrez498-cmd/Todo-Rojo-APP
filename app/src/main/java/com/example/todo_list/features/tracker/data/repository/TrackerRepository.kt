package com.example.todo_list.features.tracker.data.repository

import android.content.Context
import com.example.todo_list.features.tracker.data.datasource.HabitPreferencesDataSource
import com.example.todo_list.features.tracker.data.datasource.SeedHabitDataSource
import com.example.todo_list.features.tracker.domain.model.MonthProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Contrato del repositorio para desacoplar la capa de presentación de las fuentes de datos
 * y facilitar pruebas unitarias en memoria.
 */
interface HabitRepository {
    val progressFlow: Flow<MonthProgress>
    suspend fun saveProgress(progress: MonthProgress)
    suspend fun resetToSeedData()
}

/**
 * Implementación Single Source of Truth (SSOT) que orquesta la persistencia local en DataStore
 * con la carga inicial semilla desde recursos JSON locales.
 */
class TrackerRepository(
    private val preferencesDataSource: HabitPreferencesDataSource,
    private val seedDataSource: SeedHabitDataSource
) : HabitRepository {

    constructor(context: Context) : this(
        preferencesDataSource = HabitPreferencesDataSource(context.applicationContext),
        seedDataSource = SeedHabitDataSource(context.applicationContext)
    )

    override val progressFlow: Flow<MonthProgress> =
        preferencesDataSource.storedProgressFlow.map { storedProgress ->
            storedProgress ?: seedDataSource.loadSeedProgress()
        }

    override suspend fun saveProgress(progress: MonthProgress) {
        preferencesDataSource.saveProgress(progress)
    }

    override suspend fun resetToSeedData() {
        val seed = seedDataSource.loadSeedProgress()
        preferencesDataSource.saveProgress(seed)
    }
}
