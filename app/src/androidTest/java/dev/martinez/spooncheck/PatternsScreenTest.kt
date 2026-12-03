package dev.martinez.spooncheck

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.martinez.spooncheck.modelsandstate.PatternsScreenUIState
import dev.martinez.spooncheck.ui.PatternsScreen
import dev.martinez.spooncheck.ui.components.DailyCompletion
import dev.martinez.spooncheck.ui.components.SpoonEconomyPoint
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PatternsScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun chartRenderingCases_showEmptyHintsOrCalculatedTotals() {
        data class Case(val state: PatternsScreenUIState, val expected: List<String>)
        val cases =
            listOf(
                Case(
                    PatternsScreenUIState(),
                    listOf(
                        "Complete tasks to view insights into how you typically complete work.",
                        "Complete tasks to see insights into your performance.",
                    ),
                ),
                Case(
                    PatternsScreenUIState(
                        completions =
                            listOf(DailyCompletion("Mon", 2, 1), DailyCompletion("Tue", 3, 4)),
                        spoonEconomy = listOf(SpoonEconomyPoint("Mon", 4.0)),
                    ),
                    listOf("5 Task\nSpoons", "5 Event\nSpoons", "Baseline Spoon Economy"),
                ),
            )
        val displayedCase = mutableStateOf(cases.first())
        composeRule.setSpoonContent {
            PatternsScreen({}, {}, {}, {}, {}, displayedCase.value.state)
        }
        cases.forEach { case ->
            displayedCase.value = case
            composeRule.waitForIdle()
            case.expected.forEach { composeRule.onNodeWithText(it).assertIsDisplayed() }
        }
    }

    @Test
    fun navigationAffordances_forwardCallbacks() {
        var result = ""
        composeRule.setSpoonContent {
            PatternsScreen(
                onNavigateToPatterns = { result = "patterns" },
                onNavigateToTaskCreationDateEnable = { result = "create" },
                onNavigateToDashboard = { result = "dashboard" },
                onNavigateToSettings = { result = "settings" },
                onNavigateToTaskList = { result = "tasks" },
                uiState = PatternsScreenUIState(),
            )
        }
        composeRule.onNodeWithText("Dashboard").performClick()
        assertEquals("dashboard", result)
        composeRule.onNodeWithText("Tasks").performClick()
        assertEquals("tasks", result)
        composeRule.onAllNodesWithText("Patterns").filterToOne(hasClickAction()).performClick()
        assertEquals("patterns", result)
        composeRule.onNodeWithContentDescription("Account Button").performClick()
        assertEquals("settings", result)
        composeRule.onNodeWithContentDescription("FAB").performClick()
        assertEquals("create", result)
    }
}
