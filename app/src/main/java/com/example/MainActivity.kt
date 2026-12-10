package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.VoiceSpeaker
import com.example.data.TaskEntity
import com.example.ui.AddTaskSheet
import com.example.ui.SheetSyncDialog
import com.example.ui.SmaranScreen
import com.example.ui.TaskViewModel
import com.example.ui.theme.SmaranTheme

class MainActivity : ComponentActivity() {

  private val viewModel: TaskViewModel by viewModels {
    val container = (application as SmaranApp).container
    TaskViewModel.Factory(
      appContext = applicationContext,
      repository = container.taskRepository,
      alarmScheduler = container.alarmScheduler,
    )
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      SmaranTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val lifecycleOwner = LocalLifecycleOwner.current

        var showAddSheet by remember { mutableStateOf(false) }
        var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
        var showSheetDialog by remember { mutableStateOf(false) }

        val voiceSpeaker = remember { VoiceSpeaker(applicationContext) }
        DisposableEffect(Unit) { onDispose { voiceSpeaker.shutdown() } }

        // Refresh Notification and Exact Alarm permissions whenever returning to foreground.
        DisposableEffect(lifecycleOwner) {
          val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
              viewModel.refreshPermissions()
            }
          }
          lifecycleOwner.lifecycle.addObserver(observer)
          onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        // Runtime permission launcher for POST_NOTIFICATIONS (Android 13+).
        val notificationPermissionLauncher =
          rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
          ) { granted ->
            viewModel.refreshPermissions()
            if (granted) {
              viewModel.showMessage("Notification permission granted")
            } else {
              viewModel.showMessage("Notifications denied — alarm cards won't appear")
            }
          }

        // Settings launcher for SCHEDULE_EXACT_ALARM (Android 12+).
        val exactAlarmSettingsLauncher =
          rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
          ) {
            viewModel.refreshPermissions()
          }

        SmaranScreen(
          uiState = uiState,
          onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          },
          onRequestExactAlarmPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
              val intent =
                Intent(
                  Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                  Uri.parse("package:$packageName"),
                )
              exactAlarmSettingsLauncher.launch(intent)
            }
          },
          onSelectFilter = viewModel::setFilter,
          onAddClick = {
            editingTask = null
            showAddSheet = true
          },
          onEditTask = { task ->
            editingTask = task
            showAddSheet = true
          },
          onToggleComplete = viewModel::toggleTaskCompletion,
          onDeleteTask = viewModel::deleteTask,
          onSpeakPreview = { taskTitle ->
            voiceSpeaker.speakTask(taskTitle) { status -> viewModel.showMessage(status) }
          },
          onOpenSheetSettings = { showSheetDialog = true },
          onSyncNow = viewModel::triggerManualSync,
          onDismissBanner = viewModel::clearBannerMessage,
        )

        if (showAddSheet) {
          AddTaskSheet(
            editingTask = editingTask,
            onDismiss = {
              showAddSheet = false
              editingTask = null
            },
            onSave = { existingId, title, notes, triggerAtMillis ->
              viewModel.saveTask(existingId, title, notes, triggerAtMillis)
              showAddSheet = false
              editingTask = null
            },
          )
        }

        if (showSheetDialog) {
          SheetSyncDialog(
            settings = uiState.syncSettings,
            onDismiss = { showSheetDialog = false },
            onSaveAndSync = { url, autoSync ->
              viewModel.saveSheetSettingsAndSync(url, autoSync)
              showSheetDialog = false
            },
            onCopiedMessage = viewModel::showMessage,
          )
        }
      }
    }
  }
}
