package com.ignitgroup.todoapp.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ignitgroup.todoapp.domain.model.Priority
import com.ignitgroup.todoapp.domain.model.Task
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean,
    val priority: String,
    @ColumnInfo(name = "due_date_epoch_day") val dueDateEpochDay: Long?,
    @ColumnInfo(name = "created_at_epoch_millis") val createdAtEpochMillis: Long,
)

fun TaskEntity.toDomain() = Task(
    id = id,
    title = title,
    description = description,
    isCompleted = isCompleted,
    priority = Priority.entries.firstOrNull { it.name == priority } ?: Priority.MEDIUM,
    dueDate = dueDateEpochDay?.let(LocalDate::ofEpochDay),
    createdAt = Instant.ofEpochMilli(createdAtEpochMillis),
)

fun Task.toEntity() = TaskEntity(
    id = id,
    title = title,
    description = description,
    isCompleted = isCompleted,
    priority = priority.name,
    dueDateEpochDay = dueDate?.toEpochDay(),
    createdAtEpochMillis = createdAt.toEpochMilli(),
)
