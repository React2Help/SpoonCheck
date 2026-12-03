@file:OptIn(ExperimentalCoroutinesApi::class)

package dev.martinez.spooncheck

import dev.martinez.spooncheck.database.Task
import dev.martinez.spooncheck.modelsandstate.DashboardActions
import dev.martinez.spooncheck.modelsandstate.Priority
import dev.martinez.spooncheck.viewmodels.DashboardViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DashboardViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `consumed spoons is derived from completed tasks only`() = runTest {
        listOf(
                emptyList<Task>() to 0,
                generatedTasks(1) to 0,
                generatedTasks(1, completedIndexes = setOf(0)).map { it.copy(spoons = 3) } to 3,
                listOf(
                    taskFixture(1, spoons = 5),
                    taskFixture(2, true, spoons = 2),
                    taskFixture(3, true, spoons = 4),
                ) to 6,
            )
            .forEach { (tasks, expected) ->
                val viewModel = DashboardViewModel(FakeTaskRepository(tasks))
                observe(viewModel)
                assertEquals(expected, viewModel.uiState.value.consumedSpoons)
            }
    }

    @Test
    fun `important tasks exclude done and low priority tasks then sort and limit`() = runTest {
        val tasks =
            listOf(
                taskFixture(1, priority = Priority.Low),
                taskFixture(2, isDone = true, priority = Priority.Critical),
                taskFixture(3, priority = Priority.High, dueDate = LocalDate(2026, 6, 1)),
                taskFixture(4, priority = Priority.Critical, dueDate = LocalDate(2026, 6, 3)),
                taskFixture(
                    5,
                    priority = Priority.Critical,
                    dueDate = LocalDate(2026, 6, 2),
                    dueTime = LocalTime(8, 0),
                ),
            )
        val viewModel = DashboardViewModel(FakeTaskRepository(tasks))
        observe(viewModel)

        assertEquals(listOf(5L, 4L), viewModel.uiState.value.importantTasks.map { it.id })
    }

    @Test
    fun `completion actions forward values without optimistic state mutation`() = runTest {
        val repository = FakeTaskRepository(generatedTasks(1, firstId = 42))
        val viewModel = DashboardViewModel(repository)
        observe(viewModel)
        viewModel.onAction(DashboardActions.OnTaskCompletionChanged(42, true))
        advanceUntilIdle()
        assertEquals(listOf(42L to true), repository.completionCalls)
        assertEquals(0, viewModel.uiState.value.consumedSpoons)
    }

    private fun TestScope.observe(viewModel: DashboardViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()
    }
}
