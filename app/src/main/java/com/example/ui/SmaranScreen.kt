package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TaskEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmaranScreen(
  uiState: TaskUiState,
  onRequestNotificationPermission: () -> Unit,
  onRequestExactAlarmPermission: () -> Unit,
  onSelectFilter: (TaskFilter) -> Unit,
  onAddClick: () -> Unit,
  onEditTask: (TaskEntity) -> Unit,
  onToggleComplete: (TaskEntity) -> Unit,
  onDeleteTask: (TaskEntity) -> Unit,
  onSpeakPreview: (String) -> Unit,
  onOpenSheetSettings: () -> Unit,
  onSyncNow: () -> Unit,
  onDismissBanner: () -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(uiState.statusBannerMessage) {
    uiState.statusBannerMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      onDismissBanner()
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
          ),
        title = {
          Column {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.headlineMedium,
            )
            Text(
              text = "Marathi Voice & Sheet Reminders",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        actions = {
          IconButton(
            onClick = onSyncNow,
            enabled = !uiState.isSyncing,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("sync_now_button"),
          ) {
            if (uiState.isSyncing) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Sync,
                contentDescription = "Sync with Google Sheets",
              )
            }
          }
          IconButton(
            onClick = onOpenSheetSettings,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("sheet_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Settings,
              contentDescription = "Google Sheets Sync Settings",
            )
          }
        },
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = onAddClick,
        containerColor = MaterialTheme.colorScheme.secondary,
        contentColor = MaterialTheme.colorScheme.onSecondary,
        modifier = Modifier.testTag("add_task_fab"),
        icon = { Icon(Icons.Rounded.Add, contentDescription = "Add Reminder") },
        text = { Text("New Reminder") },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "hero_card") {
          HeroSummaryCard(
            uiState = uiState,
            onTestVoice = {
              val sampleTitle = uiState.nextUpcomingTask?.title ?: "औषध घेणे"
              onSpeakPreview(sampleTitle)
            },
            onOpenSheetSettings = onOpenSheetSettings,
          )
        }

        if (!uiState.permissions.hasNotificationPermission) {
          item(key = "notif_perm_banner") {
            PermissionBannerCard(
              icon = Icons.Rounded.NotificationsActive,
              title = stringResource(R.string.permission_notifications_title),
              description = stringResource(R.string.permission_notifications_desc),
              actionLabel = stringResource(R.string.grant_permission),
              testTag = "grant_notifications_button",
              onAction = onRequestNotificationPermission,
            )
          }
        }

        if (!uiState.permissions.canScheduleExactAlarms) {
          item(key = "exact_alarm_banner") {
            PermissionBannerCard(
              icon = Icons.Rounded.Alarm,
              title = stringResource(R.string.permission_exact_alarm_title),
              description = stringResource(R.string.permission_exact_alarm_desc),
              actionLabel = stringResource(R.string.open_settings),
              testTag = "grant_exact_alarm_button",
              onAction = onRequestExactAlarmPermission,
            )
          }
        }

        item(key = "filter_chips") {
          FilterChipRow(
            tasks = uiState.tasks,
            selectedFilter = uiState.selectedFilter,
            onSelectFilter = onSelectFilter,
          )
        }

        val displayed = uiState.filteredTasks
        if (displayed.isEmpty()) {
          item(key = "empty_state") {
            EmptyRemindersCard(
              hasAnyTasks = uiState.tasks.isNotEmpty(),
              onAddClick = onAddClick,
            )
          }
        } else {
          items(displayed, key = { it.id }) { task ->
            TaskReminderCard(
              task = task,
              onToggleComplete = { onToggleComplete(task) },
              onEdit = { onEditTask(task) },
              onDelete = { onDeleteTask(task) },
              onSpeakPreview = { onSpeakPreview(task.title) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HeroSummaryCard(
  uiState: TaskUiState,
  onTestVoice: () -> Unit,
  onOpenSheetSettings: () -> Unit,
) {
  val upcomingCount = uiState.tasks.count { !it.isCompleted }
  val nextTask = uiState.nextUpcomingTask
  val timeFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

  Surface(
    shape = RoundedCornerShape(24.dp),
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(
      modifier =
        Modifier.background(
            brush =
              Brush.linearGradient(
                colors =
                  listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.86f),
                  )
              )
          )
          .padding(20.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = Color.White.copy(alpha = 0.16f),
            shape = RoundedCornerShape(999.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.AlarmOn,
                contentDescription = null,
                tint = Color(0xFFFFC178),
                modifier = Modifier.size(16.dp),
              )
              Text(
                text =
                  if (uiState.permissions.canScheduleExactAlarms) "Exact Alarms Active"
                  else "Exact Alarm Needed",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }
          }

          Surface(
            color = Color.White.copy(alpha = 0.16f),
            shape = RoundedCornerShape(999.dp),
            modifier =
              Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onOpenSheetSettings),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector =
                  if (uiState.syncSettings.sheetWebAppUrl.isNotBlank()) Icons.Rounded.CloudDone
                  else Icons.Rounded.CloudOff,
                contentDescription = null,
                tint =
                  if (uiState.syncSettings.sheetWebAppUrl.isNotBlank()) Color(0xFF86EFAC)
                  else Color(0xFFE2E8F0),
                modifier = Modifier.size(16.dp),
              )
              Text(
                text =
                  if (uiState.syncSettings.sheetWebAppUrl.isNotBlank()) "Sheet Linked"
                  else "Link Sheet",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text =
              if (upcomingCount == 0) "All Clear Today"
              else "$upcomingCount Active Voice ${if (upcomingCount == 1) "Reminder" else "Reminders"}",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
          )
          Text(
            text =
              if (nextTask != null) {
                "Next: ${nextTask.title} • ${timeFormatter.format(Date(nextTask.triggerAtMillis))}"
              } else {
                "Tap + New Reminder to schedule a Marathi & English voice alert."
              },
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = uiState.syncSettings.lastSyncStatus,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
          )

          Surface(
            color = MaterialTheme.colorScheme.secondary,
            shape = RoundedCornerShape(12.dp),
            modifier =
              Modifier.clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onTestVoice)
                .testTag("test_voice_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Test Marathi Voice",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Test Voice",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PermissionBannerCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  description: String,
  actionLabel: String,
  testTag: String,
  onAction: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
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
        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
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
  onSelectFilter: (TaskFilter) -> Unit,
) {
  val upcomingCount = tasks.count { !it.isCompleted }
  val completedCount = tasks.count { it.isCompleted }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    FilterChip(
      selected = selectedFilter == TaskFilter.ALL,
      onClick = { onSelectFilter(TaskFilter.ALL) },
      label = { Text("All (${tasks.size})") },
    )
    FilterChip(
      selected = selectedFilter == TaskFilter.UPCOMING,
      onClick = { onSelectFilter(TaskFilter.UPCOMING) },
      label = { Text("Upcoming ($upcomingCount)") },
    )
    FilterChip(
      selected = selectedFilter == TaskFilter.COMPLETED,
      onClick = { onSelectFilter(TaskFilter.COMPLETED) },
      label = { Text("Done ($completedCount)") },
    )
  }
}

@Composable
private fun TaskReminderCard(
  task: TaskEntity,
  onToggleComplete: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onSpeakPreview: () -> Unit,
) {
  val timeFormatter = remember { SimpleDateFormat("EEE, dd MMM • hh:mm a", Locale.getDefault()) }
  val isPastDue = !task.isCompleted && task.triggerAtMillis <= System.currentTimeMillis()

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (isPastDue) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.outline,
      ),
    tonalElevation = if (task.isCompleted) 0.dp else 2.dp,
    modifier = Modifier.fillMaxWidth().testTag("task_card_${task.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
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
            tint =
              if (task.isCompleted) MaterialTheme.colorScheme.tertiary
              else MaterialTheme.colorScheme.primary,
          )
        }

        Column(
          modifier = Modifier.weight(1f).padding(top = 6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = task.title,
            style = MaterialTheme.typography.titleMedium,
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

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color =
                if (isPastDue) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = timeFormatter.format(Date(task.triggerAtMillis)),
                style = MaterialTheme.typography.labelMedium,
                color =
                  if (isPastDue) MaterialTheme.colorScheme.onSecondaryContainer
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }

            SyncStatusPill(isSynced = task.isSynced)
          }
        }
      }

      AnimatedVisibility(
        visible = !task.isCompleted,
        enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)),
        exit = fadeOut(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 48.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = onSpeakPreview,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
              contentDescription = "Preview Voice",
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Announce Now")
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

@Composable
private fun SyncStatusPill(isSynced: Boolean) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color =
      if (isSynced) MaterialTheme.colorScheme.tertiaryContainer
      else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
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
        text = if (isSynced) "Synced" else "Local / Pending",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        color =
          if (isSynced) MaterialTheme.colorScheme.onTertiaryContainer
          else MaterialTheme.colorScheme.onPrimaryContainer,
      )
    }
  }
}

@Composable
private fun EmptyRemindersCard(
  hasAnyTasks: Boolean,
  onAddClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.size(56.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Alarm,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(28.dp),
          )
        }
      }
      Text(
        text = if (hasAnyTasks) "No reminders in this filter" else "No Voice Reminders Yet",
        style = MaterialTheme.typography.titleLarge,
      )
      Text(
        text =
          if (hasAnyTasks) "Switch filters above or schedule a new reminder."
          else
            "Add a task and Smaran will announce it loudly in Marathi (with English fallback) at the exact scheduled minute.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(4.dp))
      Button(
        onClick = onAddClick,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("Add Voice Reminder")
      }
    }
  }
}
