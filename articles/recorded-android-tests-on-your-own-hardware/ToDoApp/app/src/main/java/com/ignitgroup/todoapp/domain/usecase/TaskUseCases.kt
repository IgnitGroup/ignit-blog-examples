package com.ignitgroup.todoapp.domain.usecase

import com.ignitgroup.todoapp.domain.model.Task
import com.ignitgroup.todoapp.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Observes all tasks ordered for display: open tasks first, then by priority (high first),
 * due date (earliest first, no date last) and creation time (newest first).
 */
class ObserveTasksUseCase @Inject constructor(
    private val repository: TaskRepository,
) {
    operator fun invoke(): Flow<List<Task>> =
        repository.observeTasks().map { tasks -> tasks.sortedWith(DisplayOrder) }

    private companion object {
        val DisplayOrder: Comparator<Task> = compareBy<Task> { it.isCompleted }
            .thenByDescending { it.priority.ordinal }
            .thenBy(nullsLast()) { it.dueDate }
            .thenByDescending { it.createdAt }
    }
}

class ObserveTaskUseCase @Inject constructor(
    private val repository: TaskRepository,
) {
    operator fun invoke(id: Long): Flow<Task?> = repository.observeTask(id)
}

class GetTaskUseCase @Inject constructor(
    private val repository: TaskRepository,
) {
    suspend operator fun invoke(id: Long): Task? = repository.getTask(id)
}

class ToggleTaskCompletionUseCase @Inject constructor(
    private val repository: TaskRepository,
) {
    suspend operator fun invoke(id: Long, completed: Boolean) =
        repository.setTaskCompleted(id, completed)
}

class DeleteTaskUseCase @Inject constructor(
    private val repository: TaskRepository,
) {
    suspend operator fun invoke(id: Long) = repository.deleteTask(id)
}

class RestoreTaskUseCase @Inject constructor(
    private val repository: TaskRepository,
) {
    suspend operator fun invoke(task: Task) = repository.restoreTask(task)
}

class ClearCompletedTasksUseCase @Inject constructor(
    private val repository: TaskRepository,
) {
    suspend operator fun invoke(): Int = repository.deleteCompletedTasks()
}
