package com.ignitgroup.todoapp.feature.tasklist

import com.ignitgroup.todoapp.domain.model.Task
import com.ignitgroup.todoapp.domain.model.TaskFilter
import com.ignitgroup.todoapp.domain.usecase.ClearCompletedTasksUseCase
import com.ignitgroup.todoapp.domain.usecase.DeleteTaskUseCase
import com.ignitgroup.todoapp.domain.usecase.ObserveTasksUseCase
import com.ignitgroup.todoapp.domain.usecase.RestoreTaskUseCase
import com.ignitgroup.todoapp.domain.usecase.ToggleTaskCompletionUseCase
import com.ignitgroup.todoapp.testing.FakeTaskRepository
import com.ignitgroup.todoapp.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class TaskListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = Instant.parse("2026-11-10T10:00:00Z")
    private val open = Task(id = 1, title = "Open", createdAt = now)
    private val done = Task(id = 2, title = "Done", isCompleted = true, createdAt = now)
    private val repository = FakeTaskRepository(listOf(open, done))

    private lateinit var viewModel: TaskListViewModel

    // Created after MainDispatcherRule has replaced Dispatchers.Main, so viewModelScope uses it.
    @Before
    fun setUp() {
        viewModel = TaskListViewModel(
            observeTasks = ObserveTasksUseCase(repository),
            toggleTaskCompletion = ToggleTaskCompletionUseCase(repository),
            deleteTask = DeleteTaskUseCase(repository),
            restoreTask = RestoreTaskUseCase(repository),
            clearCompletedTasks = ClearCompletedTasksUseCase(repository),
        )
    }

    /** Keeps the WhileSubscribed state flow active for the duration of the test. */
    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    @Test
    fun `state exposes tasks and counts once loaded`() = runTest {
        collectUiState()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(listOf(open, done), state.tasks)
        assertEquals(Triple(2, 1, 1), Triple(state.totalCount, state.activeCount, state.completedCount))
    }

    @Test
    fun `filter narrows the list but keeps the counts`() = runTest {
        collectUiState()

        viewModel.onFilterChange(TaskFilter.COMPLETED)

        val state = viewModel.uiState.value
        assertEquals(listOf(done), state.tasks)
        assertEquals(2, state.totalCount)
    }

    @Test
    fun `toggling completion updates the task`() = runTest {
        collectUiState()

        viewModel.onTaskCheckedChange(open, true)

        assertEquals(2, viewModel.uiState.value.completedCount)
    }

    @Test
    fun `deleting queues an undo message and undo restores the task`() = runTest {
        collectUiState()

        viewModel.onDeleteTask(open)
        val message = viewModel.uiState.value.messages.single() as TaskListMessage.TaskDeleted
        assertEquals(open, message.task)
        assertEquals(listOf(done), viewModel.uiState.value.tasks)

        viewModel.onMessageShown(message)
        viewModel.onUndoDelete(message.task)

        assertEquals(listOf(open, done), viewModel.uiState.value.tasks)
        assertTrue(viewModel.uiState.value.messages.isEmpty())
    }

    @Test
    fun `a second delete does not replace the first undo message`() = runTest {
        collectUiState()

        viewModel.onDeleteTask(open)
        viewModel.onDeleteTask(done)
        val (first, second) = viewModel.uiState.value.messages
        assertEquals(listOf(open, done), listOf(first, second).map { (it as TaskListMessage.TaskDeleted).task })

        viewModel.onMessageShown(first)

        assertEquals(listOf(second), viewModel.uiState.value.messages)
    }

    @Test
    fun `undo is safe when the task is already back`() = runTest {
        collectUiState()

        viewModel.onUndoDelete(open)

        assertEquals(listOf(open, done), viewModel.uiState.value.tasks)
    }

    @Test
    fun `clearing completed removes them and reports the count`() = runTest {
        collectUiState()

        viewModel.onClearCompleted()

        val state = viewModel.uiState.value
        assertEquals(listOf(open), state.tasks)
        assertEquals(1, (state.messages.single() as TaskListMessage.CompletedCleared).count)
    }
}
