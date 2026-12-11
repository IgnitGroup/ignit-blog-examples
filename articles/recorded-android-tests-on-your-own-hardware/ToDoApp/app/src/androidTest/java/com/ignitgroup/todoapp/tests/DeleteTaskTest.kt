package com.ignitgroup.todoapp.tests

import com.ignitgroup.todoapp.testing.TodoAppTest
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

@HiltAndroidTest
class DeleteTaskTest : TodoAppTest() {

    @Test
    fun swipeLeft_deletesTaskAndOffersUndo() {
        givenTasks(task("Buy milk"))

        taskList
            .assertTaskShown("Buy milk")
            .swipeToDelete("Buy milk")
            .assertTaskNotShown("Buy milk")
            .assertSnackbar("Task \"Buy milk\" deleted")
    }

    @Test
    fun undo_afterSwipe_restoresTask() {
        givenTasks(task("Buy milk"))

        taskList
            .assertTaskShown("Buy milk")
            .swipeToDelete("Buy milk")
            .assertTaskNotShown("Buy milk")
            .tapUndo()
            .assertTaskShown("Buy milk")
    }

    @Test
    fun deleteFromDetail_afterConfirm_removesTask() {
        givenTasks(task("Buy milk"), task("Keep me"))

        taskList.openTask("Buy milk")
        taskDetail
            .tapDelete()
            .confirmDelete()

        taskList
            .assertIsShown()
            .assertTaskNotShown("Buy milk")
            .assertTaskShown("Keep me")
    }

    @Test
    fun deleteFromDetail_cancel_keepsTask() {
        givenTasks(task("Buy milk"))

        taskList.openTask("Buy milk")
        taskDetail
            .tapDelete()
            .cancelDelete()
            .assertIsShown("Buy milk")
    }

    @Test
    fun clearCompleted_afterConfirm_removesOnlyCompletedTasks() {
        givenTasks(task("Open task"), task("Done 1", isCompleted = true), task("Done 2", isCompleted = true))

        taskList
            .assertTaskShown("Done 1")
            .clearCompleted(confirm = true)
            .assertTaskNotShown("Done 1")
            .assertTaskNotShown("Done 2")
            .assertTaskShown("Open task")
            .assertSnackbar("2 completed tasks cleared")
    }

    @Test
    fun clearCompleted_cancel_keepsTasks() {
        givenTasks(task("Done task", isCompleted = true))

        taskList
            .assertTaskShown("Done task")
            .clearCompleted(confirm = false)
            .assertTaskShown("Done task")
    }
}
