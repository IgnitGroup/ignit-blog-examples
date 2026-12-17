package com.ignitgroup.todoapp

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ignitgroup.todoapp.domain.usecase.ObserveTasksUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * Drives the splash screen: it stays visible until the database is open and the first
 * tasks are loaded, so the list never flashes an empty state. A slow first query (timeout)
 * or a failing one (caught) ends the splash anyway instead of blocking or crashing app start.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    observeTasks: ObserveTasksUseCase,
) : ViewModel() {

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    init {
        viewModelScope.launch {
            withTimeoutOrNull(SPLASH_TIMEOUT_MS) {
                observeTasks()
                    .catch { Log.w(TAG, "Initial task load failed; leaving the splash screen", it) }
                    .firstOrNull()
            }
            _isReady.value = true
        }
    }

    private companion object {
        const val SPLASH_TIMEOUT_MS = 2_000L
        const val TAG = "MainViewModel"
    }
}
