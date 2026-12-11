package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarm.AlarmScheduler
import com.example.alarm.ScheduleResult
import com.example.data.SyncOutcome
import com.example.data.SyncSettings
import com.example.data.TaskEntity
import com.example.data.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskFilter {
  ALL,
  UPCOMING,
  COMPLETED,
}

data class PermissionState(
  val hasNotificationPermission: Boolean = true,
  val canScheduleExactAlarms: Boolean = true,
)

data class TaskUiState(
  val tasks: List<TaskEntity> = emptyList(),
  val syncSettings: SyncSettings = SyncSettings(),
  val isSettingsLoaded: Boolean = false,
  val permissions: PermissionState = PermissionState(),
  val selectedFilter: TaskFilter = TaskFilter.ALL,
  val isSyncing: Boolean = false,
  val statusBannerMessage: String? = null,
) {
  val filteredTasks: List<TaskEntity>
    get() =
      when (selectedFilter) {
        TaskFilter.ALL -> tasks
        TaskFilter.UPCOMING -> tasks.filter { !it.isCompleted }
        TaskFilter.COMPLETED -> tasks.filter { it.isCompleted }
      }

  val nextUpcomingTask: TaskEntity?
    get() {
      val now = System.currentTimeMillis()
      return tasks.firstOrNull { !it.isCompleted && it.triggerAtMillis > now }
    }
}

class TaskViewModel(
  private val appContext: Context,
  private val repository: TaskRepository,
  private val alarmScheduler: AlarmScheduler,
) : ViewModel() {

  private val permissionFlow = MutableStateFlow(readPermissionState())
  private val filterFlow = MutableStateFlow(TaskFilter.ALL)
  private val isSyncingFlow = MutableStateFlow(false)
  private val bannerMessageFlow = MutableStateFlow<String?>(null)

  val uiState: StateFlow<TaskUiState> =
    combine(
        repository.tasksFlow,
        repository.settingsFlow,
        permissionFlow,
        filterFlow,
        isSyncingFlow,
        bannerMessageFlow,
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        TaskUiState(
          tasks = values[0] as List<TaskEntity>,
          syncSettings = values[1] as SyncSettings,
          isSettingsLoaded = true,
          permissions = values[2] as PermissionState,
          selectedFilter = values[3] as TaskFilter,
          isSyncing = values[4] as Boolean,
          statusBannerMessage = values[5] as String?,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TaskUiState(permissions = readPermissionState()),
      )

  fun refreshPermissions() {
    val updated = readPermissionState()
    permissionFlow.value = updated
    if (updated.canScheduleExactAlarms) {
      viewModelScope.launch { repository.rescheduleAllUpcoming() }
    }
  }

  fun setFilter(filter: TaskFilter) {
    filterFlow.value = filter
  }

  fun clearBannerMessage() {
    bannerMessageFlow.value = null
  }

  fun showMessage(message: String) {
    bannerMessageFlow.value = message
  }

  fun saveTask(
    existingId: String?,
    title: String,
    notes: String,
    triggerAtMillis: Long,
  ) {
    if (title.isBlank()) {
      bannerMessageFlow.value = "Please enter a task name."
      return
    }
    viewModelScope.launch {
      when (
        repository.saveTask(
          existingId = existingId,
          title = title,
          notes = notes,
          triggerAtMillis = triggerAtMillis,
        )
      ) {
        ScheduleResult.Scheduled ->
          bannerMessageFlow.value = "Exact voice alarm scheduled for \"$title\""
        ScheduleResult.ExactAlarmPermissionRequired ->
          bannerMessageFlow.value =
            "Task saved. Grant Exact Alarm permission to trigger voice alerts on time."
        ScheduleResult.SkippedPastOrCompleted ->
          bannerMessageFlow.value = "Task saved (time is in the past; alarm not scheduled)."
        is ScheduleResult.Failed ->
          bannerMessageFlow.value = "Task saved, but alarm scheduling encountered an issue."
      }
    }
  }

  fun toggleTaskCompletion(task: TaskEntity) {
    viewModelScope.launch { repository.toggleTaskCompletion(task) }
  }

  fun deleteTask(task: TaskEntity) {
    viewModelScope.launch {
      repository.deleteTask(task)
      bannerMessageFlow.value = "Removed \"${task.title}\""
    }
  }

  fun saveUserName(name: String) {
    val clean = name.trim()
    if (clean.isBlank()) return
    viewModelScope.launch { repository.saveUserName(clean) }
  }

  fun saveSheetSettingsAndSync(webAppUrl: String, autoSyncEnabled: Boolean) {
    viewModelScope.launch {
      repository.saveSheetWebAppUrl(webAppUrl)
      repository.setAutoSyncEnabled(autoSyncEnabled)
      if (webAppUrl.isNotBlank()) {
        triggerManualSync()
      } else {
        bannerMessageFlow.value = "Google Sheet URL cleared (local mode active)."
      }
    }
  }

  fun setLanguage(language: com.example.data.AppLanguage) {
    viewModelScope.launch { repository.setLanguage(language) }
  }

  fun toggleLanguage() {
    val next =
      when (uiState.value.syncSettings.language) {
        com.example.data.AppLanguage.MARATHI -> com.example.data.AppLanguage.HINDI
        com.example.data.AppLanguage.HINDI -> com.example.data.AppLanguage.ENGLISH
        com.example.data.AppLanguage.ENGLISH -> com.example.data.AppLanguage.MARATHI
      }
    viewModelScope.launch { repository.setLanguage(next) }
  }

  fun setVoicePreference(
    gender: com.example.data.VoiceGender,
    preferredVoiceName: String = "",
  ) {
    viewModelScope.launch { repository.setVoicePreference(gender, preferredVoiceName) }
  }

  fun setThemeMode(themeMode: com.example.data.AppThemeMode) {
    viewModelScope.launch { repository.setThemeMode(themeMode) }
  }

  fun toggleThemeMode(isCurrentlyDark: Boolean) {
    val nextMode =
      if (isCurrentlyDark) com.example.data.AppThemeMode.LIGHT
      else com.example.data.AppThemeMode.DARK
    viewModelScope.launch { repository.setThemeMode(nextMode) }
  }

  fun triggerManualSync() {
    if (isSyncingFlow.value) return
    viewModelScope.launch {
      isSyncingFlow.value = true
      try {
        when (val outcome = repository.syncWithGoogleSheet()) {
          is SyncOutcome.Success ->
            bannerMessageFlow.value =
              "Synced ${outcome.fetchedCount} tasks (${outcome.uploadedCount} uploaded)"
          SyncOutcome.NotConfigured ->
            bannerMessageFlow.value = "Add your Google Apps Script URL to sync with Sheets"
          is SyncOutcome.RetryableError ->
            bannerMessageFlow.value = "Sync deferred: ${outcome.message}"
          is SyncOutcome.PermanentError ->
            bannerMessageFlow.value = "Invalid Sheet URL: ${outcome.message}"
        }
      } finally {
        isSyncingFlow.value = false
      }
    }
  }

  private fun readPermissionState(): PermissionState {
    val hasNotifications =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
          appContext,
          Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    return PermissionState(
      hasNotificationPermission = hasNotifications,
      canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms(),
    )
  }

  class Factory(
    private val appContext: Context,
    private val repository: TaskRepository,
    private val alarmScheduler: AlarmScheduler,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return TaskViewModel(appContext, repository, alarmScheduler) as T
    }
  }
}
