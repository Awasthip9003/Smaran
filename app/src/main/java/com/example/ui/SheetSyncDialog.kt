package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.SyncSettings
import com.example.network.GoogleSheetApi

@Composable
fun SheetSyncDialog(
  settings: SyncSettings,
  onDismiss: () -> Unit,
  onSaveAndSync: (webAppUrl: String, autoSyncEnabled: Boolean) -> Unit,
  onCopiedMessage: (String) -> Unit,
) {
  var url by remember(settings.sheetWebAppUrl) { mutableStateOf(settings.sheetWebAppUrl) }
  var autoSync by remember(settings.autoSyncEnabled) { mutableStateOf(settings.autoSyncEnabled) }
  var showScript by remember { mutableStateOf(false) }
  val clipboardManager = LocalClipboardManager.current

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text = "Google Sheets Sync",
          style = MaterialTheme.typography.titleLarge,
        )

        Text(
          text =
            "Paste your Google Apps Script Web App URL (deployed with doGet & doPost) to sync tasks across devices via WorkManager.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = url,
          onValueChange = { url = it },
          label = { Text("Apps Script Web App URL") },
          placeholder = { Text("https://script.google.com/macros/s/.../exec") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("sheet_url_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
              text = "Background WorkManager Sync",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "Sync every 15 min & after task edits",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = autoSync,
            onCheckedChange = { autoSync = it },
            modifier = Modifier.testTag("auto_sync_switch"),
          )
        }

        OutlinedButton(
          onClick = { showScript = !showScript },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(if (showScript) "Hide Apps Script Code.gs" else "View Apps Script Code.gs Template")
        }

        if (showScript) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Code.gs (doGet + doPost)",
                  style = MaterialTheme.typography.labelLarge,
                )
                TextButton(
                  onClick = {
                    clipboardManager.setText(AnnotatedString(GoogleSheetApi.APPS_SCRIPT_TEMPLATE))
                    onCopiedMessage("Copied Apps Script Code.gs to clipboard")
                  }
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy Code.gs",
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text("Copy")
                }
              }
              Text(
                text = GoogleSheetApi.APPS_SCRIPT_TEMPLATE,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                modifier = Modifier.horizontalScroll(rememberScrollState()),
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) { Text("Cancel") }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = { onSaveAndSync(url, autoSync) },
            modifier = Modifier.testTag("save_sheet_sync_button"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Sync,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Save & Sync")
          }
        }
      }
    }
  }
}
