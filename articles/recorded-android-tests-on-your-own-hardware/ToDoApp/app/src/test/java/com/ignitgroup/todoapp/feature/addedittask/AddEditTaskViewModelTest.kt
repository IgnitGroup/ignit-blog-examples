package com.ignitgroup.todoapp.feature.addedittask

import androidx.lifecycle.SavedStateHandle
import com.ignitgroup.todoapp.domain.model.Priority
import com.ignitgroup.todoapp.domain.model.Task
import com.ignitgroup.todoapp.domain.usecase.GetTaskUseCase
import com.ignitgroup.todoapp.domain.usecase.SaveTaskUseCase
import com.ignitgroup.todoapp.testing.FakeTaskRepository
import com.ignitgroup.todoapp.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class AddEditTaskViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = Instant.parse("2026-11-10T10:00:00Z")
    private val existing = Task(id = 3, title = "Stored title", priority = Priority.LOW, createdAt = now)
    private val repository = FakeTaskRepository(listOf(existing))

    private fun viewModel(handle: SavedStateHandle, taskId: Long? = null) = AddEditTaskViewModel(
        taskId = taskId,
        savedStateHandle = handle,
        getTask = GetTaskUseCase(repository),
        saveTask = SaveTaskUseCase(repository, Clock.fixed(now, ZoneOffset.UTC)),
    )

    @Test
    fun `typed fields survive process death`() {
        val handle = SavedStateHandle()
        viewModel(handle).apply {
            onTitleChange("Buy milk")
            onDescriptionChange("2 liters")
            onPriorityChange(Priority.HIGH)
            onDueDateChange(LocalDate.parse("2026-11-12"))
        }

        // A new ViewModel with the same (saved and restored) handle, as after process death.
        val restored = viewModel(handle).uiState.value

        assertEquals("Buy milk", restored.title)
        assertEquals("2 liters", restored.description)
        assertEquals(Priority.HIGH, restored.priority)
        assertEquals(LocalDate.parse("2026-11-12"), restored.dueDate)
    }

    @Test
    fun `edits survive process death instead of being reloaded from the database`() {
        val handle = SavedStateHandle()
        val first = viewModel(handle, taskId = existing.id)
        assertEquals("Stored title", first.uiState.value.title)
        first.onTitleChange("Edited title")

        val restored = viewModel(handle, taskId = existing.id).uiState.value

        assertEquals("Edited title", restored.title)
        assertEquals(Priority.LOW, restored.priority)
    }

    @Test
    fun `saving a new task closes the screen`() {
        val viewModel = viewModel(SavedStateHandle())
        viewModel.onTitleChange("New task")

        viewModel.onSave()

        assertTrue(viewModel.uiState.value.isDone)
        assertTrue(repository.currentTasks.any { it.title == "New task" })
    }
}
