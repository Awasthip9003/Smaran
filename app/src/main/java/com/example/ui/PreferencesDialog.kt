package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.SyncSettings
import com.example.data.VoiceGender
import com.example.ui.theme.CoralAccentEnd
import com.example.ui.theme.CoralAccentStart
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.HeroMidLight
import com.example.ui.theme.HeroStartLight
import com.example.ui.theme.RubyPrimary

@Composable
fun PreferencesDialog(
  settings: SyncSettings,
  onSelectThemeMode: (AppThemeMode) -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onOpenVoiceSettings: () -> Unit,
  onEditUserName: () -> Unit,
  onOpenSheetSettings: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = AppStrings.forLanguage(settings.language)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      shadowElevation = 10.dp,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).widthIn(max = 440.dp),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(44.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(HeroStartLight, HeroMidLight))),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = null,
              tint = GoldGlow,
              modifier = Modifier.size(22.dp),
            )
          }
          Column {
            Text(
              text = strings.preferencesTitle,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = strings.themeToggleDesc,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Dedicated Theme Mode Selector (System / Light / Dark)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = strings.themeSectionTitle,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ThemeOptionCard(
              label = strings.themeSystem,
              icon = Icons.Rounded.BrightnessAuto,
              previewSwatch = listOf(Color(0xFFFFFBF9), Color(0xFF120B0A)),
              selected = settings.themeMode == AppThemeMode.SYSTEM,
              modifier = Modifier.weight(1f).testTag("theme_mode_system"),
              onClick = { onSelectThemeMode(AppThemeMode.SYSTEM) },
            )
            ThemeOptionCard(
              label = strings.themeLight,
              icon = Icons.Rounded.LightMode,
              previewSwatch = listOf(Color(0xFFFFFBF9), Color(0xFFB8291E)),
              selected = settings.themeMode == AppThemeMode.LIGHT,
              modifier = Modifier.weight(1f).testTag("theme_mode_light"),
              onClick = { onSelectThemeMode(AppThemeMode.LIGHT) },
            )
            ThemeOptionCard(
              label = strings.themeDark,
              icon = Icons.Rounded.DarkMode,
              previewSwatch = listOf(Color(0xFF120B0A), Color(0xFFFF826E)),
              selected = settings.themeMode == AppThemeMode.DARK,
              modifier = Modifier.weight(1f).testTag("theme_mode_dark"),
              onClick = { onSelectThemeMode(AppThemeMode.DARK) },
            )
          }
        }

        // Language Switcher
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = strings.chooseLanguageTitle,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AppLanguage.entries.forEach { option ->
              val selected = option == settings.language
              Surface(
                shape = RoundedCornerShape(14.dp),
                color =
                  if (selected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border =
                  BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                  ),
                modifier =
                  Modifier.weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectLanguage(option) }
                    .minimumInteractiveComponentSize()
                    .testTag("pref_lang_${option.code}"),
              ) {
                Box(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = option.nativeDisplayName(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color =
                      if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                      else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }

        // Quick Settings Links
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          PreferenceActionRow(
            title = strings.voiceSettingsTitle,
            subtitle =
              if (settings.voiceGender == VoiceGender.MALE) strings.voicePillMale
              else strings.voicePillFemale,
            icon = Icons.Rounded.RecordVoiceOver,
            badgeColors = listOf(CoralAccentStart, CoralAccentEnd),
            testTag = "pref_voice_row",
            onClick = {
              onDismiss()
              onOpenVoiceSettings()
            },
          )
          PreferenceActionRow(
            title = strings.editNameTitle,
            subtitle = settings.userName,
            icon = Icons.Rounded.Person,
            badgeColors = listOf(HeroStartLight, RubyPrimary),
            testTag = "pref_name_row",
            onClick = {
              onDismiss()
              onEditUserName()
            },
          )
          PreferenceActionRow(
            title = strings.sheetDialogTitle,
            subtitle =
              if (settings.sheetWebAppUrl.isNotBlank()) strings.sheetLinked else strings.linkSheet,
            icon =
              if (settings.sheetWebAppUrl.isNotBlank()) Icons.Rounded.CloudDone
              else Icons.Rounded.CloudQueue,
            badgeColors = listOf(HeroStartLight, HeroMidLight),
            testTag = "pref_sheet_row",
            onClick = {
              onDismiss()
              onOpenSheetSettings()
            },
          )
        }

        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("preferences_close_button"),
        ) {
          Text(strings.closeBtn, fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

@Composable
private fun ThemeOptionCard(
  label: String,
  icon: ImageVector,
  previewSwatch: List<Color>,
  selected: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    border =
      BorderStroke(
        width = if (selected) 2.dp else 1.dp,
        color =
          if (selected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
      ),
    modifier =
      modifier
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .minimumInteractiveComponentSize(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.size(38.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(previewSwatch)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint =
            if (previewSwatch.first() == Color(0xFF120B0A)) Color.White else Color(0xFF7F1616),
          modifier = Modifier.size(20.dp),
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (selected) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
          )
        }
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          color =
            if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun PreferenceActionRow(
  title: String,
  subtitle: String,
  icon: ImageVector,
  badgeColors: List<Color>,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .minimumInteractiveComponentSize()
        .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Brush.linearGradient(badgeColors)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
