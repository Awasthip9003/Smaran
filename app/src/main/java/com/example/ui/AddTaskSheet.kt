package com.example.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.alarm.AnnouncementFormatter
import com.example.alarm.VoiceTaskParser
import com.example.data.AppLanguage
import com.example.data.TaskEntity
import com.example.data.VoiceGender
import com.example.ui.theme.CoralAccentEnd
import com.example.ui.theme.CoralAccentStart
import com.example.ui.theme.HeroMidLight
import com.example.ui.theme.HeroStartLight
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class VoiceFieldTarget {
  SMART_TASK,
  TITLE,
  NOTES,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskSheet(
  editingTask: TaskEntity?,
  userName: String,
  language: AppLanguage,
  voiceGender: VoiceGender,
  prefilledTitle: String = "",
  prefilledTriggerAtMillis: Long? = null,
  onVoiceMessage: (String) -> Unit = {},
  onDismiss: () -> Unit,
  onSave: (existingId: String?, title: String, notes: String, triggerAtMillis: Long) -> Unit,
) {
  val context = LocalContext.current
  val strings = AppStrings.forLanguage(language)
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var title by remember(editingTask, prefilledTitle) {
    mutableStateOf(editingTask?.title ?: prefilledTitle)
  }
  var notes by remember(editingTask) { mutableStateOf(editingTask?.notes ?: "") }
  var triggerMillis by remember(editingTask, prefilledTriggerAtMillis) {
    mutableLongStateOf(
      editingTask?.triggerAtMillis
        ?: prefilledTriggerAtMillis
        ?: (System.currentTimeMillis() + 5 * 60_000L)
    )
  }
  var timeDetectedBanner by remember(editingTask, prefilledTriggerAtMillis) {
    mutableStateOf(prefilledTriggerAtMillis != null && editingTask == null)
  }
  var voiceTarget by remember { mutableStateOf(VoiceFieldTarget.SMART_TASK) }

  var showDatePicker by remember { mutableStateOf(false) }
  var showTimePicker by remember { mutableStateOf(false) }

  val speechLauncher =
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
          if (voiceTarget == VoiceFieldTarget.NOTES) {
            notes = if (notes.isBlank()) spoken else "${notes.trim()} $spoken"
          } else {
            val parsed = VoiceTaskParser.parseSpokenTask(spoken)
            title = parsed.title
            if (parsed.triggerAtMillis != null) {
              triggerMillis = parsed.triggerAtMillis
              timeDetectedBanner = true
              onVoiceMessage(strings.speakTimeDetectedBanner)
            }
          }
        }
      }
    }

  fun launchSpeechInput(target: VoiceFieldTarget, prompt: String) {
    voiceTarget = target
    val intent = VoiceTaskParser.createSpeechIntent(language, prompt)
    try {
      speechLauncher.launch(intent)
    } catch (_: ActivityNotFoundException) {
      onVoiceMessage(strings.voiceNotSupportedMsg)
    } catch (_: SecurityException) {
      onVoiceMessage(strings.voiceNotSupportedMsg)
    }
  }

  val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
  val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 6.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = if (editingTask == null) strings.sheetTitleNew else strings.sheetTitleEdit,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { launchSpeechInput(VoiceFieldTarget.SMART_TASK, strings.speakTitlePrompt) }
            .minimumInteractiveComponentSize()
            .testTag("speak_task_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(44.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(CoralAccentStart, CoralAccentEnd))),
          ) {
            Icon(
              imageVector = Icons.Rounded.Mic,
              contentDescription = strings.speakTaskTitle,
              tint = Color.White,
              modifier = Modifier.size(22.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.speakTaskTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = strings.speakTaskSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (timeDetectedBanner) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = strings.speakTimeDetectedBanner,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text(strings.taskNameLabel) },
        placeholder = { Text(strings.taskNamePlaceholder, maxLines = 1) },
        trailingIcon = {
          IconButton(
            onClick = { launchSpeechInput(VoiceFieldTarget.TITLE, strings.speakTitlePrompt) },
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("voice_input_title_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Mic,
              contentDescription = strings.speakTitlePrompt,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
      )

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text(strings.notesLabel) },
        placeholder = { Text(strings.notesPlaceholder, maxLines = 1) },
        trailingIcon = {
          IconButton(
            onClick = { launchSpeechInput(VoiceFieldTarget.NOTES, strings.speakNotesPrompt) },
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("voice_input_notes_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Mic,
              contentDescription = strings.speakNotesPrompt,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        },
        maxLines = 2,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("task_notes_input"),
      )

      Text(
        text = strings.quickSchedule,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(
            strings.quick1Min to 60_000L,
            strings.quick5Min to 5 * 60_000L,
            strings.quick15Min to 15 * 60_000L,
            strings.quick1Hr to 60 * 60_000L,
          )
          .forEach { (label, offsetMs) ->
            AssistChip(
              onClick = {
                triggerMillis =
                  Calendar.getInstance()
                    .apply {
                      timeInMillis = System.currentTimeMillis() + offsetMs
                      set(Calendar.SECOND, 0)
                      set(Calendar.MILLISECOND, 0)
                    }
                    .timeInMillis
              },
              label = { Text(label, maxLines = 1) },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Schedule,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
            )
          }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        PickerSummaryCard(
          label = strings.dateLabel,
          value = dateFormatter.format(Date(triggerMillis)),
          icon = Icons.Rounded.CalendarMonth,
          modifier = Modifier.weight(1f).testTag("pick_date_button"),
          onClick = { showDatePicker = true },
        )

        PickerSummaryCard(
          label = strings.timeLabel,
          value = timeFormatter.format(Date(triggerMillis)),
          icon = Icons.Rounded.AccessTime,
          modifier = Modifier.weight(1f).testTag("pick_time_button"),
          onClick = { showTimePicker = true },
        )
      }

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.voicePreviewTitle,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.secondary,
              fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            val previewName =
              title.trim().ifBlank {
                when (language) {
                  AppLanguage.MARATHI -> "[कामाचे नाव]"
                  AppLanguage.HINDI -> "[काम का नाम]"
                  AppLanguage.ENGLISH -> "[Task Name]"
                }
              }
            Text(
              text =
                AnnouncementFormatter.formatForLanguage(
                  context = context,
                  language = language,
                  userName = userName,
                  taskName = previewName,
                  voiceGender = voiceGender,
                ),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.weight(1f).height(50.dp),
        ) {
          Text(strings.cancel)
        }

        val canSave = title.isNotBlank()
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color.Transparent,
          shadowElevation = if (canSave) 4.dp else 0.dp,
          modifier =
            Modifier.weight(2f)
              .height(50.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(
                brush =
                  if (canSave) Brush.linearGradient(listOf(HeroStartLight, HeroMidLight))
                  else Brush.linearGradient(
                    listOf(
                      MaterialTheme.colorScheme.surfaceVariant,
                      MaterialTheme.colorScheme.surfaceVariant,
                    )
                  )
              )
              .clickable(enabled = canSave) {
                onSave(editingTask?.id, title, notes, triggerMillis)
              }
              .testTag("save_task_button"),
        ) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
              text = if (editingTask == null) strings.scheduleAlarm else strings.updateAlarm,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = if (canSave) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = triggerMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { selectedUtcDate ->
              val currentCal = Calendar.getInstance().apply { timeInMillis = triggerMillis }
              val utcCal = Calendar.getInstance().apply { timeInMillis = selectedUtcDate }
              currentCal.set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
              )
              triggerMillis = currentCal.timeInMillis
            }
            showDatePicker = false
          }
        ) {
          Text(strings.setDate)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (showTimePicker) {
    val cal = Calendar.getInstance().apply { timeInMillis = triggerMillis }
    val timePickerState =
      rememberTimePickerState(
        initialHour = cal.get(Calendar.HOUR_OF_DAY),
        initialMinute = cal.get(Calendar.MINUTE),
        is24Hour = false,
      )
    Dialog(
      onDismissRequest = { showTimePicker = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).widthIn(max = 360.dp),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = strings.selectExactTime,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(16.dp))
          TimePicker(state = timePickerState)
          Spacer(Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(onClick = { showTimePicker = false }) { Text(strings.cancel) }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = {
                val updated =
                  Calendar.getInstance().apply {
                    timeInMillis = triggerMillis
                    set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                    set(Calendar.MINUTE, timePickerState.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                  }
                triggerMillis = updated.timeInMillis
                showTimePicker = false
              }
            ) {
              Text(strings.setTime)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PickerSummaryCard(
  label: String,
  value: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
