package com.example.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class ReminderReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent?) {
    val taskId = intent?.getStringExtra(EXTRA_TASK_ID).orEmpty()
    val taskName = intent?.getStringExtra(EXTRA_TASK_TITLE)?.ifBlank { "Task" } ?: "Task"
    val taskNotes = intent?.getStringExtra(EXTRA_TASK_NOTES).orEmpty()

    val appContext = context.applicationContext
    val pendingResult = goAsync()

    // Acquire a temporary WakeLock so CPU remains awake while TTS initializes and speaks.
    val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
    val wakeLock =
      powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKELOCK_TAG).apply {
        setReferenceCounted(false)
        acquire(WAKELOCK_TIMEOUT_MS)
      }

    showReminderNotification(appContext, taskId, taskName, taskNotes)

    val mainHandler = Handler(Looper.getMainLooper())
    val finished = AtomicBoolean(false)
    val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    var focusRequest: AudioFocusRequest? = null
    var ttsInstance: TextToSpeech? = null

    fun cleanup() {
      if (!finished.compareAndSet(false, true)) return
      mainHandler.removeCallbacksAndMessages(null)
      try {
        ttsInstance?.stop()
        ttsInstance?.shutdown()
      } catch (t: Throwable) {
        Log.w(TAG, "Error shutting down TTS", t)
      }
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
          @Suppress("DEPRECATION") audioManager.abandonAudioFocus(null)
        }
      } catch (t: Throwable) {
        Log.w(TAG, "Error abandoning audio focus", t)
      }
      try {
        if (wakeLock.isHeld) {
          wakeLock.release()
        }
      } catch (t: Throwable) {
        Log.w(TAG, "Error releasing WakeLock", t)
      }
      pendingResult.finish()
    }

    // Hard safety timeout so WakeLock and PendingResult always complete cleanly.
    mainHandler.postDelayed({ cleanup() }, WAKELOCK_TIMEOUT_MS - 2_000L)

    ttsInstance =
      TextToSpeech(appContext) { status ->
        if (status != TextToSpeech.SUCCESS) {
          Log.e(TAG, "TextToSpeech initialization failed with status=$status")
          cleanup()
          return@TextToSpeech
        }

        val engine = ttsInstance ?: run {
          cleanup()
          return@TextToSpeech
        }

        val marathiLocale = Locale("mr", "IN")
        val mrResult = engine.setLanguage(marathiLocale)
        val useMarathi =
          mrResult != TextToSpeech.LANG_MISSING_DATA &&
            mrResult != TextToSpeech.LANG_NOT_SUPPORTED

        if (!useMarathi) {
          Log.w(TAG, "Marathi TTS unavailable ($mrResult); falling back to English")
          engine.setLanguage(Locale.ENGLISH)
        }

        val announcementText =
          if (useMarathi) {
            appContext.getString(R.string.tts_marathi_template, taskName)
          } else {
            appContext.getString(R.string.tts_english_fallback, taskName)
          }

        val alarmAttributes =
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        engine.setAudioAttributes(alarmAttributes)
        engine.setSpeechRate(0.95f)
        engine.setPitch(1.0f)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          focusRequest =
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
              .setAudioAttributes(alarmAttributes)
              .build()
              .also { audioManager.requestAudioFocus(it) }
        } else {
          @Suppress("DEPRECATION")
          audioManager.requestAudioFocus(
            null,
            AudioManager.STREAM_ALARM,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
          )
        }

        val utteranceId = "smaran_${taskId.ifBlank { System.currentTimeMillis().toString() }}"
        engine.setOnUtteranceProgressListener(
          object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit

            override fun onDone(id: String?) {
              cleanup()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
              cleanup()
            }

            override fun onError(id: String?, errorCode: Int) {
              Log.e(TAG, "TTS utterance errorCode=$errorCode")
              cleanup()
            }
          }
        )

        val params =
          Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
          }

        val speakResult = engine.speak(announcementText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (speakResult == TextToSpeech.ERROR) {
          Log.e(TAG, "TTS speak() returned ERROR")
          cleanup()
        }
      }
  }

  private fun showReminderNotification(
    context: Context,
    taskId: String,
    taskName: String,
    taskNotes: String,
  ) {
    ensureNotificationChannel(context)

    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      return
    }

    val openAppIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_TASK_ID, taskId)
      }

    val contentIntent =
      PendingIntent.getActivity(
        context,
        taskId.hashCode(),
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val marathiLine = context.getString(R.string.tts_marathi_template, taskName)
    val contentText =
      if (taskNotes.isNotBlank()) "$marathiLine\n$taskNotes" else marathiLine

    val notification =
      NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle(taskName)
        .setContentText(marathiLine)
        .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()

    NotificationManagerCompat.from(context)
      .notify(taskId.ifBlank { taskName }.hashCode(), notification)
  }

  companion object {
    private const val TAG = "ReminderReceiver"
    private const val WAKELOCK_TAG = "Smaran:VoiceReminderWakeLock"
    private const val WAKELOCK_TIMEOUT_MS = 30_000L

    const val NOTIFICATION_CHANNEL_ID = "smaran_voice_reminders"
    const val ACTION_TRIGGER_REMINDER = "com.example.action.TRIGGER_VOICE_REMINDER"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TASK_TITLE = "extra_task_title"
    const val EXTRA_TASK_NOTES = "extra_task_notes"

    fun ensureNotificationChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager =
          context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(NOTIFICATION_CHANNEL_ID) == null) {
          val channel =
            NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
              )
              .apply {
                description = context.getString(R.string.notification_channel_description)
                enableVibration(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
              }
          manager.createNotificationChannel(channel)
        }
      }
    }
  }
}
