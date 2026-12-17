package com.ignitgroup.todoapp.tests

import com.ignitgroup.todoapp.testing.TodoAppTest
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

@HiltAndroidTest
class AppLaunchTest : TodoAppTest() {

    @Test
    fun launch_withNoTasks_showsEmptyState() {
        taskList
            .assertIsShown()
            .assertEmptyState()
            .assertProgress("Let's get started")
    }

    @Test
    fun launch_withExistingTasks_showsThemAndProgress() {
        givenTasks(task("Buy milk"), task("Walk the dog", isCompleted = true))

        taskList
            .assertTaskShown("Buy milk")
            .assertTaskShown("Walk the dog")
            .assertProgress("1 of 2 completed")
    }

    @Test
    fun launch_withAllTasksCompleted_showsAllDoneMessage() {
        givenTasks(task("Done 1", isCompleted = true), task("Done 2", isCompleted = true))

        taskList.assertProgress("All tasks completed. Nice work!")
    }
}
