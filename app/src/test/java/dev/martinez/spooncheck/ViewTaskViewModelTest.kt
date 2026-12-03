package dev.martinez.spooncheck

import dev.martinez.spooncheck.modelsandstate.AppTheme
import dev.martinez.spooncheck.modelsandstate.Category
import dev.martinez.spooncheck.modelsandstate.Priority
import dev.martinez.spooncheck.modelsandstate.ViewTaskUIState
import dev.martinez.spooncheck.viewmodels.ViewTaskViewModel
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class ViewTaskViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `loaded task maps every display field for priority and category cases`() = runTest {
        listOf(Priority.Low to Category.Hygiene, Priority.Critical to Category.School)
            .forEachIndexed { index, (priority, category) ->
                val task =
                    taskFixture(
                            index.toLong() + 10,
                            priority = priority,
                            dueDate = LocalDate(2026, 7, index + 1),
                            dueTime = LocalTime(index + 8, 15),
                        )
                        .copy(category = category)
                val repository = FakeTaskRepository().apply { lookupTask = task }
                val viewModel =
                    ViewTaskViewModel(task.id, repository, FakeThemeRepository(AppTheme.DARK))
                advanceUntilIdle()

                val state = viewModel.uiState.value as ViewTaskUIState.Content
                assertEquals(task.title, state.title)
                assertEquals(task.description, state.description)
                assertEquals(priority, state.priority)
                assertEquals(category, state.category)
                assertEquals(task.dueDate, state.dueDate)
                assertEquals(task.dueTime, state.dueTime)
                assertEquals(AppTheme.DARK, state.theme)
                assertFalse(state.isLoading)
                assertFalse(state.isRecurring)
                assertFalse(state.notificationsOn)
                assertEquals(listOf(task.id), repository.lookupIds)
            }
    }

    @Test
    fun `lookup exception produces generic error state`() = runTest {
        val repository =
            FakeTaskRepository().apply { lookupFailure = IllegalStateException("offline") }
        val viewModel = ViewTaskViewModel(9, repository, FakeThemeRepository(AppTheme.BEACH))
        advanceUntilIdle()

        assertEquals(
            ViewTaskUIState.Error("Unable to load task", AppTheme.BEACH),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `loadTask can recover from an error and performs a new lookup`() = runTest {
        val task = taskFixture(8)
        val repository = FakeTaskRepository().apply { lookupFailure = IllegalStateException() }
        val viewModel = ViewTaskViewModel(task.id, repository, FakeThemeRepository(AppTheme.FOREST))
        advanceUntilIdle()
        repository.lookupFailure = null
        repository.lookupTask = task

        viewModel.loadTask()
        advanceUntilIdle()

        assertEquals(listOf(task.id, task.id), repository.lookupIds)
        assertEquals(task.title, (viewModel.uiState.value as ViewTaskUIState.Content).title)
    }
}
