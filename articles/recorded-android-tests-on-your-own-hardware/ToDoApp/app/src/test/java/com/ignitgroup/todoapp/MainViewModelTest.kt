package com.ignitgroup.todoapp

import com.ignitgroup.todoapp.domain.usecase.ObserveTasksUseCase
import com.ignitgroup.todoapp.testing.FakeTaskRepository
import com.ignitgroup.todoapp.testing.MainDispatcherRule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MainViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `ready once the first tasks are loaded`() {
        val viewModel = MainViewModel(ObserveTasksUseCase(FakeTaskRepository()))

        assertTrue(viewModel.isReady.value)
    }

    @Test
    fun `ready even when the first load fails`() {
        val failing = FakeTaskRepository(observeError = IllegalStateException("database corrupt"))

        val viewModel = MainViewModel(ObserveTasksUseCase(failing))

        assertTrue(viewModel.isReady.value)
    }
}
