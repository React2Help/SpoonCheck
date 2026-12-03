package dev.martinez.spooncheck

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import dev.martinez.spooncheck.database.Task
import dev.martinez.spooncheck.modelsandstate.AppTheme
import dev.martinez.spooncheck.modelsandstate.Category
import dev.martinez.spooncheck.modelsandstate.Priority
import dev.martinez.spooncheck.theme.SpoonCheckTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

fun ComposeContentTestRule.setSpoonContent(content: @Composable () -> Unit) {
    setContent { SpoonCheckTheme(AppTheme.FOREST) { content() } }
}

fun uiTask(
    id: Long = 1L,
    title: String = "Task $id",
    description: String = "Description $id",
    priority: Priority = Priority.Medium,
    category: Category = Category.Work,
    spoons: Int = 2,
    dueDate: LocalDate = LocalDate(2026, 6, 15),
    dueTime: LocalTime = LocalTime(9, 30),
): Task =
    Task(
        id = id,
        title = title,
        description = description,
        priority = priority,
        category = category,
        spoons = spoons,
        dueDate = dueDate,
        dueTime = dueTime,
        isDone = false,
    )
