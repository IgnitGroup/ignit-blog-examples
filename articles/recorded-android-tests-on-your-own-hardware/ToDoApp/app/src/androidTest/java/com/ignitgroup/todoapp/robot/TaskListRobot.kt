package com.ignitgroup.todoapp.robot

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.ignitgroup.todoapp.core.ui.TestTags
import org.junit.Assert.assertEquals

/**
 * Actions and checks on the task list screen. Every action and check first waits for its
 * target to appear (Room/Flow updates and screen loading are asynchronous); nothing sleeps.
 */
@OptIn(ExperimentalTestApi::class)
class TaskListRobot(private val rule: ComposeTestRule) {

    private fun taskItem(title: String): SemanticsMatcher =
        hasTestTag(TestTags.TASK_ITEM) and hasAnyDescendant(hasText(title))

    private fun checkbox(title: String): SemanticsMatcher =
        hasContentDescription(title) and isToggleable()

    fun assertIsShown() = apply {
        rule.waitUntilExactlyOneExists(hasTestTag(TestTags.ADD_TASK_BUTTON), TIMEOUT)
    }

    fun assertEmptyState(title: String = "No tasks yet") = apply {
        rule.waitUntilExactlyOneExists(hasText(title), TIMEOUT)
    }

    fun assertProgress(text: String) = apply {
        rule.waitUntilExactlyOneExists(hasText(text), TIMEOUT)
    }

    fun tapAddTask() = apply {
        rule.waitAndClick(hasTestTag(TestTags.ADD_TASK_BUTTON))
    }

    fun assertTaskShown(title: String) = apply {
        rule.waitUntilExactlyOneExists(taskItem(title), TIMEOUT)
    }

    fun assertTaskNotShown(title: String) = apply {
        rule.waitUntilDoesNotExist(taskItem(title), TIMEOUT)
    }

    /** Checks that [text] (a tag, description, etc.) is shown inside the row of task [title]. */
    fun assertTaskShows(title: String, text: String) = apply {
        rule.waitUntilExactlyOneExists(hasTestTag(TestTags.TASK_ITEM) and hasAnyDescendant(hasText(title)) and hasAnyDescendant(hasText(text)), TIMEOUT)
    }

    fun openTask(title: String) = apply {
        // The list only exists once the screen has loaded; the row may be off screen.
        rule.waitUntilExactlyOneExists(hasTestTag(TestTags.TASK_LIST), TIMEOUT)
        rule.onNodeWithTag(TestTags.TASK_LIST).performScrollToNode(taskItem(title))
        rule.waitAndClick(taskItem(title))
    }

    fun toggleTask(title: String) = apply {
        rule.waitAndClick(checkbox(title))
    }

    fun assertTaskCompleted(title: String, completed: Boolean = true) = apply {
        rule.waitUntilExactlyOneExists(checkbox(title) and if (completed) isOn() else isOff(), TIMEOUT)
    }

    fun swipeToDelete(title: String) = apply {
        rule.waitUntilExactlyOneExists(taskItem(title), TIMEOUT)
        rule.onNode(taskItem(title)).performTouchInput { swipeLeft() }
    }

    fun selectFilter(label: String) = apply {
        // Chip labels include a count, e.g. "Active · 2".
        rule.waitAndClick(hasText("$label ·", substring = true))
    }

    fun assertSnackbar(text: String) = apply {
        rule.waitUntilExactlyOneExists(hasText(text), TIMEOUT)
    }

    fun tapUndo() = apply {
        rule.waitAndClick(hasText("Undo"))
    }

    fun clearCompleted(confirm: Boolean) = apply {
        rule.waitAndClick(hasContentDescription("More options"))
        rule.waitAndClick(hasText("Clear completed"))
        rule.waitUntilExactlyOneExists(hasText("Clear completed tasks?"), TIMEOUT)
        rule.waitAndClick(hasText(if (confirm) "Clear" else "Cancel"))
    }

    /** Checks the vertical order of the given tasks on screen. */
    fun assertOrder(vararg titles: String) = apply {
        titles.forEach { assertTaskShown(it) }
        val tops = titles.map { rule.onNode(taskItem(it)).getUnclippedBoundsInRoot().top }
        assertEquals("Tasks are not in the expected order", tops.sorted(), tops)
    }

    companion object {
        const val TIMEOUT = 5_000L
    }
}

/** Waits until exactly one node matches [matcher], then clicks it. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeTestRule.waitAndClick(matcher: SemanticsMatcher) {
    waitUntilExactlyOneExists(matcher, TaskListRobot.TIMEOUT)
    onNode(matcher).performClick()
}

/**
 * Like [waitAndClick] for nodes inside a scrolling container, such as the task form. On short
 * screens the keyboard hides the lower part of the form, and a click on a node outside the
 * visible area does nothing, so this scrolls the node into view first.
 */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeTestRule.waitScrollToAndClick(matcher: SemanticsMatcher) {
    waitUntilExactlyOneExists(matcher, TaskListRobot.TIMEOUT)
    onNode(matcher).performScrollTo().performClick()
}
