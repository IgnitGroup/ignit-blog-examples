package com.ignitgroup.todoapp.tests

import com.ignitgroup.todoapp.domain.model.Priority
import com.ignitgroup.todoapp.testing.TodoAppTest
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test
import java.time.LocalDate

@HiltAndroidTest
class TaskDetailTest : TodoAppTest() {

    @Test
    fun openingTask_showsAllDetails() {
        givenTasks(
            task(
                "Prepare devices",
                description = "Charge all three phones",
                priority = Priority.HIGH,
                dueDate = LocalDate.now().plusDays(1),
            ),
        )

        taskList.openTask("Prepare devices")

        taskDetail
            .assertIsShown("Prepare devices")
            .assertShows("Charge all three phones")
            .assertShows("High")
            .assertShows("Tomorrow")
            .assertStatus("In progress")
    }

    @Test
    fun taskWithoutDescription_showsPlaceholder() {
        givenTasks(task("No details"))

        taskList.openTask("No details")

        taskDetail
            .assertShows("No description")
            .assertShows("No due date")
    }

    @Test
    fun markComplete_updatesStatusAndList() {
        givenTasks(task("Buy milk"))

        taskList.openTask("Buy milk")
        taskDetail
            .markComplete()
            .assertStatus("Completed")
            .goBack()

        taskList.assertTaskCompleted("Buy milk")
    }

    @Test
    fun markActive_reopensCompletedTask() {
        givenTasks(task("Buy milk", isCompleted = true))

        taskList.openTask("Buy milk")
        taskDetail
            .assertStatus("Completed")
            .markActive()
            .assertStatus("In progress")
            .goBack()

        taskList.assertTaskCompleted("Buy milk", completed = false)
    }

    @Test
    fun back_returnsToList() {
        givenTasks(task("Buy milk"))

        taskList.openTask("Buy milk")
        taskDetail.assertIsShown("Buy milk").goBack()

        taskList
            .assertIsShown()
            .assertTaskShown("Buy milk")
    }
}
