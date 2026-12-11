package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.alarm.AnnouncementFormatter
import com.example.data.AppLanguage
import com.example.data.TaskEntity
import com.example.data.VoiceGender
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CoralAccentEnd
import com.example.ui.theme.CoralAccentStart
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.HeroEndDark
import com.example.ui.theme.HeroEndLight
import com.example.ui.theme.HeroMidDark
import com.example.ui.theme.HeroMidLight
import com.example.ui.theme.HeroStartDark
import com.example.ui.theme.HeroStartLight
import com.example.ui.theme.PeachSpark
import com.example.ui.theme.RubyPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DashboardTab {
  HOME,
  PROGRESS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmaranScreen(
  uiState: TaskUiState,
  onRequestNotificationPermission: () -> Unit,
  onRequestExactAlarmPermission: () -> Unit,
  onSelectFilter: (TaskFilter) -> Unit,
  onAddClick: () -> Unit,
  onVoiceCreateClick: () -> Unit,
  onEditTask: (TaskEntity) -> Unit,
  onToggleComplete: (TaskEntity) -> Unit,
  onDeleteTask: (TaskEntity) -> Unit,
  onSpeakPreview: (String) -> Unit,
  onOpenSheetSettings: () -> Unit,
  onOpenVoiceSettings: () -> Unit,
  onOpenPreferences: () -> Unit,
  onToggleTheme: (Boolean) -> Unit,
  onEditUserName: () -> Unit,
  onOpenContact: () -> Unit,
  onSyncNow: () -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onDismissBanner: () -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val strings = AppStrings.forLanguage(uiState.syncSettings.language)
  var activeTab by rememberSaveable { mutableStateOf(DashboardTab.HOME) }
  var selectedDayKey by rememberSaveable { mutableStateOf<Long?>(null) }
  var taskPendingDeletion by remember { mutableStateOf<TaskEntity?>(null) }
  var showLanguageDialog by remember { mutableStateOf(false) }

  LaunchedEffect(uiState.statusBannerMessage) {
    uiState.statusBannerMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      onDismissBanner()
    }
  }

  val isDarkScreen = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val bgColor = MaterialTheme.colorScheme.background

  Box(
    modifier = Modifier.fillMaxSize().background(bgColor)
  ) {
    Scaffold(
      containerColor = Color.Transparent,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        if (activeTab == DashboardTab.HOME) {
          TopAppBar(
            colors =
              TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
              ),
            title = {
              Column(
                modifier =
                  Modifier.clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onEditUserName)
                    .padding(vertical = 2.dp, horizontal = 2.dp)
                    .testTag("edit_user_name_chip"),
              ) {
                Text(
                  text = strings.greetingPrefix,
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Text(
                    text = uiState.syncSettings.userName.ifBlank { strings.appTitle },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = strings.editNameTitle,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                  )
                }
              }
            },
            actions = {
              IconButton(
                onClick = { onToggleTheme(isDarkScreen) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("theme_toggle_button"),
              ) {
                Icon(
                  imageVector =
                    if (isDarkScreen) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                  contentDescription = strings.themeToggleDesc,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }

              Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                modifier =
                  Modifier.clip(RoundedCornerShape(999.dp))
                    .clickable { showLanguageDialog = true }
                    .minimumInteractiveComponentSize()
                    .testTag("language_toggle_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = strings.chooseLanguageTitle,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = uiState.syncSettings.language.shortBadgeLabel(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }

              IconButton(
                onClick = onSyncNow,
                enabled = !uiState.isSyncing,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("sync_now_button"),
              ) {
                if (uiState.isSyncing) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(19.dp),
                    strokeWidth = 2.dp,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Rounded.Sync,
                    contentDescription = strings.syncNowDesc,
                  )
                }
              }

              IconButton(
                onClick = onOpenPreferences,
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("sheet_settings_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Tune,
                  contentDescription = strings.preferencesTitle,
                )
              }
            },
          )
        }
      },
      floatingActionButton = {
        if (activeTab == DashboardTab.HOME) {
          Surface(
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = 8.dp,
            modifier =
              Modifier.size(54.dp)
                .clip(CircleShape)
                .background(
                  Brush.linearGradient(
                    if (isDarkScreen) listOf(HeroMidDark, HeroEndDark)
                    else listOf(HeroStartLight, HeroMidLight)
                  )
                )
                .clickable(onClick = onVoiceCreateClick)
                .minimumInteractiveComponentSize()
                .testTag("voice_add_fab"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = strings.speakFabLabel,
                tint = GoldGlow,
                modifier = Modifier.size(24.dp),
              )
            }
          }
        }
      },
      bottomBar = {
        SmaranBottomNavBar(
          activeTab = activeTab,
          strings = strings,
          onSelectHome = { activeTab = DashboardTab.HOME },
          onSelectProgress = { activeTab = DashboardTab.PROGRESS },
          onAddTask = onAddClick,
          onOpenContact = onOpenContact,
          onOpenPreferences = onOpenPreferences,
        )
      },
    ) { innerPadding ->
      AnimatedContent(
        targetState = activeTab,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "DashboardTabTransition",
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) { tab ->
        when (tab) {
          DashboardTab.HOME -> {
            Box(
              modifier = Modifier.fillMaxSize(),
              contentAlignment = Alignment.TopCenter,
            ) {
              LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
                contentPadding =
                  PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                item(key = "week_calendar_strip") {
                  WeekCalendarStrip(
                    tasks = uiState.tasks,
                    selectedDayKey = selectedDayKey,
                    language = uiState.syncSettings.language,
                    strings = strings,
                    onSelectDay = { selectedDayKey = it },
                  )
                }

                item(key = "spotlight_card") {
                  SpotlightReminderCard(
                    uiState = uiState,
                    strings = strings,
                    onTestVoice = {
                      val sampleTitle =
                        uiState.nextUpcomingTask?.title
                          ?: when (uiState.syncSettings.language) {
                            AppLanguage.MARATHI -> "औषध घेणे"
                            AppLanguage.HINDI -> "दवा लेना"
                            AppLanguage.ENGLISH -> "Morning Walk"
                          }
                      onSpeakPreview(sampleTitle)
                    },
                    onVoiceCreateClick = onVoiceCreateClick,
                    onOpenVoiceSettings = onOpenVoiceSettings,
                  )
                }

                item(key = "curved_wave_stats") {
                  CurvedWaveStatsCard(
                    uiState = uiState,
                    strings = strings,
                    onOpenSheetSettings = onOpenSheetSettings,
                  )
                }

                if (!uiState.permissions.hasNotificationPermission) {
                  item(key = "notif_perm_banner") {
                    PermissionBannerCard(
                      icon = Icons.Rounded.NotificationsActive,
                      title = strings.notifPermTitle,
                      description = strings.notifPermDesc,
                      actionLabel = strings.grantLabel,
                      testTag = "grant_notifications_button",
                      onAction = onRequestNotificationPermission,
                    )
                  }
                }

                if (!uiState.permissions.canScheduleExactAlarms) {
                  item(key = "exact_alarm_banner") {
                    PermissionBannerCard(
                      icon = Icons.Rounded.Alarm,
                      title = strings.exactAlarmPermTitle,
                      description = strings.exactAlarmPermDesc,
                      actionLabel = strings.openSettingsLabel,
                      testTag = "grant_exact_alarm_button",
                      onAction = onRequestExactAlarmPermission,
                    )
                  }
                }

                item(key = "filter_chips") {
                  FilterChipRow(
                    tasks = uiState.tasks,
                    selectedFilter = uiState.selectedFilter,
                    strings = strings,
                    onSelectFilter = onSelectFilter,
                  )
                }

                val dayFiltered =
                  if (selectedDayKey == null) uiState.filteredTasks
                  else uiState.filteredTasks.filter {
                    startOfDayMillis(it.triggerAtMillis) == selectedDayKey
                  }

                if (dayFiltered.isEmpty()) {
                  item(key = "empty_state") {
                    EmptyRemindersCard(
                      hasAnyTasks = uiState.tasks.isNotEmpty(),
                      strings = strings,
                      onAddClick = onAddClick,
                      onVoiceCreateClick = onVoiceCreateClick,
                    )
                  }
                } else {
                  items(dayFiltered, key = { it.id }) { task ->
                    TaskReminderCard(
                      task = task,
                      userName = uiState.syncSettings.userName,
                      language = uiState.syncSettings.language,
                      voiceGender = uiState.syncSettings.voiceGender,
                      strings = strings,
                      onToggleComplete = { onToggleComplete(task) },
                      onEdit = { onEditTask(task) },
                      onDelete = { taskPendingDeletion = task },
                      onSpeakPreview = { onSpeakPreview(task.title) },
                    )
                  }
                }

                item(key = "developer_contact_footer") {
                  DeveloperFooterCard(
                    strings = strings,
                    isDarkScreen = isDarkScreen,
                    onOpenContact = onOpenContact,
                  )
                }
              }
            }
          }

          DashboardTab.PROGRESS -> {
            ProgressDashboardTab(
              uiState = uiState,
              strings = strings,
              onSelectFilterAndShowHome = { filter ->
                onSelectFilter(filter)
                selectedDayKey = null
                activeTab = DashboardTab.HOME
              },
              onVoiceCreateClick = onVoiceCreateClick,
            )
          }
        }
      }
    }
  }

  taskPendingDeletion?.let { pendingTask ->
    AlertDialog(
      onDismissRequest = { taskPendingDeletion = null },
      icon = {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
        )
      },
      title = { Text(text = strings.deleteConfirmTitle) },
      text = { Text(text = strings.deleteConfirmMessage(pendingTask.title)) },
      confirmButton = {
        Button(
          onClick = {
            onDeleteTask(pendingTask)
            taskPendingDeletion = null
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          modifier = Modifier.testTag("confirm_delete_button"),
        ) {
          Text(strings.deleteBtn)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { taskPendingDeletion = null },
          modifier = Modifier.testTag("cancel_delete_button"),
        ) {
          Text(strings.cancel)
        }
      },
    )
  }

  if (showLanguageDialog) {
    LanguagePickerDialog(
      currentLanguage = uiState.syncSettings.language,
      strings = strings,
      onSelectLanguage = { chosen ->
        onSelectLanguage(chosen)
        showLanguageDialog = false
      },
      onDismiss = { showLanguageDialog = false },
    )
  }
}

