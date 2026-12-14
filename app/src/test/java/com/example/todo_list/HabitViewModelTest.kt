package com.example.todo_list

import com.example.todo_list.features.tracker.data.datasource.SeedHabitDataSource
import com.example.todo_list.features.tracker.data.repository.HabitRepository
import com.example.todo_list.features.tracker.domain.model.HabitActivity
import com.example.todo_list.features.tracker.domain.model.HabitCategory
import com.example.todo_list.features.tracker.domain.model.HabitPriority
import com.example.todo_list.features.tracker.domain.model.MonthProgress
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

@OptIn(ExperimentalCoroutinesApi::class)
class HabitViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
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

        val viewModel = HabitViewModel(fakeRepo)
        val state = viewModel.uiState.value

        assertEquals(1f, state.stats.goalCompletionFraction, 0.001f)
        assertEquals("100%", state.stats.formattedGoalPercentage)
        assertEquals("100%", state.stats.formattedWeightedPercentage)
        assertTrue(state.visibleHabits.first().isGoalReached)
    }

    @Test
    fun `adding valid habit persists in repository and clears draft input`() = runTest {
        val fakeRepo = FakeHabitRepository(MonthProgress())
        val viewModel = HabitViewModel(fakeRepo)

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
        val viewModel = HabitViewModel(fakeRepo)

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
    fun `removing habit cleans orphaned daily completions and recalculates streaks`() = runTest {
        val h1 = HabitActivity(id = "h1", name = "Hábito A", targetDaysPerMonth = 10)
        val h2 = HabitActivity(id = "h2", name = "Hábito B", targetDaysPerMonth = 10)
        val fakeRepo = FakeHabitRepository(
            MonthProgress(
                activities = listOf(h1, h2),
                dailyCompletions = mapOf(
                    1 to listOf("h1"),
                    2 to listOf("h1", "h2"),
                    3 to listOf("h2")
                )
            )
        )
        val viewModel = HabitViewModel(fakeRepo)
        assertEquals(3, viewModel.uiState.value.stats.bestStreakDays)

        viewModel.onRemoveHabit("h1")

        val state = viewModel.uiState.value
        assertEquals(1, state.totalHabitsCount)
        assertEquals("2", state.stats.formattedTotalCheckmarks)
        assertEquals(2, state.stats.currentStreakDays)
    }

    @Test
    fun `daily performance curve points update reactively on toggle completion (RF-5)`() = runTest {
        val h1 = HabitActivity(id = "h1", name = "Leer 20 mins")
        val h2 = HabitActivity(id = "h2", name = "Correr")
        val fakeRepo = FakeHabitRepository(
            MonthProgress(
                totalDaysInMonth = 30,
                activities = listOf(h1, h2)
            )
        )
        val viewModel = HabitViewModel(fakeRepo)

        viewModel.onToggleActivityCompletion(day = 5, activityId = "h1")
        viewModel.onToggleActivityCompletion(day = 5, activityId = "h2")

        val day5Point = viewModel.uiState.value.stats.dailyCurvePoints.first { it.dayNumber == 5 }
        assertEquals(2, day5Point.completedCount)
        assertEquals(1f, day5Point.normalizedRatio, 0.001f)
        assertEquals("D5 (2)", viewModel.uiState.value.stats.formattedPeakDaySummary)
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
