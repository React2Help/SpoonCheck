@file:OptIn(ExperimentalCoroutinesApi::class)

package dev.martinez.spooncheck

import dev.martinez.spooncheck.database.Event
import dev.martinez.spooncheck.database.Task
import dev.martinez.spooncheck.modelsandstate.DayRange
import dev.martinez.spooncheck.viewmodels.PatternsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PatternsViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `completed task and event counts are independently derived`() = runTest {
        val cases =
            listOf(
                Case(emptyList(), emptyList(), 0, 0),
                Case(generatedTasks(3, completedIndexes = setOf(0, 2)), emptyList(), 2, 0),
                Case(emptyList(), generatedEvents(3, completedIndexes = setOf(1)), 0, 1),
                Case(
                    generatedTasks(4, completedIndexes = setOf(1, 3)),
                    generatedEvents(2, completedIndexes = setOf(0)),
                    2,
                    1,
                ),
            )
        cases.forEach { case ->
            val viewModel =
                PatternsViewModel(FakeTaskRepository(case.tasks), FakeEventRepository(case.events))
            observe(viewModel)
            assertEquals(case.completedTasks, viewModel.uiState.value.completedTasks)
            assertEquals(case.completedEvents, viewModel.uiState.value.completedEvents)
            assertEquals(DayRange.TWO_WEEKS, viewModel.uiState.value.completionsRange)
        }
    }

    @Test
    fun `state follows later task and event emissions`() = runTest {
        val tasks = FakeTaskRepository()
        val events = FakeEventRepository()
        val viewModel = PatternsViewModel(tasks, events)
        observe(viewModel)

        tasks.emit(generatedTasks(2, completedIndexes = setOf(0)))
        events.emit(generatedEvents(3, completedIndexes = setOf(0, 2)))
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.completedTasks)
        assertEquals(2, viewModel.uiState.value.completedEvents)
    }

    private fun TestScope.observe(viewModel: PatternsViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()
    }

    private data class Case(
        val tasks: List<Task>,
        val events: List<Event>,
        val completedTasks: Int,
        val completedEvents: Int,
    )
}
