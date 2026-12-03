package dev.martinez.spooncheck.modelsandstate

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePickerState
import dev.martinez.spooncheck.database.Task
import dev.martinez.spooncheck.ui.components.DailyCompletion
import dev.martinez.spooncheck.ui.components.SpoonEconomyPoint
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

public const val MaxSpoons = 5

const val DefaultDailySpoons = 10

data class DashboardUIState(
    val userName: String = "",
    val totalSpoons: Int = DefaultDailySpoons,
    val consumedSpoons: Int = 0,
    val importantTasks: List<Task> = emptyList(),
    val numCheckins: Int = 0,
    val numRestDays: Int = 0,
    val numNotifications: Int =
        0, // meant for the badge on the top right Profile icon on the Dashboard screen
) {
    val spoonProgress: Float
        get() =
            if (totalSpoons > 0) (consumedSpoons.toFloat() / totalSpoons).coerceIn(0f, 1f) else 0f
}

sealed interface DashboardActions {
    data class OnTaskCompletionChanged(val taskId: Long, val isDone: Boolean) : DashboardActions

    data class OnTaskClick(val taskId: Long) : DashboardActions

    data object OnViewTasks : DashboardActions

    data object OnFabClick : DashboardActions

    data class OnDestinationSelect(val route: String) : DashboardActions

    data object OnAddRestDay : DashboardActions
}

data class TaskListUIState( // what the screen displays
    val isLoading: Boolean = false,
    val tasks: List<dev.martinez.spooncheck.database.Task> = emptyList(),
    val listFilterOption: TaskListFilterOptions = TaskListFilterOptions.Todo,
    val spoonBudget: Int = 1,
    val shouldNavigateToDashboard: Boolean = false,
    val shouldNavigateToPatterns: Boolean = false,
    val shouldNavigateToTaskCreation: Boolean = false,
    val shouldNavigateToAccount: Boolean = false,

    // todo add a field for the Icon of the Account button. Pending learning how to do this.
    val errorMessage: String? = null,
)

sealed interface TaskListActions {
    /*
    TaskList ViewModel is not responsible for handling the following events:
    - expanding / collapsing a section within the task list. This is handled by the component logic.
     */
    data class onFilterOptionChange(val filterOption: TaskListFilterOptions) : TaskListActions

    data object NavigateToAccount : TaskListActions

    data object NavigateToDashboard : TaskListActions

    data object NavigateToTaskList : TaskListActions // this should be a NO-OP

    data object NavigateToPatterns : TaskListActions

    data object NavigateToTaskCreation : TaskListActions

    data class NavigateToTaskDetails(val taskId: Long) : TaskListActions

    data class onSpoonBudgetChange(val newSpoonBudget: Int) : TaskListActions

    data class CompletionChanged(
        val taskId: Long,
        val isDone: Boolean,
    ) : TaskListActions

    // don't think I need to hoist the state for the list.
    // Until we implement more complex functionality.
    data class OnDelete(val taskId: Long) : TaskListActions
}

enum class TaskListFilterOptions {
    All_Tasks,
    Todo,
    Done,
}

const val DefaultAdditionToDueTimeField = 8

data class TaskCreationUIState
@OptIn(ExperimentalMaterial3Api::class)
constructor(
    val isLoading: Boolean = false, // tracks if this UI is loading or not
    val isListening: Boolean = false, // boolean for tracking UI state for if the microphone is
    // listening for Voice input. Pressing the microphone button fires off a "listening for audio"
    // event which then mutates this variable to true. Other UI elements change their behavior based
    // on this variable to signal the microphone is listening.
    // ---

    // fields for the data in the form

    val titleFieldState: TextFieldState,
    val descriptionFieldState: TextFieldState,
    val dateFieldState: TextFieldState,
    val timePickerState: TimePickerState,
    val titleError: Boolean,
    val dateError: Boolean,
    val priority: Priority = Priority.Medium,
    val spoons: Int = 0,
    val notificationsOn: Boolean = false,
    val isRecurring: Boolean = false,
    val category: Category,
    // should startdate be nullable?
    val errorMessage: String = "",
    val wasSaved: Boolean = false,
    val wasCancelled: Boolean = false,

    // fields to support components in the form
    val selectedCategory: Int = Category.Hygiene.ordinal, // supports the CategoryAndPriority card
    val selectedSpoons: Int = 1,
)

sealed interface TaskCreationActions { // defining types for our actions, so the callback functions
    // must satisfy this contract
    data object Cancel : TaskCreationActions // since these actions don't need arguments, they are

    // specified as objects
    data class Save(
        val title: String,
        val description: String,
        val priority: Priority,
        val category: Category,
        val dueDate: LocalDate?,
        val dueTime: LocalTime,
        val spoons: Int,
    ) : TaskCreationActions

