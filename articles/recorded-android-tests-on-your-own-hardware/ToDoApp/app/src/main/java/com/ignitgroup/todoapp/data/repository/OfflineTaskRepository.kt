package com.ignitgroup.todoapp.data.repository

import com.ignitgroup.todoapp.data.local.TaskDao
import com.ignitgroup.todoapp.data.local.toDomain
import com.ignitgroup.todoapp.data.local.toEntity
import com.ignitgroup.todoapp.domain.model.Task
import com.ignitgroup.todoapp.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Local-only repository. Room runs queries off the main thread, so no dispatcher switching is needed. */
class OfflineTaskRepository @Inject constructor(
    private val taskDao: TaskDao,
) : TaskRepository {

    override fun observeTasks(): Flow<List<Task>> =
        taskDao.observeAll()
            .map { entities -> entities.map { it.toDomain() } }
            .distinctUntilChanged()

    override fun observeTask(id: Long): Flow<Task?> =
        taskDao.observeById(id)
            .map { it?.toDomain() }
            .distinctUntilChanged()

    override suspend fun getTask(id: Long): Task? = taskDao.getById(id)?.toDomain()

    override suspend fun saveTask(task: Task): Long =
        if (task.id == Task.NEW_TASK_ID) {
            taskDao.insert(task.toEntity())
        } else {
            taskDao.update(task.toEntity())
            task.id
        }

    override suspend fun restoreTask(task: Task) {
        taskDao.insertOrReplace(task.toEntity())
    }

    override suspend fun setTaskCompleted(id: Long, completed: Boolean) =
        taskDao.updateCompleted(id, completed)

    override suspend fun deleteTask(id: Long) = taskDao.deleteById(id)

    override suspend fun deleteCompletedTasks(): Int = taskDao.deleteCompleted()
}
