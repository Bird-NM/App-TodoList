package com.example.apptodo_list

import com.example.apptodo_list.data.Task
import com.example.apptodo_list.data.TaskFilter
import com.example.apptodo_list.data.TaskFilters
import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class TaskFiltersTest {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    private val now = dateFormat.parse("2026-06-10 09:00")!!

    @Test
    fun filter_returnsOnlyActiveTasksByDefault() {
        val tasks = listOf(
            task(title = "Active", completed = false, deadline = "2026-06-10 10:00"),
            task(title = "Done", completed = true, deadline = "2026-06-10 08:00")
        )

        val result = TaskFilters.filter(tasks, TaskFilter.ALL, now = now)

        assertEquals(listOf("Active"), result.map { it.title })
    }

    @Test
    fun filter_findsOverdueTasks() {
        val tasks = listOf(
            task(title = "Late", deadline = "2026-06-10 08:00"),
            task(title = "Later", deadline = "2026-06-10 10:00")
        )

        val result = TaskFilters.filter(tasks, TaskFilter.OVERDUE, now = now)

        assertEquals(listOf("Late"), result.map { it.title })
    }

    @Test
    fun filter_searchesTitleAndDescription() {
        val tasks = listOf(
            task(title = "Buy coffee", description = "Arabica", deadline = "2026-06-10 10:00"),
            task(title = "Read book", description = "Kotlin", deadline = "2026-06-10 11:00")
        )

        val result = TaskFilters.filter(tasks, TaskFilter.ALL, query = "kot", now = now)

        assertEquals(listOf("Read book"), result.map { it.title })
    }

    private fun task(
        title: String,
        description: String = "",
        deadline: String,
        completed: Boolean = false
    ): Task = Task(
        id = title,
        title = title,
        description = description,
        deadline = deadline,
        isCompleted = completed,
        userId = "user"
    )
}
