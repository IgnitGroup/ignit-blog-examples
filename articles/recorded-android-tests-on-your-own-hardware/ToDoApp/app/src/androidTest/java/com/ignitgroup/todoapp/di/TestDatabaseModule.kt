package com.ignitgroup.todoapp.di

import android.content.Context
import androidx.room.Room
import com.ignitgroup.todoapp.data.local.TaskDao
import com.ignitgroup.todoapp.data.local.TodoDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.time.Clock
import javax.inject.Singleton

/** Replaces [DatabaseModule] in every instrumented test: an empty in-memory database per test. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TodoDatabase =
        Room.inMemoryDatabaseBuilder(context, TodoDatabase::class.java).build()

    @Provides
    fun provideTaskDao(database: TodoDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
