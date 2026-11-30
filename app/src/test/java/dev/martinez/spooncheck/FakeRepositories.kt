package dev.martinez.spooncheck

import dev.martinez.spooncheck.database.Event
import dev.martinez.spooncheck.database.Task
import dev.martinez.spooncheck.modelsandstate.AppTheme
import dev.martinez.spooncheck.repositories.EventRepository
import dev.martinez.spooncheck.repositories.TaskRepository
import dev.martinez.spooncheck.repositories.ThemeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeTaskRepository(initialTasks: List<Task> = emptyList()) : TaskRepository {
    private val taskFlow = MutableStateFlow(initialTasks)
    override val tasks: Flow<List<Task>> = taskFlow

    var saveResult: Result<Unit> = Result.success(Unit)
    var deleteResult: Result<Unit> = Result.success(Unit)
    var lookupFailure: Throwable? = null
    var lookupTask: Task? = null

    val savedTasks = mutableListOf<Task>()
    val deletedIds = mutableListOf<Long>()
    val completionCalls = mutableListOf<Pair<Long, Boolean>>()
    val lookupIds = mutableListOf<Long>()

    fun emit(tasks: List<Task>) {
        taskFlow.value = tasks
    }

    override suspend fun save(task: Task): Result<Unit> {
        savedTasks += task
        return saveResult
    }

    override suspend fun deleteById(taskId: Long): Result<Unit> {
        deletedIds += taskId
        return deleteResult
    }

    override suspend fun setCompleted(taskId: Long, isDone: Boolean) {
        completionCalls += taskId to isDone
    }

    override suspend fun getTaskById(taskId: Long): Task {
        lookupIds += taskId
        lookupFailure?.let { throw it }
        return lookupTask ?: taskFlow.value.first { it.id == taskId }
    }
}

class FakeEventRepository(initialEvents: List<Event> = emptyList()) : EventRepository {
    private val eventFlow = MutableStateFlow(initialEvents)
    override val tasks: Flow<List<Event>> = eventFlow

    fun emit(events: List<Event>) {
        eventFlow.value = events
    }

    override suspend fun save(event: Event): Result<Unit> = Result.success(Unit)

    override suspend fun deleteById(taskId: Long): Result<Unit> = Result.success(Unit)

    override suspend fun setCompleted(taskId: Long, isDone: Boolean) = Unit
}

class FakeThemeRepository(initialTheme: AppTheme) : ThemeRepository {
    private val mutableTheme = MutableStateFlow(initialTheme)
    override val theme: StateFlow<AppTheme> = mutableTheme.asStateFlow()
    val savedThemes = mutableListOf<AppTheme>()

    fun emit(theme: AppTheme) {
        mutableTheme.value = theme
    }

    override fun saveTheme(theme: AppTheme) {
        savedThemes += theme
        mutableTheme.value = theme
    }
}
