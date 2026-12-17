package com.ignitgroup.todoapp.testing

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.ignitgroup.todoapp.MainActivity
import com.ignitgroup.todoapp.domain.model.Priority
import com.ignitgroup.todoapp.domain.model.Task
import com.ignitgroup.todoapp.domain.repository.TaskRepository
import com.ignitgroup.todoapp.robot.AddEditTaskRobot
import com.ignitgroup.todoapp.robot.TaskDetailRobot
import com.ignitgroup.todoapp.robot.TaskListRobot
import dagger.hilt.android.testing.HiltAndroidRule
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/**
 * Base class for end-to-end UI tests. Each test launches [MainActivity] against its own empty
 * in-memory database (see TestDatabaseModule). Subclasses must be annotated with
 * `@HiltAndroidTest`.
 */
abstract class TodoAppTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var repository: TaskRepository

    protected val taskList by lazy { TaskListRobot(composeRule) }
    protected val addEditTask by lazy { AddEditTaskRobot(composeRule) }
    protected val taskDetail by lazy { TaskDetailRobot(composeRule) }

    @Before
    fun injectDependencies() {
        hiltRule.inject()
    }

    /** Inserts tasks straight into the database; the running UI picks them up through its Flows. */
    protected fun givenTasks(vararg tasks: Task) = runBlocking {
        tasks.forEach { repository.saveTask(it) }
    }

    protected fun task(
        title: String,
        description: String = "",
        priority: Priority = Priority.MEDIUM,
        dueDate: LocalDate? = null,
        isCompleted: Boolean = false,
        createdAt: Instant = Instant.now(),
    ) = Task(
        title = title,
        description = description,
        priority = priority,
        dueDate = dueDate,
        isCompleted = isCompleted,
        createdAt = createdAt,
    )
}
