package com.ignitgroup.todoapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.ignitgroup.todoapp.feature.addedittask.AddEditTaskScreen
import com.ignitgroup.todoapp.feature.taskdetail.TaskDetailScreen
import com.ignitgroup.todoapp.feature.tasklist.TaskListScreen
import kotlinx.serialization.Serializable

@Serializable
data object TaskListDestination

@Serializable
data class TaskDetailDestination(val taskId: Long)

@Serializable
data object AddTaskDestination

@Serializable
data class EditTaskDestination(val taskId: Long)

@Composable
fun TodoNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = TaskListDestination,
        modifier = modifier,
    ) {
        composable<TaskListDestination> {
            TaskListScreen(
                onAddTask = { navController.navigate(AddTaskDestination) },
                onTaskClick = { taskId -> navController.navigate(TaskDetailDestination(taskId)) },
            )
        }
        // Screens pop their own destination type so a repeated back/close (e.g. a double tap,
        // or a callback that fires during a transition) can never pop the screen underneath.
        composable<TaskDetailDestination> { entry ->
            TaskDetailScreen(
                taskId = entry.toRoute<TaskDetailDestination>().taskId,
                onNavigateBack = { navController.popBackStack<TaskDetailDestination>(inclusive = true) },
                onEditTask = { taskId -> navController.navigate(EditTaskDestination(taskId)) },
            )
        }
        composable<AddTaskDestination> {
            AddEditTaskScreen(
                taskId = null,
                onNavigateBack = { navController.popBackStack<AddTaskDestination>(inclusive = true) },
            )
        }
        composable<EditTaskDestination> { entry ->
            AddEditTaskScreen(
                taskId = entry.toRoute<EditTaskDestination>().taskId,
                onNavigateBack = { navController.popBackStack<EditTaskDestination>(inclusive = true) },
            )
        }
    }
}
