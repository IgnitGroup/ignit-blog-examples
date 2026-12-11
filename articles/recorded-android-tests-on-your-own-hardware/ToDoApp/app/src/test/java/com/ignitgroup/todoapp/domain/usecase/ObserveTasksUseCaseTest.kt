package com.ignitgroup.todoapp.domain.usecase

import com.ignitgroup.todoapp.domain.model.Priority
import com.ignitgroup.todoapp.domain.model.Task
import com.ignitgroup.todoapp.testing.FakeTaskRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class ObserveTasksUseCaseTest {

    private val now = Instant.parse("2026-11-10T10:00:00Z")
    private val today = LocalDate.parse("2026-11-10")

    @Test
    fun `orders open before completed, then by priority, due date and newest first`() = runTest {
        val tasks = listOf(
            task(1, "done high", Priority.HIGH, completed = true),
            task(2, "low", Priority.LOW),
            task(3, "high, no date", Priority.HIGH),
            task(4, "high, due tomorrow", Priority.HIGH, dueDate = today.plusDays(1)),
            task(5, "high, due today", Priority.HIGH, dueDate = today),
            task(6, "medium, older", Priority.MEDIUM, createdAt = now.minusSeconds(60)),
            task(7, "medium, newer", Priority.MEDIUM, createdAt = now),
        )
        val useCase = ObserveTasksUseCase(FakeTaskRepository(tasks))

        val ordered = useCase().first().map { it.id }

        assertEquals(listOf(5L, 4L, 3L, 7L, 6L, 2L, 1L), ordered)
    }

    private fun task(
        id: Long,
        title: String,
        priority: Priority,
        completed: Boolean = false,
        dueDate: LocalDate? = null,
        createdAt: Instant = now,
    ) = Task(id = id, title = title, isCompleted = completed, priority = priority, dueDate = dueDate, createdAt = createdAt)
}
