package com.ignitgroup.todoapp.feature.taskdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ignitgroup.todoapp.domain.model.Task
import com.ignitgroup.todoapp.domain.usecase.DeleteTaskUseCase
import com.ignitgroup.todoapp.domain.usecase.ObserveTaskUseCase
import com.ignitgroup.todoapp.domain.usecase.ToggleTaskCompletionUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface TaskDetailUiState {
    data object Loading : TaskDetailUiState
    data class Success(val task: Task) : TaskDetailUiState
    /** The task does not exist, e.g. it was just deleted. */
    data object NotFound : TaskDetailUiState
}

@HiltViewModel(assistedFactory = TaskDetailViewModel.Factory::class)
class TaskDetailViewModel @AssistedInject constructor(
    @Assisted private val taskId: Long,
    observeTask: ObserveTaskUseCase,
    private val toggleTaskCompletion: ToggleTaskCompletionUseCase,
    private val deleteTask: DeleteTaskUseCase,
) : ViewModel() {

    val uiState: StateFlow<TaskDetailUiState> = observeTask(taskId)
        .map { task -> if (task == null) TaskDetailUiState.NotFound else TaskDetailUiState.Success(task) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TaskDetailUiState.Loading,
        )

    fun onCompletedChange(completed: Boolean) {
        viewModelScope.launch { toggleTaskCompletion(taskId, completed) }
    }

    /** Observing the task turns the state into [TaskDetailUiState.NotFound], which closes the screen. */
    fun onDelete() {
        viewModelScope.launch { deleteTask(taskId) }
    }

    /** Creates the ViewModel with the task id from the type-safe navigation route. */
    @AssistedFactory
    interface Factory {
        fun create(taskId: Long): TaskDetailViewModel
    }
}
