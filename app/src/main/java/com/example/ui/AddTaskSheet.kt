package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.TaskEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskSheet(
  editingTask: TaskEntity?,
  onDismiss: () -> Unit,
  onSave: (existingId: String?, title: String, notes: String, triggerAtMillis: Long) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var title by remember(editingTask) { mutableStateOf(editingTask?.title ?: "") }
  var notes by remember(editingTask) { mutableStateOf(editingTask?.notes ?: "") }
  var triggerMillis by remember(editingTask) {
    mutableLongStateOf(editingTask?.triggerAtMillis ?: (System.currentTimeMillis() + 5 * 60_000L))
  }

  var showDatePicker by remember { mutableStateOf(false) }
  var showTimePicker by remember { mutableStateOf(false) }

  val dateFormatter = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }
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
          .padding(horizontal = 24.dp, vertical = 8.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = if (editingTask == null) "Schedule Voice Reminder" else "Edit Reminder",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Task Name (Marathi or English)") },
        placeholder = { Text("e.g., औषध घेणे or Morning Standup") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
      )

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Optional Notes") },
        placeholder = { Text("Extra details shown in notification") },
        maxLines = 2,
        modifier = Modifier.fillMaxWidth().testTag("task_notes_input"),
      )

      Text(
        text = "Quick Schedule",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(
            "In 1 min" to 60_000L,
            "In 5 min" to 5 * 60_000L,
            "In 15 min" to 15 * 60_000L,
            "In 1 hr" to 60 * 60_000L,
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
              label = { Text(label) },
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
        OutlinedButton(
          onClick = { showDatePicker = true },
          modifier = Modifier.weight(1f).height(52.dp).testTag("pick_date_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = "Select Date",
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = dateFormatter.format(Date(triggerMillis)),
            maxLines = 1,
          )
        }

        OutlinedButton(
          onClick = { showTimePicker = true },
          modifier = Modifier.weight(1f).height(52.dp).testTag("pick_time_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AccessTime,
            contentDescription = "Select Time",
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = timeFormatter.format(Date(triggerMillis)),
            maxLines = 1,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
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
              text = "Marathi Voice Announcement Preview",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.secondary,
              fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            val previewName = title.ifBlank { "[Task Name]" }
            Text(
              text = stringResource(R.string.tts_marathi_template, previewName),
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
          Text("Cancel")
        }

        Button(
          onClick = {
            if (title.isNotBlank()) {
              onSave(editingTask?.id, title, notes, triggerMillis)
            }
          },
          enabled = title.isNotBlank(),
          modifier = Modifier.weight(2f).height(50.dp).testTag("save_task_button"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Text(if (editingTask == null) "Schedule Exact Alarm" else "Update Alarm")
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
          Text("Set Date")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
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
    Dialog(onDismissRequest = { showTimePicker = false }) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "Select Exact Time",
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
            TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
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
              Text("Set Time")
            }
          }
        }
      }
    }
  }
}
