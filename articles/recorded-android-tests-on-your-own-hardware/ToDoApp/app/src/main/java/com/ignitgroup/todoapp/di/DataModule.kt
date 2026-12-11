package com.ignitgroup.todoapp.di

import android.content.Context
import androidx.room.Room
import com.ignitgroup.todoapp.data.local.TaskDao
import com.ignitgroup.todoapp.data.local.TodoDatabase
import com.ignitgroup.todoapp.data.repository.OfflineTaskRepository
import com.ignitgroup.todoapp.domain.repository.TaskRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TodoDatabase =
        Room.databaseBuilder(context, TodoDatabase::class.java, TodoDatabase.NAME).build()

    @Provides
    fun provideTaskDao(database: TodoDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTaskRepository(repository: OfflineTaskRepository): TaskRepository
}
