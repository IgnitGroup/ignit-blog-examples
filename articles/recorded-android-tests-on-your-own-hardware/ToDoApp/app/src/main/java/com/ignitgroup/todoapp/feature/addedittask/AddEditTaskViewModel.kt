package com.ignitgroup.todoapp.feature.addedittask

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ignitgroup.todoapp.domain.model.Priority
import com.ignitgroup.todoapp.domain.usecase.GetTaskUseCase
import com.ignitgroup.todoapp.domain.usecase.SaveTaskResult
import com.ignitgroup.todoapp.domain.usecase.SaveTaskUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import java.time.LocalDate

data class AddEditTaskUiState(
    val isNewTask: Boolean,
    val isLoading: Boolean = false,
    val title: String = "",
    val description: String = "",
    val priority: Priority = Priority.MEDIUM,
    val dueDate: LocalDate? = null,
    val showTitleError: Boolean = false,
    val isSaving: Boolean = false,
    /** The screen should close: the task was saved, or the task being edited no longer exists. */
    val isDone: Boolean = false,
)

/** [taskId] is `null` when adding a new task. */
@HiltViewModel(assistedFactory = AddEditTaskViewModel.Factory::class)
class AddEditTaskViewModel @AssistedInject constructor(
    @Assisted private val taskId: Long?,
    private val savedStateHandle: SavedStateHandle,
    private val getTask: GetTaskUseCase,
    private val saveTask: SaveTaskUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditTaskUiState(isNewTask = taskId == null))
    val uiState: StateFlow<AddEditTaskUiState> = _uiState.asStateFlow()

    init {
        when {
            // Process death: restore what the user had typed instead of reloading from the database.
            savedStateHandle.contains(KEY_TITLE) -> restoreForm()
            taskId != null -> loadTask(taskId)
        }
    }

    private fun restoreForm() {
        _uiState.update {
            it.copy(
                title = savedStateHandle[KEY_TITLE] ?: "",
                description = savedStateHandle[KEY_DESCRIPTION] ?: "",
                priority = savedStateHandle.get<String>(KEY_PRIORITY)
                    ?.let { name -> Priority.entries.firstOrNull { p -> p.name == name } }
                    ?: Priority.MEDIUM,
                dueDate = savedStateHandle.get<Long>(KEY_DUE_DATE_EPOCH_DAY)?.let(LocalDate::ofEpochDay),
            )
        }
    }

    /** Updates the form and mirrors its fields into [savedStateHandle]. */
    private fun updateForm(transform: (AddEditTaskUiState) -> AddEditTaskUiState) {
        val state = _uiState.updateAndGet(transform)
        savedStateHandle[KEY_TITLE] = state.title
        savedStateHandle[KEY_DESCRIPTION] = state.description
        savedStateHandle[KEY_PRIORITY] = state.priority.name
        savedStateHandle[KEY_DUE_DATE_EPOCH_DAY] = state.dueDate?.toEpochDay()
    }

    private fun loadTask(id: Long) {
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val task = getTask(id)
            if (task == null) {
                _uiState.update { it.copy(isLoading = false, isDone = true) }
            } else {
                updateForm {
                    it.copy(
                        isLoading = false,
                        title = task.title,
                        description = task.description,
                        priority = task.priority,
                        dueDate = task.dueDate,
                    )
                }
            }
        }
    }

    fun onTitleChange(title: String) {
        updateForm { it.copy(title = title, showTitleError = false) }
    }

    fun onDescriptionChange(description: String) {
        updateForm { it.copy(description = description) }
    }

    fun onPriorityChange(priority: Priority) {
        updateForm { it.copy(priority = priority) }
    }

    fun onDueDateChange(dueDate: LocalDate?) {
        updateForm { it.copy(dueDate = dueDate) }
    }

    fun onSave() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = saveTask(
                id = taskId,
                title = state.title,
                description = state.description,
                priority = state.priority,
                dueDate = state.dueDate,
            )
            _uiState.update {
                when (result) {
                    is SaveTaskResult.Success, SaveTaskResult.TaskNotFound -> it.copy(isSaving = false, isDone = true)
                    SaveTaskResult.EmptyTitle -> it.copy(isSaving = false, showTitleError = true)
                }
            }
        }
    }

    /** Creates the ViewModel with the task id from the type-safe navigation route (`null` to add). */
    @AssistedFactory
    interface Factory {
        fun create(taskId: Long?): AddEditTaskViewModel
    }

    private companion object {
        const val KEY_TITLE = "form_title"
        const val KEY_DESCRIPTION = "form_description"
        const val KEY_PRIORITY = "form_priority"
        const val KEY_DUE_DATE_EPOCH_DAY = "form_due_date"
    }
}
