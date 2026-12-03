package dev.martinez.spooncheck

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.martinez.spooncheck.modelsandstate.AppTheme
import dev.martinez.spooncheck.modelsandstate.Category
import dev.martinez.spooncheck.modelsandstate.Priority
import dev.martinez.spooncheck.modelsandstate.ViewTaskUIState
import dev.martinez.spooncheck.ui.ViewTaskScreen
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ViewTaskScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun uiStateVariants_renderTheirDistinctContent() {
        data class Case(val state: ViewTaskUIState, val present: String, val absent: String)
        val cases =
            listOf(
                Case(ViewTaskUIState.Loading(AppTheme.FOREST), "View a Task", "Go Back"),
                Case(ViewTaskUIState.NotFound(AppTheme.FOREST), "View a Task", "Go Back"),
                Case(
                    ViewTaskUIState.Error("Database unavailable", AppTheme.FOREST),
                    "Whoops! Database unavailable.",
                    "View Task Details",
                ),
                Case(
                    ViewTaskUIState.Content(
                        false,
                        "Pay rent",
                        "Before noon",
                        Priority.High,
                        Category.Work,
                        LocalDate(2026, 6, 15),
                        LocalTime(9, 30),
                        false,
                        false,
                        AppTheme.FOREST,
                    ),
                    "Pay rent",
                    "Go Back",
                ),
            )
        val displayedCase = mutableStateOf(cases.first())
        composeRule.setSpoonContent { ViewTaskScreen({}, displayedCase.value.state) }
        cases.forEach { case ->
            displayedCase.value = case
            composeRule.waitForIdle()
            composeRule.onNodeWithText(case.present).assertIsDisplayed()
            composeRule.onNodeWithText(case.absent).assertDoesNotExist()
        }
    }

    @Test
    fun allBackAffordances_invokeNavigation() {
        var backCount = 0
        val states =
            listOf<ViewTaskUIState>(
                ViewTaskUIState.Loading(AppTheme.FOREST),
                ViewTaskUIState.NotFound(AppTheme.FOREST),
                ViewTaskUIState.Error("Missing", AppTheme.FOREST),
            )
        val displayedState = mutableStateOf(states.first())
        composeRule.setSpoonContent { ViewTaskScreen({ backCount++ }, displayedState.value) }
        states.forEach { state ->
            displayedState.value = state
            composeRule.waitForIdle()
            composeRule.onNodeWithContentDescription("Navigate Backwards").performClick()
        }
        assertEquals(3, backCount)
    }
}
