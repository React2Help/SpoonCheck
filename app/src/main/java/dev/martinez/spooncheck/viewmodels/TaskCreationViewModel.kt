@file:Suppress("LongMethod", "CyclomaticComplexMethod")

package dev.martinez.spooncheck.viewmodels

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePickerState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.martinez.spooncheck.database.Task
import dev.martinez.spooncheck.modelsandstate.Category
import dev.martinez.spooncheck.modelsandstate.Priority
import dev.martinez.spooncheck.modelsandstate.TaskCreationActions
import dev.martinez.spooncheck.modelsandstate.TaskCreationUIState
import dev.martinez.spooncheck.repositories.TaskRepository
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class TaskCreationViewModel(
    @Suppress("UnusedPrivateProperty") private val repository: TaskRepository,
) : ViewModel() {
    /*
    KNOWN BUGS
    - selecting spoons has no effect. Created tasks do not properly have their spoons displayed.
    Always states zero spoons.
    - Task list doesn't respect the category of a task. always puts it in Hygiene
     */
    @OptIn(ExperimentalMaterial3Api::class)
    private val _uiState =
        MutableStateFlow(
            TaskCreationUIState(
                category = Category.Hygiene,
                titleFieldState = TextFieldState(),
                descriptionFieldState = TextFieldState(),
                dateFieldState = TextFieldState(),
                titleError = false,
                dateError = false,
                timePickerState =
                    TimePickerState(
                        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).hour,
                        initialMinute =
                            Clock.System.now()
                                .toLocalDateTime(TimeZone.currentSystemDefault())
                                .minute,
                        is24Hour = false,
                    ),
            ),
        )
    val uiState: StateFlow<TaskCreationUIState> = _uiState.asStateFlow()

    // again, all these functions should perform validation as needed but right now we just assume
    // the new value is "valid" and slap it in

    @OptIn(ExperimentalMaterial3Api::class)
    fun onAction(action: TaskCreationActions) { //
        /*
        defining these callback functions with types means we can rest assured whatever
        parameters a particular Action requires will be there without any "does this parameter -
        exist?" The magic of compilers and compile time!
        It all looks quite boilerplate, and it is, but that's what you get! At some point you
        just accept the boilerplate.
        */
        when (action) {
            is TaskCreationActions.Save -> {
                if (
                    action.dueDate == null
                ) { // dueDate is null when TaskCreationScreen disables the Due Date input field.
                    // The app defaults to Today as the due date.
                    saveTask(
                        action.title,
                        action.description,
                        action.priority,
                        action.category,
                        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
                        action.dueTime,
                        action.spoons,
                    )
                } else {
                    saveTask(
                        action.title,
                        action.description,
                        action.priority,
                        action.category,
                        action.dueDate,
                        action.dueTime,
                        action.spoons,
                    )
                }
            }
            is TaskCreationActions.Cancel -> cancelTask()
            is TaskCreationActions.OnCategoryChanged -> {
                _uiState.update { currentState -> currentState.copy(category = action.category) }
            }
            is TaskCreationActions.OnNotificationsChanged -> {
                _uiState.update { currentState ->
                    currentState.copy(notificationsOn = action.shouldNotify)
                }
            }
            is TaskCreationActions.OnPriorityChanged -> {
                _uiState.update { currentState -> currentState.copy(priority = action.priority) }
            }
            is TaskCreationActions.OnSpoonSelectedChanged -> {
                _uiState.update { currentState -> currentState.copy(spoons = action.spoons) }
            }
            is TaskCreationActions.OnRecursChanged -> {
                _uiState.update { currentState -> currentState.copy(isRecurring = action.recurs) }
            }
            TaskCreationActions.ClearDateError ->
                _uiState.update { currentState -> currentState.copy(dateError = false) }
            is TaskCreationActions.SetDateError ->
                _uiState.update { currentState -> currentState.copy(dateError = action.value) }
            is TaskCreationActions.SetTitleError ->
                _uiState.update { currentState -> currentState.copy(titleError = action.value) }
            is TaskCreationActions.OnSelectedCategoryChange ->
                _uiState.update { currentState ->
                    currentState.copy(selectedCategory = action.selectedCategory)
                }
            is TaskCreationActions.OnSelectedSpoonsChanged ->
                _uiState.update { currentState ->
                    currentState.copy(selectedSpoons = action.newSpoonCount)
                }
            is TaskCreationActions.OnTimeChange ->
                _uiState.update { currentState ->
                    currentState.copy(timePickerState = action.newTime)
                }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    private fun cancelTask() { // todo deprecate this function. The app should simply navigate the
        // user away to task list screen.
        /*
        What needs to be done:
        1. figure out which what pressing the cancel button should do.
            a. does it clear the form?
            b. navigate the user away from the task creation screen?
                i. this function currently triggers navigating to the Task List screen.
                wasCancelled is listened on by a coroutine defined in App.kt,
                wasCancelled == true -> navigate(tasklistscreen)
            c. should there be a third button responsible for merely clearing the form?
         */
        updateState { copy(wasCancelled = true) }
    }

    private fun updateState(transform: TaskCreationUIState.() -> TaskCreationUIState) {
        _uiState.update(transform)
    }

    /*
    private fun resetForm() {
        _uiState.value = TaskCreationUIState()
    }
    */

    @OptIn(ExperimentalMaterial3Api::class)
    private fun saveTask(
        title: String,
        description: String,
        priority: Priority,
        category: Category,
        dueDate: LocalDate,
        dueTime: LocalTime,
        spoons: Int,
    ) {
        /*
        TODO:
        - implement error handling and relevant retry mechanisms
         */

        viewModelScope.launch {
            val task =
                Task(
                    title = title,
                    description = description,
                    priority = priority,
                    category = category,
                    dueDate = dueDate,
                    dueTime = dueTime,
                    spoons = spoons,
                )
            val saveStatus = repository.save(task)

            if (saveStatus.isSuccess) {
                updateState { copy(wasSaved = true) }
            } else {
                // additionally copy saveStatus' error message to UI state.
                updateState { copy(wasSaved = false) }
            }
        }
    }
}