@Composable
private fun SmaranBottomNavBar(
  activeTab: DashboardTab,
  strings: UiStrings,
  onSelectHome: () -> Unit,
  onSelectProgress: () -> Unit,
  onAddTask: () -> Unit,
  onOpenContact: () -> Unit,
  onOpenPreferences: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    shadowElevation = 4.dp,
    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      BottomNavItem(
        label = strings.navHome,
        icon = Icons.Rounded.Home,
        selected = activeTab == DashboardTab.HOME,
        modifier = Modifier.weight(1f).testTag("nav_home_tab"),
        onClick = onSelectHome,
      )
      BottomNavItem(
        label = strings.navProgress,
        icon = Icons.Rounded.DonutLarge,
        selected = activeTab == DashboardTab.PROGRESS,
        modifier = Modifier.weight(1f).testTag("nav_progress_tab"),
        onClick = onSelectProgress,
      )

      // Center Coral + Button matching Screen 3
      Surface(
        shape = CircleShape,
        color = Color.Transparent,
        shadowElevation = 8.dp,
        modifier =
          Modifier.size(50.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(CoralAccentStart, CoralAccentEnd)))
            .clickable(onClick = onAddTask)
            .minimumInteractiveComponentSize()
            .testTag("add_task_fab"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = strings.newReminder,
            tint = Color.White,
            modifier = Modifier.size(26.dp),
          )
        }
      }

      BottomNavItem(
        label = strings.navContact,
        icon = Icons.Rounded.AlternateEmail,
        selected = false,
        modifier = Modifier.weight(1f).testTag("nav_contact_tab"),
        onClick = onOpenContact,
      )
      BottomNavItem(
        label = strings.navPreferences,
        icon = Icons.Rounded.Tune,
        selected = false,
        modifier = Modifier.weight(1f).testTag("nav_preferences_tab"),
        onClick = onOpenPreferences,
      )
    }
  }
}

