package com.ignitgroup.todoapp.robot

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import com.ignitgroup.todoapp.robot.TaskListRobot.Companion.TIMEOUT

/** Actions and checks on the task detail screen. */
@OptIn(ExperimentalTestApi::class)
class TaskDetailRobot(private val rule: ComposeTestRule) {

    fun assertIsShown(title: String) = apply {
        rule.waitUntilExactlyOneExists(hasText("Task details"), TIMEOUT)
        rule.waitUntilExactlyOneExists(hasText(title), TIMEOUT)
    }

    fun assertShows(text: String) = apply {
        rule.waitUntilAtLeastOneExists(hasText(text), TIMEOUT)
    }

    fun assertStatus(status: String) = apply {
        rule.waitUntilExactlyOneExists(hasText(status), TIMEOUT)
    }

    fun markComplete() = apply {
        rule.waitAndClick(hasText("Mark as complete"))
    }

    fun markActive() = apply {
        rule.waitAndClick(hasText("Mark as active"))
    }

    fun tapEdit() = apply {
        rule.waitAndClick(hasContentDescription("Edit"))
    }

    fun tapDelete() = apply {
        rule.waitAndClick(hasContentDescription("Delete"))
        rule.waitUntilExactlyOneExists(hasText("Delete task?"), TIMEOUT)
    }

    fun confirmDelete() = apply {
        rule.waitAndClick(hasText("Delete"))
    }

    fun cancelDelete() = apply {
        rule.waitAndClick(hasText("Cancel"))
        rule.waitUntilDoesNotExist(hasText("Delete task?"), TIMEOUT)
    }

    fun goBack() = apply {
        rule.waitAndClick(hasContentDescription("Back"))
    }
}
