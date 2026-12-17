package com.ignitgroup.todoapp

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import dagger.hilt.android.testing.HiltTestApplication

/**
 * Runs instrumented tests with [HiltTestApplication] so each test gets a fresh Hilt component
 * (and with it a fresh in-memory database). Sharding (`-e numShards N -e shardIndex I`) and all
 * other AndroidJUnitRunner arguments work unchanged.
 */
class HiltTestRunner : AndroidJUnitRunner() {
    override fun newApplication(classLoader: ClassLoader?, className: String?, context: Context?): Application =
        super.newApplication(classLoader, HiltTestApplication::class.java.name, context)
}
