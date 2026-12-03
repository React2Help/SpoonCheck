package dev.martinez.spooncheck

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.martinez.spooncheck.modelsandstate.DashboardActions
import dev.martinez.spooncheck.modelsandstate.DashboardUIState
import dev.martinez.spooncheck.ui.DashboardScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DashboardScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun renderingCases_showExpectedDashboardContent() {
        data class Case(val state: DashboardUIState, val expected: List<String>)
        val task = uiTask(id = 7, title = "Submit report")
        val cases =
            listOf(
                Case(
                    DashboardUIState(),
                    listOf("0/10 spoons completed", "All important tasks are done. Nice work!"),
                ),
                Case(
                    DashboardUIState(
                        consumedSpoons = 3,
                        totalSpoons = 8,
                        importantTasks = listOf(task),
                    ),
                    listOf("3/8 spoons completed", task.title, task.description),
                ),
            )

        val displayedCase = mutableStateOf(cases.first())
        composeRule.setSpoonContent {
            DashboardScreen({}, {}, {}, {}, {}, displayedCase.value.state)
        }
        cases.forEach { case ->
            displayedCase.value = case
            composeRule.waitForIdle()
            case.expected.forEach { composeRule.onNodeWithText(it).assertIsDisplayed() }
        }
    }

    @Test
    fun navigationControls_forwardTheirCallbacks() {
        var destination = ""
        composeRule.setSpoonContent {
            DashboardScreen(
                onNavigateToTasks = { destination = "tasks" },
                onNavigateToPatterns = { destination = "patterns" },
                onNavigateToSettings = { destination = "settings" },
                onNavigateToTaskCreation = { destination = "create" },
                onAction = {},
                state = DashboardUIState(),
            )
        }

        composeRule.onNodeWithText("Tasks").performClick()
        assertEquals("tasks", destination)
        composeRule.onNodeWithText("Patterns").performClick()
        assertEquals("patterns", destination)
        composeRule.onNodeWithContentDescription("Logo").performClick()
        assertEquals("settings", destination)
        composeRule.onNodeWithContentDescription("Check in").performClick()
        assertEquals("create", destination)
    }

    @Test
    fun taskAndRoutineInteractions_emitExactActions() {
        val task = uiTask(id = 91, title = "Unique dashboard task")
        val actions = mutableListOf<DashboardActions>()
        composeRule.setSpoonContent {
            DashboardScreen(
                {},
                {},
                {},
                {},
                actions::add,
                DashboardUIState(importantTasks = listOf(task)),
            )
        }

        composeRule.onNodeWithText("View Tasks").performClick()
        composeRule.onNodeWithText(task.title).performClick()
        composeRule.onNodeWithText("+1 Rest Day").performClick()

        assertEquals(
            listOf(
                DashboardActions.OnViewTasks,
                DashboardActions.OnTaskClick(task.id),
                DashboardActions.OnAddRestDay,
            ),
            actions,
        )
    }
}
