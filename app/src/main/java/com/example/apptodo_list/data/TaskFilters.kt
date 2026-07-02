package com.example.apptodo_list.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class TaskFilter {
    ALL,
    TODAY,
    UPCOMING,
    OVERDUE,
    PRIORITY,
    DATE
}

data class TaskSummary(
    val total: Int,
    val completed: Int,
    val overdue: Int
) {
    val active: Int = total - completed
    val progressPercent: Int = if (total > 0) (completed * 100) / total else 0
}

object TaskFilters {
    private val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val deadlineFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    fun filter(
        tasks: List<Task>,
        filter: TaskFilter,
        query: String = "",
        selectedPriority: String? = null,
        selectedDate: String? = null,
        now: Date = Date()
    ): List<Task> {
        val normalizedQuery = query.trim().lowercase(Locale.getDefault())

        return tasks
            .asSequence()
            .filter { task ->
                normalizedQuery.isEmpty() ||
                    task.title.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                    task.description.lowercase(Locale.getDefault()).contains(normalizedQuery)
            }
            .filter { task ->
                when (filter) {
                    TaskFilter.ALL -> !task.isCompleted
                    TaskFilter.TODAY -> !task.isCompleted && task.deadline.startsWith(dayFormat.format(now))
                    TaskFilter.UPCOMING -> !task.isCompleted && parseDeadline(task)?.after(now) == true
                    TaskFilter.OVERDUE -> !task.isCompleted && isOverdue(task, now)
                    TaskFilter.PRIORITY -> !task.isCompleted && selectedPriority?.let { task.priority == it } ?: true
                    TaskFilter.DATE -> !task.isCompleted && selectedDate?.let { task.deadline.startsWith(it) } ?: true
                }
            }
            .sortedWith(compareBy<Task> { it.isCompleted }.thenBy { parseDeadline(it)?.time ?: Long.MAX_VALUE })
            .toList()
    }

    fun completed(tasks: List<Task>): List<Task> {
        return tasks.filter { it.isCompleted }.sortedByDescending { it.updatedAt }
    }

    fun summary(tasks: List<Task>, now: Date = Date()): TaskSummary {
        return TaskSummary(
            total = tasks.size,
            completed = tasks.count { it.isCompleted },
            overdue = tasks.count { isOverdue(it, now) }
        )
    }

    fun parseDeadline(task: Task): Date? {
        return runCatching { deadlineFormat.parse(task.deadline) }.getOrNull()
    }

    fun todayString(calendar: Calendar = Calendar.getInstance()): String {
        return dayFormat.format(calendar.time)
    }

    private fun isOverdue(task: Task, now: Date): Boolean {
        return !task.isCompleted && parseDeadline(task)?.before(now) == true
    }
}