@Composable
private fun BottomNavItem(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val contentColor =
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .minimumInteractiveComponentSize()
        .padding(vertical = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = contentColor,
      modifier = Modifier.size(22.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun DeveloperFooterCard(
  strings: UiStrings,
  isDarkScreen: Boolean,
  onOpenContact: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = 1.2.dp,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
      ),
    shadowElevation = 4.dp,
    modifier =
      Modifier.fillMaxWidth()
        .padding(top = 4.dp)
        .clip(RoundedCornerShape(24.dp))
        .clickable(onClick = onOpenContact)
        .minimumInteractiveComponentSize()
        .testTag("open_contact_card"),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.horizontalGradient(
              colors =
                listOf(
                  (if (isDarkScreen) HeroEndDark else HeroStartLight).copy(
                    alpha = if (isDarkScreen) 0.22f else 0.08f
                  ),
                  AmberAccent.copy(alpha = if (isDarkScreen) 0.14f else 0.05f),
                  CoralAccentStart.copy(alpha = if (isDarkScreen) 0.12f else 0.05f),
                )
            )
          )
          .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier =
          Modifier.size(56.dp)
            .clip(CircleShape)
            .background(
              Brush.linearGradient(
                listOf(CoralAccentStart, GoldGlow, PeachSpark, RubyPrimary)
              )
            )
            .padding(2.5.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(2.dp),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_developer_pradip),
          contentDescription = strings.developerName,
          contentScale = ContentScale.Crop,
          alignment = Alignment.TopCenter,
          modifier =
            Modifier.fillMaxSize()
              .clip(CircleShape)
              .testTag("home_developer_avatar"),
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
        ) {
          Text(
            text = strings.developerRoleLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }

        Text(
          text = strings.developerName,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        Text(
          text = strings.contactCardHint,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Box(
        modifier =
          Modifier.size(38.dp)
            .clip(CircleShape)
            .background(
              Brush.linearGradient(
                if (isDarkScreen) listOf(HeroMidDark, HeroEndDark)
                else listOf(HeroStartLight, HeroMidLight)
              )
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = strings.contactPageTitle,
          tint = GoldGlow,
        )
      }
    }
  }
}

@Composable
private fun LanguagePickerDialog(
  currentLanguage: AppLanguage,
  strings: UiStrings,
  onSelectLanguage: (AppLanguage) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.Translate,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = { Text(text = strings.chooseLanguageTitle) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppLanguage.entries.forEach { option ->
          val selected = option == currentLanguage
          Surface(
            shape = RoundedCornerShape(14.dp),
            color =
              if (selected) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border =
              BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color =
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
              ),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onSelectLanguage(option) }
                .minimumInteractiveComponentSize()
                .testTag("lang_option_${option.code}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = option.nativeDisplayName(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color =
                  if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                  else MaterialTheme.colorScheme.onSurface,
              )
              Icon(
                imageVector =
                  if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint =
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )
}

@Composable
private fun PermissionBannerCard(
  icon: ImageVector,
  title: String,
  description: String,
  actionLabel: String,
  testTag: String,
  onAction: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f),
        modifier = Modifier.size(40.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
        )
      }

      Button(
        onClick = onAction,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.minimumInteractiveComponentSize().testTag(testTag),
      ) {
        Text(actionLabel)
      }
    }
  }
}

