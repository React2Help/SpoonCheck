@file:OptIn(ExperimentalCoroutinesApi::class)

package dev.martinez.spooncheck

import dev.martinez.spooncheck.database.Task
import dev.martinez.spooncheck.modelsandstate.Category
import dev.martinez.spooncheck.modelsandstate.Priority
import dev.martinez.spooncheck.modelsandstate.TaskListActions
import dev.martinez.spooncheck.modelsandstate.TaskListFilterOptions
import dev.martinez.spooncheck.modelsandstate.TaskListUIState
import dev.martinez.spooncheck.repositories.TaskRepository
import dev.martinez.spooncheck.viewmodels.TaskListViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

/**
 * JVM unit tests for the current TaskListViewModel contract.
 *
 * These tests intentionally characterize the current Boolean navigation flags
 * and ignored repository failures. When navigation becomes one-time effects and
 * mutations report errors to the UI, replace the related assertions with the
 * target-contract tests in ViewModel-Unit-Test-Plan.md.
 */
class TaskListViewModelTest {

    private lateinit var dispatcher: TestDispatcher

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `initial state shows only incomplete tasks using Todo filter`() = runTest {
        val repository = FakeTaskRepository(tasks = mixedTasks)
        val viewModel = TaskListViewModel(repository)
        observe(viewModel)

        assertEquals(TaskListFilterOptions.Todo, viewModel.uiState.value.listFilterOption)
        assertEquals(listOf(TODO_ID, TODO_SECOND_ID), viewModel.uiState.value.tasks.map(Task::id))
    }

    @Test
    fun `filter action produces expected tasks for each filter`() = runTest {
        val cases =
            listOf(
                FilterCase(
                    name = "all tasks",
                    filter = TaskListFilterOptions.All_Tasks,
                    expectedTaskIds = listOf(TODO_ID, DONE_ID, TODO_SECOND_ID),
                ),
                FilterCase(
                    name = "todo tasks",
                    filter = TaskListFilterOptions.Todo,
                    expectedTaskIds = listOf(TODO_ID, TODO_SECOND_ID),
                ),
                FilterCase(
                    name = "done tasks",
                    filter = TaskListFilterOptions.Done,
                    expectedTaskIds = listOf(DONE_ID),
                ),
            )

        cases.forEach { case ->
            val repository = FakeTaskRepository(tasks = mixedTasks)
            val viewModel = TaskListViewModel(repository)
            observe(viewModel)

            viewModel.OnAction(TaskListActions.onFilterOptionChange(case.filter))
            advanceUntilIdle()

            assertEquals(case.name, case.filter, viewModel.uiState.value.listFilterOption)
            assertEquals(case.name, case.expectedTaskIds, viewModel.uiState.value.tasks.map(Task::id))
        }
    }

    @Test
    fun `each filter returns an empty list when repository emits no tasks`() = runTest {
        TaskListFilterOptions.entries.forEach { filter ->
            val repository = FakeTaskRepository(tasks = emptyList())
            val viewModel = TaskListViewModel(repository)
            observe(viewModel)

            viewModel.OnAction(TaskListActions.onFilterOptionChange(filter))
            advanceUntilIdle()

            assertEquals(filter.name, emptyList<Task>(), viewModel.uiState.value.tasks)
        }
    }

    @Test
    fun `ui state follows repository emissions under the selected filter`() = runTest {
        val repository = FakeTaskRepository(tasks = generateTasks(count = 1, firstId = TODO_ID))
        val viewModel = TaskListViewModel(repository)
        observe(viewModel)

        assertEquals(listOf(TODO_ID), viewModel.uiState.value.tasks.map(Task::id))

        repository.emit(
            generateTasks(
                count = 1,
                firstId = TODO_ID,
                completedIndexes = setOf(0),
            ) +
                generateTasks(
                    count = 1,
                    firstId = TODO_SECOND_ID,
                    seed = TEST_DATA_SEED + 1,
                ),
        )
        advanceUntilIdle()
        assertEquals(listOf(TODO_SECOND_ID), viewModel.uiState.value.tasks.map(Task::id))

        viewModel.OnAction(TaskListActions.onFilterOptionChange(TaskListFilterOptions.Done))
        advanceUntilIdle()
        assertEquals(listOf(TODO_ID), viewModel.uiState.value.tasks.map(Task::id))
    }

