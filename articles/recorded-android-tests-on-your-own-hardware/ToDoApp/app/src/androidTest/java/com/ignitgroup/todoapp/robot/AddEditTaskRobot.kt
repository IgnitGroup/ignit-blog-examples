package com.ignitgroup.todoapp.robot

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.ignitgroup.todoapp.core.ui.TestTags
import com.ignitgroup.todoapp.robot.TaskListRobot.Companion.TIMEOUT

/** Actions and checks on the add / edit task form. */
@OptIn(ExperimentalTestApi::class)
class AddEditTaskRobot(private val rule: ComposeTestRule) {

    fun assertIsShown(screenTitle: String) = apply {
        rule.waitUntilExactlyOneExists(hasTestTag(TestTags.SAVE_TASK_BUTTON), TIMEOUT)
        rule.waitUntilAtLeastOneExists(hasText(screenTitle), TIMEOUT)
    }

    fun enterTitle(title: String) = apply {
        rule.waitUntilExactlyOneExists(hasTestTag(TestTags.TITLE_FIELD), TIMEOUT)
        rule.onNodeWithTag(TestTags.TITLE_FIELD).performTextInput(title)
    }

    /** Replaces the title; on the edit screen this waits for the stored task to load first. */
    fun replaceTitle(title: String) = apply {
        rule.waitUntilExactlyOneExists(hasTestTag(TestTags.TITLE_FIELD), TIMEOUT)
        rule.onNodeWithTag(TestTags.TITLE_FIELD).performTextReplacement(title)
    }

    fun enterDescription(description: String) = apply {
        rule.waitUntilExactlyOneExists(hasTestTag(TestTags.DESCRIPTION_FIELD), TIMEOUT)
        rule.onNodeWithTag(TestTags.DESCRIPTION_FIELD).performTextInput(description)
    }

    /** [label] is "Low", "Medium" or "High". */
    fun selectPriority(label: String) = apply {
        rule.waitScrollToAndClick(hasText(label))
    }

    /**
     * Picks today in the date picker; today is always in the month the picker opens on.
     * Material3 exposes each day cell only through its description (the day number has no
     * semantics), and today's description starts with "Today".
     */
    fun pickDueDateToday() = apply {
        rule.waitScrollToAndClick(hasTestTag(TestTags.DUE_DATE_FIELD))
        rule.waitAndClick(hasText("Today", substring = true) and hasClickAction())
        rule.waitAndClick(hasText("OK"))
    }

    fun removeDueDate() = apply {
        rule.waitScrollToAndClick(hasContentDescription("Remove due date"))
    }

    fun assertDueDate(label: String) = apply {
        rule.waitUntilExactlyOneExists(hasText(label), TIMEOUT)
    }

    fun assertTitleError() = apply {
        rule.waitUntilExactlyOneExists(hasText("Title is required"), TIMEOUT)
    }

    fun save() = apply {
        rule.waitAndClick(hasTestTag(TestTags.SAVE_TASK_BUTTON))
    }

    fun cancel() = apply {
        rule.waitAndClick(hasContentDescription("Cancel"))
    }
}
