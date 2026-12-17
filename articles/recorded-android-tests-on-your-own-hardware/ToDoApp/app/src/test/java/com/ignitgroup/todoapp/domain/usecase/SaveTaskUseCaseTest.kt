package com.ignitgroup.todoapp.domain.usecase

import com.ignitgroup.todoapp.domain.model.Priority
import com.ignitgroup.todoapp.domain.model.Task
import com.ignitgroup.todoapp.testing.FakeTaskRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class SaveTaskUseCaseTest {

    private val now = Instant.parse("2026-11-10T10:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)

    @Test
    fun `blank title is rejected and nothing is saved`() = runTest {
        val repository = FakeTaskRepository()
        val result = SaveTaskUseCase(repository, clock)(null, "   ", "details", Priority.LOW, null)

        assertEquals(SaveTaskResult.EmptyTitle, result)
        assertTrue(repository.currentTasks.isEmpty())
    }

    @Test
    fun `new task is trimmed, open and stamped with the clock`() = runTest {
        val repository = FakeTaskRepository()
        val dueDate = LocalDate.parse("2026-11-12")

        val result = SaveTaskUseCase(repository, clock)(null, "  Buy milk ", " 2 liters ", Priority.HIGH, dueDate)

        val saved = repository.currentTasks.single()
        assertEquals(SaveTaskResult.Success(saved.id), result)
        assertEquals(
            Task(id = saved.id, title = "Buy milk", description = "2 liters", priority = Priority.HIGH, dueDate = dueDate, createdAt = now),
            saved,
        )
    }

    @Test
    fun `editing keeps completion state and creation time`() = runTest {
        val created = Instant.parse("2026-01-01T00:00:00Z")
        val existing = Task(id = 7, title = "Old", isCompleted = true, createdAt = created)
        val repository = FakeTaskRepository(listOf(existing))

        val result = SaveTaskUseCase(repository, clock)(7, "New", "", Priority.LOW, null)

        assertEquals(SaveTaskResult.Success(7), result)
        assertEquals(existing.copy(title = "New", priority = Priority.LOW), repository.currentTasks.single())
    }

    @Test
    fun `editing a missing task reports not found`() = runTest {
        val result = SaveTaskUseCase(FakeTaskRepository(), clock)(42, "Title", "", Priority.MEDIUM, null)

        assertEquals(SaveTaskResult.TaskNotFound, result)
    }
}
