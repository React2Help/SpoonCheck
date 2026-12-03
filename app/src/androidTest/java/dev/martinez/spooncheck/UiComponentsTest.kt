package dev.martinez.spooncheck

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.martinez.spooncheck.modelsandstate.Priority
import dev.martinez.spooncheck.ui.components.BaselineSpoonEconomyChart
import dev.martinez.spooncheck.ui.components.CompletedLastSevenDaysChart
import dev.martinez.spooncheck.ui.components.DailyCompletion
import dev.martinez.spooncheck.ui.components.DashboardCareRoutineCard
import dev.martinez.spooncheck.ui.components.DashboardImportantTasksCard
import dev.martinez.spooncheck.ui.components.DashboardSpoonGoalCard
import dev.martinez.spooncheck.ui.components.EmptyTaskListComponent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class UiComponentsTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun emptyTaskList_rendersItsEmptyState() {
        composeRule.setSpoonContent { EmptyTaskListComponent(PaddingValues()) }
        composeRule.onNodeWithText("You have no tasks.").assertIsDisplayed()
    }

    @Test
    fun spoonGoalCases_renderCountAndForwardViewTasks() {
        data class Case(val completed: Int, val total: Int, val expected: String)
        val cases = listOf(Case(0, 10, "0/10 spoons completed"), Case(6, 8, "6/8 spoons completed"))
        val displayedCase = mutableStateOf(cases.first())
        var views = 0
        composeRule.setSpoonContent {
            val case = displayedCase.value
            DashboardSpoonGoalCard(
                case.completed.toFloat() / case.total,
                case.completed,
                case.total,
                { views++ },
            )
        }
        cases.forEach { case ->
            views = 0
            displayedCase.value = case
            composeRule.waitForIdle()
            composeRule.onNodeWithText(case.expected).assertIsDisplayed()
            composeRule.onNodeWithText("View Tasks").performClick()
            assertEquals(1, views)
        }
    }

    @Test
    fun importantTasks_emptyAndPopulatedCases_renderExpectedContent() {
        val task = uiTask(id = 8, title = "Important unique task", priority = Priority.Critical)
        val tasks = mutableStateOf(emptyList<dev.martinez.spooncheck.database.Task>())
        var clicked: Long? = null
        composeRule.setSpoonContent {
            DashboardImportantTasksCard(tasks.value, onTaskClick = { clicked = it.id })
        }
        composeRule.onNodeWithText("All important tasks are done. Nice work!").assertIsDisplayed()

        tasks.value = listOf(task)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(task.title).performClick()
        assertEquals(task.id, clicked)
    }

    @Test
    fun careRoutine_headlineCases_andRestDayCallback_areCorrect() {
        data class Case(val checkIns: Int, val headline: String)
        val cases =
            listOf(
                Case(0, "0 Check-Ins This Week"),
                Case(2, "Two Check-Ins This Week"),
                Case(8, "8 Check-Ins This Week"),
            )
        val displayedCase = mutableStateOf(cases.first())
        var restDays = 0
        composeRule.setSpoonContent {
            DashboardCareRoutineCard({ restDays++ }, checkedInDays = displayedCase.value.checkIns)
        }
        cases.forEach { case ->
            restDays = 0
            displayedCase.value = case
            composeRule.waitForIdle()
            composeRule.onNodeWithText(case.headline).assertIsDisplayed()
            composeRule.onNodeWithText("+1 Rest Day").performClick()
            assertEquals(1, restDays)
        }
    }

    @Test
    fun completedLastSevenDaysChart_emptyState_isDisplayed() {
        composeRule.setSpoonContent { CompletedLastSevenDaysChart(emptyList()) }

        composeRule
            .onNodeWithText(
                "Complete tasks to view insights into how you typically complete work.",
            )
            .assertIsDisplayed()
    }

    @Test
    fun baselineSpoonEconomyChart_emptyState_isDisplayed() {
        composeRule.setSpoonContent { BaselineSpoonEconomyChart(emptyList()) }

        composeRule
            .onNodeWithText(
                "Complete tasks to see insights into your performance.",
            )
            .assertIsDisplayed()
    }

    @Test
    fun completedLastSevenDaysChart_populatedState_showsTotals() {
        composeRule.setSpoonContent {
            CompletedLastSevenDaysChart(
                listOf(
                    DailyCompletion("Mon", 1, 3),
                    DailyCompletion("Tue", 4, 2),
                ),
            )
        }

        composeRule.onNodeWithText("5 Task\nSpoons").assertIsDisplayed()
        composeRule.onNodeWithText("5 Event\nSpoons").assertIsDisplayed()
    }
}
