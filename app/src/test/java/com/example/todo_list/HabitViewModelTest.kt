package com.example.todo_list

import com.example.todo_list.features.tracker.data.datasource.SeedHabitDataSource
import com.example.todo_list.features.tracker.data.repository.HabitRepository
import com.example.todo_list.features.tracker.domain.model.CurrentMonthInfo
import com.example.todo_list.features.tracker.domain.model.HabitActivity
import com.example.todo_list.features.tracker.domain.model.HabitCategory
import com.example.todo_list.features.tracker.domain.model.HabitPriority
import com.example.todo_list.features.tracker.domain.model.MonthProgress
import com.example.todo_list.features.tracker.domain.model.SystemDateProvider
import com.example.todo_list.features.tracker.presentation.HabitViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class HabitViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val fixedMonthInfo = CurrentMonthInfo(
        monthName = "Diciembre 2026",
        totalDaysInMonth = 31,
        currentDayOfMonth = 14,
        formattedCurrentDate = "14 dic 2026"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `SystemDateProvider formats December 2026 with 31 days`() {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 14)
        }
        val info = SystemDateProvider.currentMonthInfo(calendar)

        assertEquals("Diciembre 2026", info.monthName)
        assertEquals(31, info.totalDaysInMonth)
        assertEquals(14, info.currentDayOfMonth)
        assertEquals("14 dic 2026", info.formattedCurrentDate)
    }

    @Test
    fun `percentages never exceed 100 percent even when completed days surpass target`() = runTest {
        val habit = HabitActivity(
            id = "h1",
            name = "Correr",
            category = HabitCategory.FITNESS,
            priority = HabitPriority.HIGH,
            targetDaysPerMonth = 5
        )
        val completions = (1..12).associateWith { listOf("h1") }
        val fakeRepo = FakeHabitRepository(
            MonthProgress(
                activities = listOf(habit),
                dailyCompletions = completions
            )
        )

        val viewModel = HabitViewModel(fakeRepo, fixedMonthInfo)
        val state = viewModel.uiState.value

        assertEquals(1f, state.stats.goalCompletionFraction, 0.001f)
        assertEquals("100%", state.stats.formattedGoalPercentage)
        assertEquals("100%", state.stats.formattedWeightedPercentage)
        assertTrue(state.visibleHabits.first().isGoalReached)
    }

    @Test
    fun `adding valid habit persists in repository and clears draft input`() = runTest {
        val fakeRepo = FakeHabitRepository(MonthProgress())
        val viewModel = HabitViewModel(fakeRepo, fixedMonthInfo)

        viewModel.onDraftNameChanged("Estudiar concurrencia")
        viewModel.onDraftCategorySelected(HabitCategory.STUDY)
        viewModel.onDraftPrioritySelected(HabitPriority.HIGH)
        viewModel.onDraftTargetDaysChanged(18f)
        viewModel.onSubmitNewHabit()

        val state = viewModel.uiState.value
        assertEquals("", state.draftHabitName)
        assertNull(state.nameErrorResId)
        assertEquals(1, state.totalHabitsCount)
        assertEquals("Estudiar concurrencia", state.visibleHabits.first().name)
        assertEquals(18, state.visibleHabits.first().targetDays)
    }

    @Test
    fun `duplicate or short habit names emit validation error without saving`() = runTest {
        val existing = HabitActivity(id = "h1", name = "Leer")
        val fakeRepo = FakeHabitRepository(MonthProgress(activities = listOf(existing)))
        val viewModel = HabitViewModel(fakeRepo, fixedMonthInfo)

        viewModel.onDraftNameChanged("ab")
        viewModel.onSubmitNewHabit()
        assertNotNull(viewModel.uiState.value.nameErrorResId)
        assertEquals(1, viewModel.uiState.value.totalHabitsCount)

        viewModel.onDraftNameChanged("leer")
        viewModel.onSubmitNewHabit()
        assertNotNull(viewModel.uiState.value.nameErrorResId)
        assertEquals(1, viewModel.uiState.value.totalHabitsCount)
    }

    @Test
    fun `removing habit cleans orphaned completions and updates active streak anchored to today`() = runTest {
        val h1 = HabitActivity(id = "h1", name = "Hábito A", targetDaysPerMonth = 10)
        val h2 = HabitActivity(id = "h2", name = "Hábito B", targetDaysPerMonth = 10)
        val fakeRepo = FakeHabitRepository(
            MonthProgress(
                activities = listOf(h1, h2),
                dailyCompletions = mapOf(
                    5 to listOf("h2"),
                    6 to listOf("h2"),
                    12 to listOf("h1"),
                    13 to listOf("h1", "h2"),
                    14 to listOf("h2")
                )
            )
        )
        val viewModel = HabitViewModel(fakeRepo, fixedMonthInfo)
        assertEquals(3, viewModel.uiState.value.stats.bestStreakDays)
        assertEquals(3, viewModel.uiState.value.stats.currentStreakDays)

        viewModel.onRemoveHabit("h1")

        val state = viewModel.uiState.value
        assertEquals(1, state.totalHabitsCount)
        assertEquals("4", state.stats.formattedTotalCheckmarks)
        assertEquals(2, state.stats.currentStreakDays)

        // Si se desmarcan hoy (día 14) y ayer (día 13), la racha actual pasa a 0 aunque exista mejor racha de 2
        viewModel.onToggleActivityCompletion(14, "h2")
        viewModel.onToggleActivityCompletion(13, "h2")
        assertEquals(0, viewModel.uiState.value.stats.currentStreakDays)
        assertEquals(2, viewModel.uiState.value.stats.bestStreakDays)
    }

    @Test
    fun `daily performance curve points update reactively on toggle completion (RF-5)`() = runTest {
        val h1 = HabitActivity(id = "h1", name = "Leer 20 mins")
        val h2 = HabitActivity(id = "h2", name = "Correr")
        val fakeRepo = FakeHabitRepository(
            MonthProgress(
                totalDaysInMonth = 31,
                activities = listOf(h1, h2)
            )
        )
        val viewModel = HabitViewModel(fakeRepo, fixedMonthInfo)

        viewModel.onToggleActivityCompletion(day = 14, activityId = "h1")
        viewModel.onToggleActivityCompletion(day = 14, activityId = "h2")

        val day14Point = viewModel.uiState.value.stats.dailyCurvePoints.first { it.dayNumber == 14 }
        assertEquals(2, day14Point.completedCount)
        assertEquals(1f, day14Point.normalizedRatio, 0.001f)
        assertEquals("D14 (2)", viewModel.uiState.value.stats.formattedPeakDaySummary)
    }

    private class FakeHabitRepository(initial: MonthProgress) : HabitRepository {
        private val flow = MutableStateFlow(initial)
        override val progressFlow: Flow<MonthProgress> = flow

        override suspend fun saveProgress(progress: MonthProgress) {
            flow.value = progress
        }

        override suspend fun resetToSeedData() {
            flow.value = SeedHabitDataSource.createFallbackSeedProgress()
        }
    }
}
