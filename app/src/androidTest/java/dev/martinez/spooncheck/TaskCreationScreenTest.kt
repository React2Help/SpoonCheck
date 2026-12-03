package dev.martinez.spooncheck

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.martinez.spooncheck.modelsandstate.Category
import dev.martinez.spooncheck.modelsandstate.Priority
import dev.martinez.spooncheck.modelsandstate.TaskCreationActions
import dev.martinez.spooncheck.modelsandstate.TaskCreationUIState
import dev.martinez.spooncheck.ui.TaskCreationScreenGen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalMaterial3Api::class)
class TaskCreationScreenTest {

    // separate tests. Do the same for each failing Test Case in other files

    // navigate, and ensure that navigations == 1 to prove we only navigate when valid inputs are
    // given.
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun saveValidationCases_emitErrorOnBlankTitle() {
        data class Case(
            val title: String,
            val date: String,
            val dateEnabled: Boolean,
            val expectSave: Boolean,
        )
        val case = Case(title = "", date = "061526", dateEnabled = true, expectSave = false)
        val actions = mutableListOf<TaskCreationActions>()
        var navigations = 0
        composeRule.setSpoonContent {
            TaskCreationUnderTest(
                title = case.title,
                description = "Description",
                date = case.date,
                onAction = actions::add,
                dateEnabled = case.dateEnabled,
                onNavigate = { navigations++ },
            )
        }
        composeRule.onNodeWithContentDescription("Save Task").performClick()
        assertEquals(TaskCreationActions.SetTitleError(case.title.isBlank()), actions[0])
    }

    @Test
    fun saveValidationCases_emitErrorOnInvalidDate() {
        data class Case(
            val title: String,
            val date: String,
            val dateEnabled: Boolean,
            val expectSave: Boolean,
        )
        val case =
            Case(title = "Plan week", date = "023126", dateEnabled = true, expectSave = false)
        val actions = mutableListOf<TaskCreationActions>()
        var navigations = 0
        composeRule.setSpoonContent {
            TaskCreationUnderTest(
                title = case.title,
                description = "Description",
                date = case.date,
                onAction = actions::add,
                dateEnabled = case.dateEnabled,
                onNavigate = { navigations++ },
            )
        }
        composeRule.onNodeWithContentDescription("Save Task").performClick()
        assertTrue(actions.contains(TaskCreationActions.SetDateError(true)))
    }

    @Test
    fun saveValidationCases_emitErrorsAndNavigateOnlyForValidInput() {
        data class Case(
            val title: String,
            val date: String,
            val dateEnabled: Boolean,
            val expectSave: Boolean,
        )
        val cases =
            listOf(
                Case(title = "", date = "061526", dateEnabled = true, expectSave = false),
                Case(title = "Plan week", date = "023126", dateEnabled = true, expectSave = false),
                Case(title = "Plan week", date = "", dateEnabled = false, expectSave = true),
                Case(title = "Plan week", date = "061526", dateEnabled = true, expectSave = true),
            )

        val displayedCase = mutableStateOf(cases.first())
        var actions = mutableListOf<TaskCreationActions>()
        var navigations = 0
        composeRule.setSpoonContent {
            val case = displayedCase.value
            key(case) {
                TaskCreationUnderTest(
                    title = case.title,
                    description = "Description",
                    date = case.date,
                    onAction = { actions.add(it) },
                    dateEnabled = case.dateEnabled,
                    onNavigate = { navigations++ },
                )
            }
        }
        cases.forEach { case ->
            actions = mutableListOf()
            navigations = 0
            displayedCase.value = case
            composeRule.waitForIdle()
            composeRule.onNodeWithContentDescription("Save Task").performClick()
            // error case

            // success
            assertEquals(case.expectSave, actions.any { it is TaskCreationActions.Save })
            assertEquals(if (case.expectSave) 1 else 0, navigations)
        }
    }

    @Test
    fun clearDescription_clearsDescriptionOnly() {
        composeRule.setSpoonContent {
            TaskCreationUnderTest(
                title = "Keep this title",
                description = "Remove this description",
                date = "061526",
                onAction = {},
                dateEnabled = true,
                onNavigate = {},
            )
        }
        composeRule.onNodeWithContentDescription("Clear Description").performClick()
        composeRule.onNodeWithText("Keep this title").assertIsDisplayed()
        composeRule.onNodeWithText("Remove this description").assertDoesNotExist()
    }

    @Test
    fun selectionControls_emitExactActions() {
        val actions = mutableListOf<TaskCreationActions>()
        composeRule.setSpoonContent {
            TaskCreationUnderTest("Title", "Description", "061526", actions::add, true, {})
        }
        composeRule.onAllNodes(isToggleable())[0].performClick()
        composeRule.onAllNodes(isToggleable())[1].performClick()
        composeRule.onNodeWithText("high").performClick()

        assertEquals(
            listOf(
                TaskCreationActions.OnNotificationsChanged(true),
                TaskCreationActions.OnRecursChanged(true),
                TaskCreationActions.OnPriorityChanged(Priority.High),
            ),
            actions,
        )
    }

    @Composable
    private fun TaskCreationUnderTest(
        title: String,
        description: String,
        date: String,
        onAction: (TaskCreationActions) -> Unit,
        dateEnabled: Boolean,
        onNavigate: () -> Unit,
    ) {
        val titleState = rememberTextFieldState(title)
        val descriptionState = rememberTextFieldState(description)
        val dateState = rememberTextFieldState(date)
        val time = rememberTimePickerState(initialHour = 9, initialMinute = 30)
        TaskCreationScreenGen(
            uiState =
                TaskCreationUIState(
                    titleFieldState = titleState,
                    descriptionFieldState = descriptionState,
                    dateFieldState = dateState,
                    timePickerState = time,
                    titleError = false,
                    dateError = false,
                    category = Category.Work,
                ),
            onAction = onAction,
            isDateFieldEnabled = dateEnabled,
            onNavigateToTaskList = onNavigate,
        )
    }
}
