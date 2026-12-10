package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.network.SheetTaskDto

@Entity(tableName = "tasks")
data class TaskEntity(
  @PrimaryKey val id: String,
  val title: String,
  val notes: String = "",
  val triggerAtMillis: Long,
  val isCompleted: Boolean = false,
  val isSynced: Boolean = false,
  val pendingDelete: Boolean = false,
  val updatedAtMillis: Long = System.currentTimeMillis(),
  val alarmRequestCode: Int = id.hashCode(),
) {
  fun toSheetDto(): SheetTaskDto =
    SheetTaskDto(
      id = id,
      title = title,
      notes = notes,
      triggerAtMillis = triggerAtMillis,
      isCompleted = isCompleted,
      updatedAtMillis = updatedAtMillis,
    )

  companion object {
    fun fromSheetDto(dto: SheetTaskDto): TaskEntity =
      TaskEntity(
        id = dto.id,
        title = dto.title,
        notes = dto.notes,
        triggerAtMillis = dto.triggerAtMillis,
        isCompleted = dto.isCompleted,
        isSynced = true,
        pendingDelete = false,
        updatedAtMillis = dto.updatedAtMillis,
        alarmRequestCode = dto.id.hashCode(),
      )
  }
}