@Composable
private fun FilterChipRow(
  tasks: List<TaskEntity>,
  selectedFilter: TaskFilter,
  strings: UiStrings,
  onSelectFilter: (TaskFilter) -> Unit,
) {
  val upcomingCount = tasks.count { !it.isCompleted }
  val completedCount = tasks.count { it.isCompleted }

  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    FilterChip(
      selected = selectedFilter == TaskFilter.ALL,
      onClick = { onSelectFilter(TaskFilter.ALL) },
      label = { Text(strings.filterAll(tasks.size), maxLines = 1) },
      colors =
        FilterChipDefaults.filterChipColors(
          selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
          selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
    FilterChip(
      selected = selectedFilter == TaskFilter.UPCOMING,
      onClick = { onSelectFilter(TaskFilter.UPCOMING) },
      label = { Text(strings.filterUpcoming(upcomingCount), maxLines = 1) },
      colors =
        FilterChipDefaults.filterChipColors(
          selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
          selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
    FilterChip(
      selected = selectedFilter == TaskFilter.COMPLETED,
      onClick = { onSelectFilter(TaskFilter.COMPLETED) },
      label = { Text(strings.filterDone(completedCount), maxLines = 1) },
      colors =
        FilterChipDefaults.filterChipColors(
          selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
          selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskReminderCard(
  task: TaskEntity,
  userName: String,
  language: AppLanguage,
  voiceGender: VoiceGender,
  strings: UiStrings,
  onToggleComplete: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onSpeakPreview: () -> Unit,
) {
  val context = LocalContext.current
  val timeFormatter = remember { SimpleDateFormat("EEE, dd MMM • hh:mm a", Locale.getDefault()) }
  val isPastDue = !task.isCompleted && task.triggerAtMillis <= System.currentTimeMillis()
  val isDarkCard = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val accentColor =
    when {
      task.isCompleted -> MaterialTheme.colorScheme.tertiary
      isPastDue -> MaterialTheme.colorScheme.secondary
      else -> MaterialTheme.colorScheme.primary
    }
  val stripGradient =
    when {
      task.isCompleted -> listOf(MaterialTheme.colorScheme.tertiary, GoldGlow)
      isPastDue -> listOf(CoralAccentStart, CoralAccentEnd)
      isDarkCard -> listOf(PeachSpark, HeroEndDark)
      else -> listOf(HeroStartLight, HeroEndLight)
    }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
    shadowElevation = if (task.isCompleted) 1.dp else 4.dp,
    modifier = Modifier.fillMaxWidth().testTag("task_card_${task.id}"),
  ) {
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
      Box(
        modifier =
          Modifier.width(6.dp)
            .fillMaxHeight()
            .background(Brush.verticalGradient(stripGradient))
      )

      Column(
        modifier = Modifier.weight(1f).padding(start = 6.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.Top,
        ) {
          IconButton(
            onClick = onToggleComplete,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_task_${task.id}"),
          ) {
            Icon(
              imageVector =
                if (task.isCompleted) Icons.Rounded.CheckCircle
                else Icons.Rounded.RadioButtonUnchecked,
              contentDescription = if (task.isCompleted) "Mark pending" else "Mark completed",
              tint = accentColor,
            )
          }

          Column(
            modifier = Modifier.weight(1f).padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = task.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
              color =
                if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
            )

            if (task.notes.isNotBlank()) {
              Text(
                text = task.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }

            if (!task.isCompleted) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text =
                      AnnouncementFormatter.formatForLanguage(
                        context = context,
                        language = language,
                        userName = userName,
                        taskName = task.title,
                        voiceGender = voiceGender,
                      ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color =
                  if (isPastDue) MaterialTheme.colorScheme.secondaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint =
                      if (isPastDue) MaterialTheme.colorScheme.onSecondaryContainer
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp),
                  )
                  Text(
                    text = timeFormatter.format(Date(task.triggerAtMillis)),
                    style = MaterialTheme.typography.labelMedium,
                    color =
                      if (isPastDue) MaterialTheme.colorScheme.onSecondaryContainer
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                }
              }

              SyncStatusPill(isSynced = task.isSynced, strings = strings)
            }
          }
        }

        AnimatedVisibility(
          visible = !task.isCompleted,
          enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)),
          exit = fadeOut(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(start = 40.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilledTonalButton(
              onClick = onSpeakPreview,
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = strings.announceNow,
                modifier = Modifier.size(17.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(strings.announceNow, style = MaterialTheme.typography.labelMedium)
            }

            Row {
              IconButton(
                onClick = onEdit,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = "Edit Reminder",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Delete Reminder",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }

        if (task.isCompleted) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            IconButton(
              onClick = onDelete,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete Completed Reminder",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SyncStatusPill(isSynced: Boolean, strings: UiStrings) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color =
      if (isSynced) MaterialTheme.colorScheme.tertiaryContainer
      else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = if (isSynced) Icons.Rounded.CloudDone else Icons.Rounded.CloudUpload,
        contentDescription = null,
        tint =
          if (isSynced) MaterialTheme.colorScheme.onTertiaryContainer
          else MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = if (isSynced) strings.syncedLabel else strings.localLabel,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        color =
          if (isSynced) MaterialTheme.colorScheme.onTertiaryContainer
          else MaterialTheme.colorScheme.onPrimaryContainer,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun EmptyRemindersCard(
  hasAnyTasks: Boolean,
  strings: UiStrings,
  onAddClick: () -> Unit,
  onVoiceCreateClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
    shadowElevation = 3.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_voice_reminder_art_1796925823725),
        contentDescription = strings.emptyNoTasksTitle,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxWidth()
            .height(145.dp)
            .clip(RoundedCornerShape(18.dp)),
      )
      Text(
        text = if (hasAnyTasks) strings.emptyFilterTitle else strings.emptyNoTasksTitle,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
      )
      Text(
        text = if (hasAnyTasks) strings.emptyFilterDesc else strings.emptyNoTasksDesc,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(2.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilledTonalButton(
          onClick = onVoiceCreateClick,
          shape = RoundedCornerShape(16.dp),
          modifier =
            Modifier.weight(1f)
              .height(48.dp)
              .minimumInteractiveComponentSize()
              .testTag("empty_speak_task_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = strings.speakFabLabel,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(strings.speakFabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color.Transparent,
          shadowElevation = 4.dp,
          modifier =
            Modifier.weight(1.1f)
              .height(48.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(Brush.linearGradient(listOf(CoralAccentStart, CoralAccentEnd)))
              .clickable(onClick = onAddClick)
              .minimumInteractiveComponentSize(),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
            Spacer(Modifier.width(6.dp))
            Text(
              text = strings.addVoiceReminderBtn,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}
