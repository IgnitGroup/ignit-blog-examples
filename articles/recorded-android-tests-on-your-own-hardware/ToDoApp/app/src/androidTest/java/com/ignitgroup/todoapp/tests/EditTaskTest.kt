package com.ignitgroup.todoapp.tests

import com.ignitgroup.todoapp.domain.model.Priority
import com.ignitgroup.todoapp.testing.TodoAppTest
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test
import java.time.LocalDate

@HiltAndroidTest
class EditTaskTest : TodoAppTest() {

    @Test
    fun editTitle_updatesDetailAndList() {
        givenTasks(task("Original title"))

        taskList.openTask("Original title")
        taskDetail.tapEdit()
        addEditTask
            .assertIsShown("Edit task")
            .replaceTitle("Renamed title")
            .save()
        taskDetail
            .assertIsShown("Renamed title")
            .goBack()

        taskList
            .assertTaskShown("Renamed title")
            .assertTaskNotShown("Original title")
    }

    @Test
    fun editPriority_updatesTag() {
        givenTasks(task("Pay rent", priority = Priority.LOW))

        taskList.openTask("Pay rent")
        taskDetail.tapEdit()
        addEditTask
            .selectPriority("High")
            .save()

        taskDetail.assertShows("High")
    }

    @Test
    fun removeDueDate_showsNoDueDate() {
        givenTasks(task("Call the bank", dueDate = LocalDate.now().plusDays(1)))

        taskList.openTask("Call the bank")
        taskDetail.tapEdit()
        addEditTask
            .assertDueDate("Tomorrow")
            .removeDueDate()
            .save()

        taskDetail.assertShows("No due date")
    }

    @Test
    fun editToEmptyTitle_showsError() {
        givenTasks(task("Buy milk"))

        taskList.openTask("Buy milk")
        taskDetail.tapEdit()
        addEditTask
            .replaceTitle("")
            .save()
            .assertTitleError()
    }

    @Test
    fun cancelEdit_keepsOriginalTask() {
        givenTasks(task("Buy milk"))

        taskList.openTask("Buy milk")
        taskDetail.tapEdit()
        addEditTask
            .replaceTitle("Changed but not saved")
            .cancel()

        taskDetail.assertIsShown("Buy milk")
    }
}
