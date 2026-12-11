package com.ignitgroup.todoapp.domain.model

import java.time.Instant
import java.time.LocalDate

data class Task(
    val id: Long = NEW_TASK_ID,
    val title: String,
    val description: String = "",
    val isCompleted: Boolean = false,
    val priority: Priority = Priority.MEDIUM,
    val dueDate: LocalDate? = null,
    val createdAt: Instant,
) {
    fun isOverdue(today: LocalDate): Boolean =
        !isCompleted && dueDate != null && dueDate.isBefore(today)

    companion object {
        const val NEW_TASK_ID = 0L
    }
}

/** Declared from lowest to highest so that [Enum.ordinal] can be used for ordering. */
enum class Priority { LOW, MEDIUM, HIGH }

enum class TaskFilter {
    ALL,
    ACTIVE,
    COMPLETED;

    fun matches(task: Task): Boolean = when (this) {
        ALL -> true
        ACTIVE -> !task.isCompleted
        COMPLETED -> task.isCompleted
    }
}
