@file:OptIn(ExperimentalCoroutinesApi::class)

package dev.martinez.spooncheck

import dev.martinez.spooncheck.modelsandstate.Category
import dev.martinez.spooncheck.modelsandstate.Priority
import dev.martinez.spooncheck.modelsandstate.TaskCreationActions
import dev.martinez.spooncheck.viewmodels.TaskCreationViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TaskCreationViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `primitive form actions update their matching field`() {
        Category.entries.forEach { category ->
            val viewModel = TaskCreationViewModel(FakeTaskRepository())
            viewModel.onAction(TaskCreationActions.OnCategoryChanged(category))
            assertEquals(category, viewModel.uiState.value.category)
        }
        Priority.entries.forEach { priority ->
            val viewModel = TaskCreationViewModel(FakeTaskRepository())
            viewModel.onAction(TaskCreationActions.OnPriorityChanged(priority))
            assertEquals(priority, viewModel.uiState.value.priority)
        }
        listOf(false, true).forEach { value ->
            val viewModel = TaskCreationViewModel(FakeTaskRepository())
            viewModel.onAction(TaskCreationActions.OnNotificationsChanged(value))
            assertEquals(value, viewModel.uiState.value.notificationsOn)
            viewModel.onAction(TaskCreationActions.OnRecursChanged(value))
            assertEquals(value, viewModel.uiState.value.isRecurring)
        }
    }

    @Test
    fun `selection and validation actions preserve their current unvalidated values`() {
        listOf(0, 1, 5, 99).forEach { value ->
            val viewModel = TaskCreationViewModel(FakeTaskRepository())
            viewModel.onAction(TaskCreationActions.OnSpoonSelectedChanged(value))
            assertEquals(value, viewModel.uiState.value.spoons)
            viewModel.onAction(TaskCreationActions.OnSelectedSpoonsChanged(value))
            assertEquals(value, viewModel.uiState.value.selectedSpoons)
        }
        val viewModel = TaskCreationViewModel(FakeTaskRepository())
        viewModel.onAction(TaskCreationActions.SetTitleError(true))
        viewModel.onAction(TaskCreationActions.SetDateError(true))
        viewModel.onAction(TaskCreationActions.ClearDateError)
        assertTrue(viewModel.uiState.value.titleError)
        assertFalse(viewModel.uiState.value.dateError)
    }

    @Test
    fun `save maps every action value to repository task`() = runTest {
        val repository = FakeTaskRepository()
        val viewModel = TaskCreationViewModel(repository)
        val action =
            TaskCreationActions.Save(
                "",
                "details",
                Priority.Critical,
                Category.School,
                LocalDate(2026, 12, 1),
                LocalTime(9, 30),
                4,
            )
        viewModel.onAction(action)
        advanceUntilIdle()

        val saved = repository.savedTasks.single()
        assertEquals(action.title, saved.title)
        assertEquals(action.description, saved.description)
        assertEquals(action.priority, saved.priority)
        assertEquals(action.category, saved.category)
        assertEquals(action.dueDate, saved.dueDate)
        assertEquals(action.dueTime, saved.dueTime)
        assertEquals(action.spoons, saved.spoons)
        assertTrue(viewModel.uiState.value.wasSaved)
    }

    @Test
    fun `failed save leaves wasSaved false and cancel does not save`() = runTest {
        val repository =
            FakeTaskRepository().apply { saveResult = Result.failure(IllegalStateException()) }
        val viewModel = TaskCreationViewModel(repository)
        viewModel.onAction(
            TaskCreationActions.Save(
                "title",
                "description",
                Priority.Low,
                Category.Work,
                LocalDate(2026, 1, 1),
                LocalTime(1, 0),
                1,
            ),
        )
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.wasSaved)

        viewModel.onAction(TaskCreationActions.Cancel)
        assertTrue(viewModel.uiState.value.wasCancelled)
        assertEquals(1, repository.savedTasks.size)
    }
}
