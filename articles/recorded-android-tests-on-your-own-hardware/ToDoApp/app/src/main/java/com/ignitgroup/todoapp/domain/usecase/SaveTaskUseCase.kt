package com.ignitgroup.todoapp.domain.usecase

import com.ignitgroup.todoapp.domain.model.Priority
import com.ignitgroup.todoapp.domain.model.Task
import com.ignitgroup.todoapp.domain.repository.TaskRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

sealed interface SaveTaskResult {
    data class Success(val taskId: Long) : SaveTaskResult
    data object EmptyTitle : SaveTaskResult
    data object TaskNotFound : SaveTaskResult
}

/** Validates and saves a new task (`id == null`) or updates an existing one. */
class SaveTaskUseCase @Inject constructor(
    private val repository: TaskRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        id: Long?,
        title: String,
        description: String,
        priority: Priority,
        dueDate: LocalDate?,
    ): SaveTaskResult {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return SaveTaskResult.EmptyTitle

        val task = if (id == null) {
            Task(
                title = trimmedTitle,
                description = description.trim(),
                priority = priority,
                dueDate = dueDate,
                createdAt = clock.instant(),
            )
        } else {
            val existing = repository.getTask(id) ?: return SaveTaskResult.TaskNotFound
            existing.copy(
                title = trimmedTitle,
                description = description.trim(),
                priority = priority,
                dueDate = dueDate,
            )
        }
        return SaveTaskResult.Success(repository.saveTask(task))
    }
}
