package com.ignitgroup.todoapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ignitgroup.todoapp.core.designsystem.theme.TodoTheme
import com.ignitgroup.todoapp.navigation.TodoNavHost
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must run before super.onCreate(): it swaps Theme.ToDoApp.Starting for the app theme.
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { !viewModel.isReady.value }

        enableEdgeToEdge()
        setContent {
            TodoTheme {
                TodoNavHost()
            }
        }
    }
}