    @Test
    fun `spoon budget actions update only spoon budget`() = runTest {
        val cases = listOf(0, 1, 10, -1)

        cases.forEach { budget ->
            val repository = FakeTaskRepository(tasks = mixedTasks)
            val viewModel = TaskListViewModel(repository)
            observe(viewModel)
            val before = viewModel.uiState.value

            viewModel.OnAction(TaskListActions.onSpoonBudgetChange(budget))
            advanceUntilIdle()

            val actual = viewModel.uiState.value
            assertEquals("budget=$budget", budget, actual.spoonBudget)
            assertEquals("budget=$budget", before.tasks, actual.tasks)
            assertEquals("budget=$budget", before.listFilterOption, actual.listFilterOption)
            assertFalse("budget=$budget", actual.shouldNavigateToDashboard)
            assertFalse("budget=$budget", actual.shouldNavigateToPatterns)
            assertFalse("budget=$budget", actual.shouldNavigateToTaskCreation)
            assertFalse("budget=$budget", actual.shouldNavigateToAccount)
        }
    }

    @Test
    fun `navigation actions set only their corresponding current flag`() = runTest {
        val cases =
            listOf(
                NavigationCase("dashboard", TaskListActions.NavigateToDashboard) {
                    it.shouldNavigateToDashboard
                },
                NavigationCase("patterns", TaskListActions.NavigateToPatterns) {
                    it.shouldNavigateToPatterns
                },
                NavigationCase("task creation", TaskListActions.NavigateToTaskCreation) {
                    it.shouldNavigateToTaskCreation
                },
                NavigationCase("account", TaskListActions.NavigateToAccount) {
                    it.shouldNavigateToAccount
                },
            )

        cases.forEach { case ->
            val viewModel = TaskListViewModel(FakeTaskRepository(tasks = mixedTasks))
            observe(viewModel)

            viewModel.OnAction(case.action)
            advanceUntilIdle()

            val actual = viewModel.uiState.value
            assertTrue(case.name, case.isExpectedFlagSet(actual))
            assertEquals(case.name, TaskListFilterOptions.Todo, actual.listFilterOption)
            assertEquals(case.name, listOf(TODO_ID, TODO_SECOND_ID), actual.tasks.map(Task::id))
            assertEquals(case.name, 1, actual.spoonBudget)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `navigation flags accumulate under the current contract`() = runTest {
        val viewModel = TaskListViewModel(FakeTaskRepository(tasks = mixedTasks))
        observe(viewModel)

        viewModel.OnAction(TaskListActions.NavigateToDashboard)
        viewModel.OnAction(TaskListActions.NavigateToPatterns)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.shouldNavigateToDashboard)
        assertTrue(viewModel.uiState.value.shouldNavigateToPatterns)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `navigate to task list is a no-op`() = runTest {
        val viewModel = TaskListViewModel(FakeTaskRepository(tasks = mixedTasks))
        observe(viewModel)
        val before = viewModel.uiState.value

        viewModel.OnAction(TaskListActions.NavigateToTaskList)
        advanceUntilIdle()

        assertEquals(before, viewModel.uiState.value)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `completion actions forward each id and completion value to repository`() = runTest {
        val cases = listOf(TODO_ID to true, DONE_ID to false)

        cases.forEach { (taskId, isDone) ->
            val repository = FakeTaskRepository(tasks = mixedTasks)
            val viewModel = TaskListViewModel(repository)

            viewModel.OnAction(TaskListActions.CompletionChanged(taskId, isDone))
            advanceUntilIdle()

            assertEquals(listOf(taskId to isDone), repository.completionCalls)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `completion action does not optimistically mutate displayed tasks`() = runTest {
        val repository = FakeTaskRepository(tasks = generateTasks(count = 1, firstId = TODO_ID))
        val viewModel = TaskListViewModel(repository)
        observe(viewModel)

        viewModel.OnAction(TaskListActions.CompletionChanged(TODO_ID, true))
        advanceUntilIdle()

        assertEquals(listOf(TODO_ID), viewModel.uiState.value.tasks.map(Task::id))

        repository.emit(
            generateTasks(
                count = 1,
                firstId = TODO_ID,
                completedIndexes = setOf(0),
            ),
        )
        advanceUntilIdle()
        assertEquals(emptyList<Task>(), viewModel.uiState.value.tasks)
    }

    @Test
    fun `delete actions forward each id to repository`() = runTest {
        val ids = listOf(TODO_ID, DONE_ID)

        ids.forEach { taskId ->
            val repository = FakeTaskRepository(tasks = mixedTasks)
            val viewModel = TaskListViewModel(repository)

            viewModel.OnAction(TaskListActions.OnDelete(taskId))
            advanceUntilIdle()

            assertEquals(listOf(taskId), repository.deletedIds)
        }
    }

    @Test
    fun `delete result failure is currently not exposed in UI state`() = runTest {
        val repository =
            FakeTaskRepository(
                tasks = generateTasks(count = 1, firstId = TODO_ID),
                deleteResult = Result.failure(IllegalStateException("database unavailable")),
            )
        val viewModel = TaskListViewModel(repository)
        observe(viewModel)

        viewModel.OnAction(TaskListActions.OnDelete(TODO_ID))
        advanceUntilIdle()

        assertEquals(listOf(TODO_ID), repository.deletedIds)
        assertEquals(null, viewModel.uiState.value.errorMessage)
        assertEquals(listOf(TODO_ID), viewModel.uiState.value.tasks.map(Task::id))
    }

    private fun TestScope.observe(viewModel: TaskListViewModel): Job =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

    private data class FilterCase(
        val name: String,
        val filter: TaskListFilterOptions,
        val expectedTaskIds: List<Long>,
    )

    private data class NavigationCase(
        val name: String,
        val action: TaskListActions,
        val isExpectedFlagSet: (TaskListUIState) -> Boolean,
    )

    private class FakeTaskRepository(
        tasks: List<Task>,
        private val deleteResult: Result<Unit> = Result.success(Unit),
    ) : TaskRepository {
        private val taskFlow = MutableStateFlow(tasks)
        override val tasks: Flow<List<Task>> = taskFlow

        val completionCalls = mutableListOf<Pair<Long, Boolean>>()
        val deletedIds = mutableListOf<Long>()

        fun emit(tasks: List<Task>) {
            taskFlow.value = tasks
        }

        override suspend fun save(task: Task): Result<Unit> = Result.success(Unit)

        override suspend fun deleteById(taskId: Long): Result<Unit> {
            deletedIds += taskId
            return deleteResult
        }

        override suspend fun setCompleted(taskId: Long, isDone: Boolean) {
            completionCalls += taskId to isDone
        }

        override suspend fun getTaskById(taskId: Long): Task =
            taskFlow.value.first { it.id == taskId }
    }

    private companion object {
        const val TODO_ID = 1L
        const val DONE_ID = 2L
        const val TODO_SECOND_ID = 3L

        val mixedTasks: List<Task>
            get() = generateTasks(count = 3, completedIndexes = setOf(1))

        /**
         * Produces production-like fixtures without making tests flaky. Each call starts from the
         * same seed, while [firstId] and [completedIndexes] let a test specify only the behavior
         * relevant to its assertion.
         */
        fun generateTasks(
            count: Int,
            firstId: Long = TODO_ID,
            completedIndexes: Set<Int> = emptySet(),
            seed: Int = TEST_DATA_SEED,
        ): List<Task> {
            val random = Random(seed)
            return List(count) { index ->
                Task(
                    id = firstId + index,
                    title = generateTitle(random),
                    description = generateDescription(random),
                    spoons = random.nextInt(from = 1, until = 10),
                    priority = Priority.entries.random(random),
                    category = Category.entries.random(random),
                    dueDate = LocalDate(2026, random.nextInt(1, 13), random.nextInt(1, 29)),
                    dueTime = LocalTime(random.nextInt(0, 24), random.nextInt(0, 60)),
                    isDone = index in completedIndexes,
                )
            }
        }

        private fun generateTitle(random: Random): String {
            val verbs = listOf("Review", "Update", "Finalize", "Schedule", "Deploy")
            val nouns = listOf("roadmap", "budget", "report", "backlog", "proposal")
            return "${verbs.random(random)} ${nouns.random(random)}"
        }

        private fun generateDescription(random: Random): String {
            val words = listOf("urgent", "detailed", "client", "team", "workflow", "milestone")
            return List(random.nextInt(3, 8)) { words.random(random) }.joinToString(" ")
        }

        const val TEST_DATA_SEED = 5_023
    }
}
