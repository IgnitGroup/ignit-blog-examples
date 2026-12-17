package com.ignitgroup.todoapp.testing

import com.ignitgroup.todoapp.domain.model.Task
import com.ignitgroup.todoapp.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeTaskRepository(
    initialTasks: List<Task> = emptyList(),
    /** When set, [observeTasks] fails with this error, e.g. to simulate a database that cannot be opened. */
    private val observeError: Throwable? = null,
) : TaskRepository {

    private val tasks = MutableStateFlow(initialTasks.associateBy { it.id })
    private var nextId = (initialTasks.maxOfOrNull { it.id } ?: 0L) + 1

    val currentTasks: List<Task> get() = tasks.value.values.toList()

    override fun observeTasks(): Flow<List<Task>> =
        observeError?.let { error -> flow { throw error } } ?: tasks.map { it.values.toList() }

    override fun observeTask(id: Long): Flow<Task?> = tasks.map { it[id] }

    override suspend fun getTask(id: Long): Task? = tasks.value[id]

    override suspend fun saveTask(task: Task): Long {
        val saved = if (task.id == Task.NEW_TASK_ID) task.copy(id = nextId++) else task
        tasks.update { it + (saved.id to saved) }
        return saved.id
    }

    override suspend fun restoreTask(task: Task) {
        tasks.update { it + (task.id to task) }
    }

    override suspend fun setTaskCompleted(id: Long, completed: Boolean) {
        tasks.update { map -> map[id]?.let { map + (id to it.copy(isCompleted = completed)) } ?: map }
    }

    override suspend fun deleteTask(id: Long) {
        tasks.update { it - id }
    }

    override suspend fun deleteCompletedTasks(): Int {
        val completed = tasks.value.values.filter { it.isCompleted }
        tasks.update { map -> map - completed.map { it.id }.toSet() }
        return completed.size
    }
}
