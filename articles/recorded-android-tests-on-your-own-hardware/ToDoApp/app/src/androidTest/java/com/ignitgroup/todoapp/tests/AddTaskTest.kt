package com.ignitgroup.todoapp.tests

import com.ignitgroup.todoapp.testing.TodoAppTest
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

@HiltAndroidTest
class AddTaskTest : TodoAppTest() {

    @Test
    fun addTask_withTitleOnly_appearsInList() {
        taskList.tapAddTask()
        addEditTask
            .assertIsShown("New task")
            .enterTitle("Buy milk")
            .save()

        taskList
            .assertTaskShown("Buy milk")
            .assertTaskShows("Buy milk", "Medium")
            .assertProgress("0 of 1 completed")
    }

    @Test
    fun addTask_withDescription_showsDescriptionInList() {
        taskList.tapAddTask()
        addEditTask
            .enterTitle("Buy milk")
            .enterDescription("Two liters, semi-skimmed")
            .save()

        taskList.assertTaskShows("Buy milk", "Two liters, semi-skimmed")
    }

    @Test
    fun addTask_withHighPriority_showsHighPriorityTag() {
        taskList.tapAddTask()
        addEditTask
            .enterTitle("Pay rent")
            .selectPriority("High")
            .save()

        taskList.assertTaskShows("Pay rent", "High")
    }

    @Test
    fun addTask_withDueDateToday_showsTodayTag() {
        taskList.tapAddTask()
        addEditTask
            .enterTitle("Call the bank")
            .pickDueDateToday()
            .assertDueDate("Today")
            .save()

        taskList.assertTaskShows("Call the bank", "Today")
    }

    @Test
    fun addTask_withEmptyTitle_showsErrorAndStaysOnForm() {
        taskList.tapAddTask()
        addEditTask
            .enterDescription("No title here")
            .save()
            .assertTitleError()
            .assertIsShown("New task")
    }

    @Test
    fun addTask_withBlankTitle_showsError() {
        taskList.tapAddTask()
        addEditTask
            .enterTitle("     ")
            .save()
            .assertTitleError()
    }

    @Test
    fun addTask_titleIsTrimmed() {
        taskList.tapAddTask()
        addEditTask
            .enterTitle("   Water the plants   ")
            .save()

        taskList.assertTaskShown("Water the plants")
    }

    @Test
    fun addTask_cancel_discardsTask() {
        taskList.tapAddTask()
        addEditTask
            .enterTitle("Never saved")
            .cancel()

        taskList
            .assertEmptyState()
            .assertTaskNotShown("Never saved")
    }

    @Test
    fun addTask_twice_bothTasksShown() {
        taskList.tapAddTask()
        addEditTask.enterTitle("First").save()
        taskList.assertTaskShown("First").tapAddTask()
        addEditTask.enterTitle("Second").save()

        taskList
            .assertTaskShown("First")
            .assertTaskShown("Second")
            .assertProgress("0 of 2 completed")
    }
}
