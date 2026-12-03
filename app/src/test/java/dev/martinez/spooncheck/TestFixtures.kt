package dev.martinez.spooncheck

import dev.martinez.spooncheck.database.Event
import dev.martinez.spooncheck.database.Task
import dev.martinez.spooncheck.modelsandstate.Category
import dev.martinez.spooncheck.modelsandstate.Priority
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private const val FIXTURESEED = 5_023

fun generatedTasks(
    count: Int,
    firstId: Long = 1L,
    completedIndexes: Set<Int> = emptySet(),
    seed: Int = FIXTURESEED,
): List<Task> {
    val random = Random(seed)
    return List(count) { index ->
        Task(
            id = firstId + index,
            title = generatedTitle(random),
            description = generatedDescription(random),
            spoons = random.nextInt(1, 10),
            priority = Priority.entries.random(random),
            category = Category.entries.random(random),
            dueDate = LocalDate(2026, random.nextInt(1, 13), random.nextInt(1, 29)),
            dueTime = LocalTime(random.nextInt(0, 24), random.nextInt(0, 60)),
            isDone = index in completedIndexes,
        )
    }
}

fun generatedEvents(
    count: Int,
    firstId: Long = 1L,
    completedIndexes: Set<Int> = emptySet(),
    seed: Int = FIXTURESEED,
): List<Event> {
    val random = Random(seed)
    return List(count) { index ->
        Event(
            id = firstId + index,
            title = generatedTitle(random),
            description = generatedDescription(random),
            spoons = random.nextInt(1, 10),
            priority = Priority.entries.random(random),
            category = Category.entries.random(random),
            onDate = LocalDate(2026, random.nextInt(1, 13), random.nextInt(1, 29)),
            atTime = LocalTime(random.nextInt(0, 24), random.nextInt(0, 60)),
            isDone = index in completedIndexes,
        )
    }
}

fun taskFixture(
    id: Long,
    isDone: Boolean = false,
    priority: Priority = Priority.Medium,
    dueDate: LocalDate = LocalDate(2026, 6, 15),
    dueTime: LocalTime = LocalTime(12, 0),
    spoons: Int = 1,
): Task =
    generatedTasks(
            count = 1,
            firstId = id,
            completedIndexes = if (isDone) setOf(0) else emptySet(),
            seed = id.toInt(),
        )
        .single()
        .copy(priority = priority, dueDate = dueDate, dueTime = dueTime, spoons = spoons)

private fun generatedTitle(random: Random): String {
    val verbs = listOf("Review", "Update", "Finalize", "Schedule", "Deploy")
    val nouns = listOf("roadmap", "budget", "report", "backlog", "proposal")
    return "${verbs.random(random)} ${nouns.random(random)}"
}

private fun generatedDescription(random: Random): String {
    val words = listOf("urgent", "detailed", "client", "team", "workflow", "milestone")
    return List(random.nextInt(3, 8)) { words.random(random) }.joinToString(" ")
}
