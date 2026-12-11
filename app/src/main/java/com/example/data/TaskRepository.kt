package com.example.data

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.alarm.AlarmScheduler
import com.example.alarm.ScheduleResult
import com.example.network.GoogleSheetApi
import com.example.worker.SyncWorker
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow

sealed interface SyncOutcome {
  data class Success(val uploadedCount: Int, val fetchedCount: Int) : SyncOutcome

  data object NotConfigured : SyncOutcome

  data class RetryableError(val message: String) : SyncOutcome

  data class PermanentError(val message: String) : SyncOutcome
}

class TaskRepository(
  private val context: Context,
  private val taskDao: TaskDao,
  private val settingsPreferences: SettingsPreferences,
  private val googleSheetApi: GoogleSheetApi,
  private val alarmScheduler: AlarmScheduler,
) {
  val tasksFlow: Flow<List<TaskEntity>> = taskDao.observeActiveTasks()
  val settingsFlow: Flow<SyncSettings> = settingsPreferences.settingsFlow

  suspend fun saveTask(
    existingId: String? = null,
    title: String,
    notes: String,
    triggerAtMillis: Long,
  ): ScheduleResult {
    val cleanTitle = title.trim()
    val cleanNotes = notes.trim()
    val now = System.currentTimeMillis()
    val id = existingId ?: UUID.randomUUID().toString()
    val existing = existingId?.let { taskDao.getTaskById(it) }

    val entity =
      TaskEntity(
        id = id,
        title = cleanTitle,
        notes = cleanNotes,
        triggerAtMillis = triggerAtMillis,
        isCompleted = false,
        isSynced = false,
        pendingDelete = false,
        updatedAtMillis = now,
        alarmRequestCode = existing?.alarmRequestCode ?: id.hashCode(),
      )

    taskDao.upsert(entity)
    val scheduleResult = alarmScheduler.schedule(entity)
    enqueueImmediateSyncIfConfigured()
    return scheduleResult
  }

  suspend fun toggleTaskCompletion(task: TaskEntity): ScheduleResult {
    val updated =
      task.copy(
        isCompleted = !task.isCompleted,
        isSynced = false,
        updatedAtMillis = System.currentTimeMillis(),
      )
    taskDao.upsert(updated)
    val scheduleResult =
      if (updated.isCompleted) {
        alarmScheduler.cancel(updated.id, updated.alarmRequestCode)
        ScheduleResult.SkippedPastOrCompleted
      } else {
        alarmScheduler.schedule(updated)
      }
    enqueueImmediateSyncIfConfigured()
    return scheduleResult
  }

  suspend fun deleteTask(task: TaskEntity) {
    alarmScheduler.cancel(task.id, task.alarmRequestCode)
    val settings = settingsPreferences.getCurrentSettings()
    if (settings.sheetWebAppUrl.isNotBlank() && task.isSynced) {
      taskDao.upsert(
        task.copy(
          pendingDelete = true,
          isSynced = false,
          updatedAtMillis = System.currentTimeMillis(),
        )
      )
      enqueueImmediateSyncIfConfigured()
    } else {
      taskDao.hardDeleteById(task.id)
    }
  }

  suspend fun rescheduleAllUpcoming(): Int {
    val upcoming = taskDao.getUpcomingAlarms(System.currentTimeMillis())
    return alarmScheduler.rescheduleAll(upcoming)
  }

  suspend fun saveUserName(name: String) {
    settingsPreferences.saveUserName(name)
  }

  suspend fun saveSheetWebAppUrl(url: String) {
    settingsPreferences.saveSheetWebAppUrl(url)
  }

  suspend fun setLanguage(language: AppLanguage) {
    settingsPreferences.setLanguage(language)
  }

  suspend fun setVoicePreference(gender: VoiceGender, preferredVoiceName: String = "") {
    settingsPreferences.setVoicePreference(gender, preferredVoiceName)
  }

  suspend fun setThemeMode(themeMode: AppThemeMode) {
    settingsPreferences.setThemeMode(themeMode)
  }

  suspend fun setAutoSyncEnabled(enabled: Boolean) {
    settingsPreferences.setAutoSyncEnabled(enabled)
    if (enabled) {
      schedulePeriodicSync()
    } else {
      WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_SYNC_WORK_NAME)
    }
  }

  fun schedulePeriodicSync() {
    val constraints =
      Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    val request =
      PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
        .setConstraints(constraints)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
        .build()
    WorkManager.getInstance(context)
      .enqueueUniquePeriodicWork(
        PERIODIC_SYNC_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
  }

  fun enqueueImmediateSync() {
    val constraints =
      Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    val request =
      OneTimeWorkRequestBuilder<SyncWorker>()
        .setConstraints(constraints)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
        .build()
    WorkManager.getInstance(context)
      .enqueueUniqueWork(IMMEDIATE_SYNC_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
  }

  private suspend fun enqueueImmediateSyncIfConfigured() {
    val settings = settingsPreferences.getCurrentSettings()
    if (settings.sheetWebAppUrl.isNotBlank() && settings.autoSyncEnabled) {
      enqueueImmediateSync()
    }
  }

  suspend fun syncWithGoogleSheet(): SyncOutcome {
    val settings = settingsPreferences.getCurrentSettings()
    val url = settings.sheetWebAppUrl.trim()
    if (url.isBlank()) {
      settingsPreferences.saveSyncResult(
        System.currentTimeMillis(),
        "Local mode — link a Google Sheet URL to sync",
      )
      return SyncOutcome.NotConfigured
    }

    var uploadedCount = 0
    try {
      // 1. Push local pending uploads and deletions via doPost
      val pending = taskDao.getPendingSyncTasks()
      for (task in pending) {
        if (task.pendingDelete) {
          val deleteResult = googleSheetApi.deleteTask(url, task.toSheetDto())
          if (deleteResult.isSuccess) {
            taskDao.hardDeleteById(task.id)
            uploadedCount++
          } else {
            throw deleteResult.exceptionOrNull() ?: IOException("Failed to delete remote row")
          }
        } else {
          val uploadResult = googleSheetApi.uploadTask(url, task.toSheetDto())
          if (uploadResult.isSuccess) {
            taskDao.upsert(task.copy(isSynced = true))
            uploadedCount++
          } else {
            throw uploadResult.exceptionOrNull() ?: IOException("Failed to upload task")
          }
        }
      }

      // 2. Pull remote tasks via doGet and merge cleanly
      val fetchResult = googleSheetApi.fetchTasks(url)
      val remoteTasks =
        fetchResult.getOrElse { throw it }

      val mergedEntities =
        remoteTasks.mapNotNull { dto ->
          val local = taskDao.getTaskById(dto.id)
          when {
            local == null -> TaskEntity.fromSheetDto(dto)
            local.pendingDelete -> null
            !local.isSynced && local.updatedAtMillis > dto.updatedAtMillis -> local
            else ->
              TaskEntity.fromSheetDto(dto).copy(alarmRequestCode = local.alarmRequestCode)
          }
        }

      if (mergedEntities.isNotEmpty()) {
        taskDao.upsertAll(mergedEntities)
      }

      // 3. Ensure all active future alarms are scheduled
      rescheduleAllUpcoming()

      val now = System.currentTimeMillis()
      val message =
        "Synced ${remoteTasks.size} sheet tasks" +
          if (uploadedCount > 0) " ($uploadedCount uploaded)" else ""
      settingsPreferences.saveSyncResult(now, message)
      return SyncOutcome.Success(uploadedCount = uploadedCount, fetchedCount = remoteTasks.size)
    } catch (io: IOException) {
      Log.w(TAG, "Network error during Google Sheet sync", io)
      val msg = "Network unavailable — will retry"
      settingsPreferences.saveSyncResult(System.currentTimeMillis(), msg)
      return SyncOutcome.RetryableError(io.message ?: msg)
    } catch (iae: IllegalArgumentException) {
      Log.e(TAG, "Invalid Google Sheet Web App URL", iae)
      val msg = iae.message ?: "Invalid Web App URL"
      settingsPreferences.saveSyncResult(System.currentTimeMillis(), msg)
      return SyncOutcome.PermanentError(msg)
    } catch (t: Throwable) {
      Log.e(TAG, "Unexpected error during Google Sheet sync", t)
      val msg = t.message ?: "Sync failed"
      settingsPreferences.saveSyncResult(System.currentTimeMillis(), msg)
      return SyncOutcome.RetryableError(msg)
    }
  }

  companion object {
    private const val TAG = "TaskRepository"
    private const val PERIODIC_SYNC_WORK_NAME = "smaran_periodic_sheet_sync"
    private const val IMMEDIATE_SYNC_WORK_NAME = "smaran_immediate_sheet_sync"
  }
}
