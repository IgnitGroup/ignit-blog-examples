package com.ignitgroup.todoapp.feature.tasklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ignitgroup.todoapp.domain.model.Task
import com.ignitgroup.todoapp.domain.model.TaskFilter
import com.ignitgroup.todoapp.domain.usecase.ClearCompletedTasksUseCase
import com.ignitgroup.todoapp.domain.usecase.DeleteTaskUseCase
import com.ignitgroup.todoapp.domain.usecase.ObserveTasksUseCase
import com.ignitgroup.todoapp.domain.usecase.RestoreTaskUseCase
import com.ignitgroup.todoapp.domain.usecase.ToggleTaskCompletionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TaskListUiState(
    val isLoading: Boolean = true,
    val tasks: List<Task> = emptyList(),
    val filter: TaskFilter = TaskFilter.ALL,
    val totalCount: Int = 0,
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    /** Pending snackbar messages, oldest first. The UI takes each one with [TaskListViewModel.onMessageShown]. */
    val messages: List<TaskListMessage> = emptyList(),
)

/** One-off user messages. [id] keeps two otherwise equal messages apart. */
sealed interface TaskListMessage {
    val id: Long

    data class TaskDeleted(val task: Task, override val id: Long) : TaskListMessage
    data class CompletedCleared(val count: Int, override val id: Long) : TaskListMessage
}

@HiltViewModel
class TaskListViewModel @Inject constructor(
    observeTasks: ObserveTasksUseCase,
    private val toggleTaskCompletion: ToggleTaskCompletionUseCase,
    private val deleteTask: DeleteTaskUseCase,
    private val restoreTask: RestoreTaskUseCase,
    private val clearCompletedTasks: ClearCompletedTasksUseCase,
) : ViewModel() {

    private val filter = MutableStateFlow(TaskFilter.ALL)
    private val messages = MutableStateFlow<List<TaskListMessage>>(emptyList())
    private var nextMessageId = 0L

    val uiState: StateFlow<TaskListUiState> =
        combine(observeTasks(), filter, messages) { tasks, filter, messages ->
            val completedCount = tasks.count { it.isCompleted }
            TaskListUiState(
                isLoading = false,
                tasks = tasks.filter(filter::matches),
                filter = filter,
                totalCount = tasks.size,
                activeCount = tasks.size - completedCount,
                completedCount = completedCount,
                messages = messages,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TaskListUiState(),
        )

    fun onFilterChange(newFilter: TaskFilter) {
        filter.value = newFilter
    }

    fun onTaskCheckedChange(task: Task, completed: Boolean) {
        viewModelScope.launch { toggleTaskCompletion(task.id, completed) }
    }

    fun onDeleteTask(task: Task) {
        viewModelScope.launch {
            deleteTask(task.id)
            enqueue(TaskListMessage.TaskDeleted(task, nextMessageId++))
        }
    }

    fun onUndoDelete(task: Task) {
        viewModelScope.launch { restoreTask(task) }
    }

    fun onClearCompleted() {
        viewModelScope.launch {
            val count = clearCompletedTasks()
            if (count > 0) enqueue(TaskListMessage.CompletedCleared(count, nextMessageId++))
        }
    }

    fun onMessageShown(shown: TaskListMessage) {
        messages.update { queue -> queue.filterNot { it.id == shown.id } }
    }

    private fun enqueue(message: TaskListMessage) {
        messages.update { it + message }
    }
}
