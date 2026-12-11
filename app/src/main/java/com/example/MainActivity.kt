package com.example

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.TtsVoiceOption
import com.example.alarm.VoiceSpeaker
import com.example.alarm.VoiceTaskParser
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.TaskEntity
import com.example.ui.AddTaskSheet
import com.example.ui.AppStrings
import com.example.ui.DeveloperContactScreen
import com.example.ui.EditUserNameDialog
import com.example.ui.PreferencesDialog
import com.example.ui.SheetSyncDialog
import com.example.ui.SmaranScreen
import com.example.ui.SplashIntroScreen
import com.example.ui.TaskViewModel
import com.example.ui.UserNameOnboardingScreen
import com.example.ui.VoiceSettingsDialog
import com.example.ui.theme.SmaranTheme

private enum class EntryStage {
  SPLASH,
  ONBOARDING_NAME,
  HOME,
  CONTACT,
}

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
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val systemInDark = isSystemInDarkTheme()
      val useDarkTheme =
        when (uiState.syncSettings.themeMode) {
          AppThemeMode.SYSTEM -> systemInDark
          AppThemeMode.LIGHT -> false
          AppThemeMode.DARK -> true
        }

      SmaranTheme(darkTheme = useDarkTheme) {
        val lifecycleOwner = LocalLifecycleOwner.current

        var showSplash by rememberSaveable { mutableStateOf(true) }
        var showContactPage by rememberSaveable { mutableStateOf(false) }
        var showAddSheet by remember { mutableStateOf(false) }
        var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
        var prefilledTitle by remember { mutableStateOf("") }
        var prefilledTriggerAtMillis by remember { mutableStateOf<Long?>(null) }
        var showSheetDialog by remember { mutableStateOf(false) }
        var showEditNameDialog by remember { mutableStateOf(false) }
        var showVoiceDialog by remember { mutableStateOf(false) }
        var showPreferencesDialog by remember { mutableStateOf(false) }
        var installedVoices by remember { mutableStateOf<List<TtsVoiceOption>>(emptyList()) }

        val voiceSpeaker = remember { VoiceSpeaker(applicationContext) }
        DisposableEffect(Unit) { onDispose { voiceSpeaker.shutdown() } }

        LaunchedEffect(showVoiceDialog) {
          if (showVoiceDialog) {
            voiceSpeaker.fetchInstalledVoices { voices -> installedVoices = voices }
          }
        }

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

        // Quick voice-to-text task creation launcher from Home screen.
        val quickVoiceTaskLauncher =
          rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
          ) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
              val spoken =
                result.data
                  ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                  ?.firstOrNull()
                  ?.trim()
                  .orEmpty()
              if (spoken.isNotEmpty()) {
                val parsed = VoiceTaskParser.parseSpokenTask(spoken)
                editingTask = null
                prefilledTitle = parsed.title
                prefilledTriggerAtMillis = parsed.triggerAtMillis
                showAddSheet = true
                if (parsed.triggerAtMillis != null) {
                  val strings = AppStrings.forLanguage(uiState.syncSettings.language)
                  viewModel.showMessage(strings.speakTimeDetectedBanner)
                }
              }
            }
          }

        val entryStage =
          when {
            showSplash || !uiState.isSettingsLoaded -> EntryStage.SPLASH
            uiState.syncSettings.userName.isBlank() -> EntryStage.ONBOARDING_NAME
            showContactPage -> EntryStage.CONTACT
            else -> EntryStage.HOME
          }

        AnimatedContent(
          targetState = entryStage,
          transitionSpec = {
            fadeIn(animationSpec = tween(420)) togetherWith fadeOut(animationSpec = tween(320))
          },
          label = "AppEntryFlow",
        ) { stage ->
          when (stage) {
            EntryStage.SPLASH -> {
              SplashIntroScreen(
                language = uiState.syncSettings.language,
                onFinished = { showSplash = false },
              )
            }

            EntryStage.ONBOARDING_NAME -> {
              UserNameOnboardingScreen(
                language = uiState.syncSettings.language,
                onSelectLanguage = viewModel::setLanguage,
                onSaveName = { enteredName -> viewModel.saveUserName(enteredName) },
              )
            }

            EntryStage.HOME -> {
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
                  prefilledTitle = ""
                  prefilledTriggerAtMillis = null
                  showAddSheet = true
                },
                onVoiceCreateClick = {
                  val strings = AppStrings.forLanguage(uiState.syncSettings.language)
                  val intent =
                    VoiceTaskParser.createSpeechIntent(
                      language = uiState.syncSettings.language,
                      prompt = strings.speakTitlePrompt,
                    )
                  try {
                    quickVoiceTaskLauncher.launch(intent)
                  } catch (_: ActivityNotFoundException) {
                    viewModel.showMessage(strings.voiceNotSupportedMsg)
                  } catch (_: SecurityException) {
                    viewModel.showMessage(strings.voiceNotSupportedMsg)
                  }
                },
                onEditTask = { task ->
                  editingTask = task
                  prefilledTitle = ""
                  prefilledTriggerAtMillis = null
                  showAddSheet = true
                },
                onToggleComplete = viewModel::toggleTaskCompletion,
                onDeleteTask = viewModel::deleteTask,
                onSpeakPreview = { taskTitle ->
                  voiceSpeaker.speakTask(
                    taskTitle = taskTitle,
                    userName = uiState.syncSettings.userName,
                    language = uiState.syncSettings.language,
                    voiceGender = uiState.syncSettings.voiceGender,
                    preferredVoiceName = uiState.syncSettings.preferredVoiceName,
                  ) { status -> viewModel.showMessage(status) }
                },
                onOpenSheetSettings = { showSheetDialog = true },
                onOpenVoiceSettings = { showVoiceDialog = true },
                onOpenPreferences = { showPreferencesDialog = true },
                onToggleTheme = { currentlyDark -> viewModel.toggleThemeMode(currentlyDark) },
                onEditUserName = { showEditNameDialog = true },
                onOpenContact = { showContactPage = true },
                onSyncNow = viewModel::triggerManualSync,
                onSelectLanguage = viewModel::setLanguage,
                onDismissBanner = viewModel::clearBannerMessage,
              )

              if (showAddSheet) {
                AddTaskSheet(
                  editingTask = editingTask,
                  userName = uiState.syncSettings.userName,
                  language = uiState.syncSettings.language,
                  voiceGender = uiState.syncSettings.voiceGender,
                  prefilledTitle = prefilledTitle,
                  prefilledTriggerAtMillis = prefilledTriggerAtMillis,
                  onVoiceMessage = viewModel::showMessage,
                  onDismiss = {
                    showAddSheet = false
                    editingTask = null
                    prefilledTitle = ""
                    prefilledTriggerAtMillis = null
                  },
                  onSave = { existingId, title, notes, triggerAtMillis ->
                    viewModel.saveTask(existingId, title, notes, triggerAtMillis)
                    showAddSheet = false
                    editingTask = null
                    prefilledTitle = ""
                    prefilledTriggerAtMillis = null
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

              if (showEditNameDialog) {
                EditUserNameDialog(
                  currentName = uiState.syncSettings.userName,
                  language = uiState.syncSettings.language,
                  onDismiss = { showEditNameDialog = false },
                  onSave = { updatedName ->
                    viewModel.saveUserName(updatedName)
                    showEditNameDialog = false
                  },
                )
              }

              if (showVoiceDialog) {
                VoiceSettingsDialog(
                  settings = uiState.syncSettings,
                  installedVoices = installedVoices,
                  onDismiss = { showVoiceDialog = false },
                  onPreview = { gender, preferredVoiceName ->
                    val sampleTask =
                      uiState.nextUpcomingTask?.title
                        ?: when (uiState.syncSettings.language) {
                          AppLanguage.MARATHI -> "औषध घेणे"
                          AppLanguage.HINDI -> "दवा लेना"
                          AppLanguage.ENGLISH -> "Morning Walk"
                        }
                    voiceSpeaker.speakTask(
                      taskTitle = sampleTask,
                      userName = uiState.syncSettings.userName,
                      language = uiState.syncSettings.language,
                      voiceGender = gender,
                      preferredVoiceName = preferredVoiceName,
                    )
                  },
                  onSave = { gender, preferredVoiceName ->
                    viewModel.setVoicePreference(gender, preferredVoiceName)
                    showVoiceDialog = false
                  },
                )
              }

              if (showPreferencesDialog) {
                PreferencesDialog(
                  settings = uiState.syncSettings,
                  onSelectThemeMode = viewModel::setThemeMode,
                  onSelectLanguage = viewModel::setLanguage,
                  onOpenVoiceSettings = { showVoiceDialog = true },
                  onEditUserName = { showEditNameDialog = true },
                  onOpenSheetSettings = { showSheetDialog = true },
                  onDismiss = { showPreferencesDialog = false },
                )
              }
            }

            EntryStage.CONTACT -> {
              DeveloperContactScreen(
                language = uiState.syncSettings.language,
                onBack = { showContactPage = false },
              )
            }
          }
        }
      }
    }
  }
}
