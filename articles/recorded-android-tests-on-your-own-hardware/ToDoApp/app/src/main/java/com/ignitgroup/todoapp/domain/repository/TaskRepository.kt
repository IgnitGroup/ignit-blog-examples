package com.ignitgroup.todoapp.domain.repository

import com.ignitgroup.todoapp.domain.model.Task
import kotlinx.coroutines.flow.Flow

interface TaskRepository {

    fun observeTasks(): Flow<List<Task>>

    /** Emits `null` when the task does not exist (or was deleted). */
    fun observeTask(id: Long): Flow<Task?>

    suspend fun getTask(id: Long): Task?

    /** Inserts the task when its id is [Task.NEW_TASK_ID], updates it otherwise. Returns the task id. */
    suspend fun saveTask(task: Task): Long

    /** Re-inserts a previously deleted task with its original id, replacing any row with that id. */
    suspend fun restoreTask(task: Task)

    suspend fun setTaskCompleted(id: Long, completed: Boolean)

    suspend fun deleteTask(id: Long)

    /** Returns the number of deleted tasks. */
    suspend fun deleteCompletedTasks(): Int
}