    data object ClearDateError : TaskCreationActions

    data class SetDateError(val value: Boolean) : TaskCreationActions

    data class SetTitleError(val value: Boolean) : TaskCreationActions

    data class OnNotificationsChanged(val shouldNotify: Boolean) : TaskCreationActions

    data class OnSpoonSelectedChanged(val spoons: Int) : TaskCreationActions

    data class OnCategoryChanged(val category: Category) : TaskCreationActions // category of a task

    data class OnPriorityChanged(val priority: Priority) : TaskCreationActions

    data class OnRecursChanged(val recurs: Boolean) : TaskCreationActions

    /*
    supports CategoryAndPriority card. This callback should not be confused with OnCategoryChanged.
    this callback is responsible for managing the selected option in the Category Dropdown menu.
    */
    data class OnSelectedCategoryChange(val selectedCategory: Int) : TaskCreationActions

    data class OnSelectedSpoonsChanged(val newSpoonCount: Int) : TaskCreationActions

    data class OnTimeChange
    @OptIn(ExperimentalMaterial3Api::class)
    constructor(val newTime: TimePickerState) : TaskCreationActions
}

enum class Category {
    Hygiene,
    Work,
    School,
}

enum class Priority {

    Low,
    Medium,
    High,
    Critical,
}

enum class AppTheme {
    FOREST,
    BEACH,
    DARK,
}

data class SettingsUIState(
    val notificationsEnabled: Boolean = true,
    val selectedTheme: AppTheme = AppTheme.FOREST,
    val userName: String = "",
    val userEmail: String = "",
    val password: String = "",
    val hasUnsavedChanges: Boolean = false,
    val wasSaved: Boolean = false,
    val wasCancelled: Boolean = false,
)

sealed interface SettingsActions {
    data class OnNotificationsChanged(val enabled: Boolean) : SettingsActions

    data class OnThemeChanged(val theme: AppTheme) : SettingsActions

    data object OnChangeName : SettingsActions

    data object OnChangeEmail : SettingsActions

    data object OnPasswordReset : SettingsActions

    data object OnLogOut : SettingsActions

    data object OnQrCodeScan : SettingsActions

    data object OnSave : SettingsActions

    data object OnCancel : SettingsActions

    data class OnNameChanged(val name: String) : SettingsActions

    data class OnEmailChanged(val email: String) : SettingsActions

    data class OnPasswordChanged(val password: String) : SettingsActions
}

// The three variants of the Daily Reflection screen, each with its own heading message.
enum class DailyReflectionVariant(val message: String) {
    Success("Congratulations!\nYou Completed All Your Tasks!"),
    SuccessPartial("Congratulations!\nYou Completed Most Of Your Tasks!"),
    RoughDay("Today might’ve been a hard day.\nThat’s Ok, take some time to reflect."),
}

data class DailyReflectionUIState(
    val reflectionText: String = "",
    val wasSkipped: Boolean = false,
    val wasSubmitted: Boolean = false,
)

sealed interface DailyReflectionActions {
    data class OnReflectionChanged(val text: String) : DailyReflectionActions

    data object OnSkip : DailyReflectionActions

    data object OnSubmit : DailyReflectionActions
}

@Suppress("EmptyClassBlock") sealed interface PatternsScreenActions {}

data class PatternsScreenUIState(
    val completedEvents: Int = 0,
    val completedTasks: Int = 0,
    val completions: List<DailyCompletion> = emptyList(),
    val spoonEconomy: List<SpoonEconomyPoint> = emptyList(),
    val completionsRange: DayRange = DayRange.SEVEN_DAYS,
    val spoonEconomyRange: DayRange = DayRange.TWO_WEEKS,
    val insightsText: String = DefaultInsightsText,
)

@Suppress("MagicNumber")
enum class DayRange(val span: Int) {
    SEVEN_DAYS(7),
    TWO_WEEKS(14),
    THIRTY_DAYS(30),
}

const val DefaultInsightsText =
    "We're crunching the numbers and reading between the lines. Stay tuned!"

sealed interface ViewTaskUIState {
    data class Loading(val theme: AppTheme) : ViewTaskUIState

    data class Content(
        val isLoading: Boolean,
        val title: String,
        val description: String,
        val priority: Priority,
        val category: Category,
        val dueDate: LocalDate,
        val dueTime: LocalTime,
        val isRecurring: Boolean,
        val notificationsOn: Boolean,
        val theme: AppTheme,
    ) : ViewTaskUIState

    data class NotFound(val theme: AppTheme) : ViewTaskUIState

    data class Error(val message: String, val theme: AppTheme) : ViewTaskUIState
}
