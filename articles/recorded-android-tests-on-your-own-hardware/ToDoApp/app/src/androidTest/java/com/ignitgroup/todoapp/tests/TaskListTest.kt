package com.ignitgroup.todoapp.tests

import com.ignitgroup.todoapp.domain.model.Priority
import com.ignitgroup.todoapp.testing.TodoAppTest
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

@HiltAndroidTest
class TaskListTest : TodoAppTest() {

    @Test
    fun checkingTask_marksItCompleted() {
        givenTasks(task("Buy milk"))

        taskList
            .toggleTask("Buy milk")
            .assertTaskCompleted("Buy milk")
            .assertProgress("All tasks completed. Nice work!")
    }

    @Test
    fun uncheckingTask_marksItActive() {
        givenTasks(task("Buy milk", isCompleted = true))

        taskList
            .toggleTask("Buy milk")
            .assertTaskCompleted("Buy milk", completed = false)
            .assertProgress("0 of 1 completed")
    }

    @Test
    fun activeFilter_showsOnlyOpenTasks() {
        givenTasks(task("Open task"), task("Done task", isCompleted = true))

        taskList
            .assertTaskShown("Done task")
            .selectFilter("Active")
            .assertTaskShown("Open task")
            .assertTaskNotShown("Done task")
    }

    @Test
    fun doneFilter_showsOnlyCompletedTasks() {
        givenTasks(task("Open task"), task("Done task", isCompleted = true))

        taskList
            .assertTaskShown("Open task")
            .selectFilter("Done")
            .assertTaskShown("Done task")
            .assertTaskNotShown("Open task")
    }

    @Test
    fun doneFilter_withNoCompletedTasks_showsEmptyMessage() {
        givenTasks(task("Open task"))

        taskList
            .assertTaskShown("Open task")
            .selectFilter("Done")
            .assertEmptyState("Nothing completed yet")
    }

    @Test
    fun activeFilter_withAllTasksDone_showsCaughtUpMessage() {
        givenTasks(task("Done task", isCompleted = true))

        taskList
            .assertTaskShown("Done task")
            .selectFilter("Active")
            .assertEmptyState("You're all caught up")
    }

    @Test
    fun allFilter_afterOtherFilter_showsEverythingAgain() {
        givenTasks(task("Open task"), task("Done task", isCompleted = true))

        taskList
            .selectFilter("Done")
            .assertTaskNotShown("Open task")
            .selectFilter("All")
            .assertTaskShown("Open task")
            .assertTaskShown("Done task")
    }

    @Test
    fun tasks_areSortedByPriority() {
        givenTasks(
            task("Low task", priority = Priority.LOW),
            task("High task", priority = Priority.HIGH),
            task("Medium task", priority = Priority.MEDIUM),
        )

        taskList.assertOrder("High task", "Medium task", "Low task")
    }

    @Test
    fun completedTasks_areListedAfterOpenTasks() {
        givenTasks(
            task("Done high", priority = Priority.HIGH, isCompleted = true),
            task("Open low", priority = Priority.LOW),
        )

        taskList.assertOrder("Open low", "Done high")
    }

    @Test
    fun tasksWithSamePriority_earlierDueDateFirst() {
        val today = LocalDate.now()
        givenTasks(
            task("Due later", dueDate = today.plusDays(5), createdAt = Instant.now()),
            task("Due tomorrow", dueDate = today.plusDays(1), createdAt = Instant.now().minusSeconds(60)),
        )

        taskList.assertOrder("Due tomorrow", "Due later")
    }

    @Test
    fun overdueTask_showsYesterdayTag() {
        givenTasks(task("Overdue", dueDate = LocalDate.now().minusDays(1)))

        taskList.assertTaskShows("Overdue", "Yesterday")
    }
}
