package com.ignitgroup.todoapp.feature.taskdetail

import com.ignitgroup.todoapp.domain.model.Task
import com.ignitgroup.todoapp.domain.usecase.DeleteTaskUseCase
import com.ignitgroup.todoapp.domain.usecase.ObserveTaskUseCase
import com.ignitgroup.todoapp.domain.usecase.ToggleTaskCompletionUseCase
import com.ignitgroup.todoapp.testing.FakeTaskRepository
import com.ignitgroup.todoapp.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class TaskDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val task = Task(id = 5, title = "Task", createdAt = Instant.parse("2026-11-10T10:00:00Z"))
    private val repository = FakeTaskRepository(listOf(task))

    private fun viewModel(taskId: Long) = TaskDetailViewModel(
        taskId = taskId,
        observeTask = ObserveTaskUseCase(repository),
        toggleTaskCompletion = ToggleTaskCompletionUseCase(repository),
        deleteTask = DeleteTaskUseCase(repository),
    )

    @Test
    fun `shows the task for the given id`() = runTest {
        val viewModel = viewModel(task.id)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertEquals(TaskDetailUiState.Success(task), viewModel.uiState.value)
    }

    @Test
    fun `deleting the task turns the state into not found`() = runTest {
        val viewModel = viewModel(task.id)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onDelete()

        assertEquals(TaskDetailUiState.NotFound, viewModel.uiState.value)
    }
}
