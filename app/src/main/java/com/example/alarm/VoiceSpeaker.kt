package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.R
import java.util.Locale

class VoiceSpeaker(context: Context) {
  private val appContext = context.applicationContext
  private var tts: TextToSpeech? = null
  private var isReady = false
  private var usesMarathi = false
  private var pendingText: String? = null

  init {
    tts =
      TextToSpeech(appContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          val engine = tts ?: return@TextToSpeech
          val mrResult = engine.setLanguage(Locale("mr", "IN"))
          usesMarathi =
            mrResult != TextToSpeech.LANG_MISSING_DATA &&
              mrResult != TextToSpeech.LANG_NOT_SUPPORTED
          if (!usesMarathi) {
            engine.setLanguage(Locale.ENGLISH)
          }
          engine.setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ALARM)
              .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
              .build()
          )
          engine.setSpeechRate(0.95f)
          isReady = true
          pendingText?.let { title ->
            pendingText = null
            speakTask(title)
          }
        }
      }
  }

  fun speakTask(taskTitle: String, onStatus: ((String) -> Unit)? = null) {
    if (!isReady) {
      pendingText = taskTitle
      onStatus?.invoke("Initializing voice engine…")
      return
    }
    val engine = tts ?: return
    val text =
      if (usesMarathi) {
        appContext.getString(R.string.tts_marathi_template, taskTitle)
      } else {
        appContext.getString(R.string.tts_english_fallback, taskTitle)
      }

    engine.setOnUtteranceProgressListener(
      object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
          onStatus?.invoke(
            if (usesMarathi) "Speaking (Marathi mr-IN)" else "Speaking (English fallback)"
          )
        }

        override fun onDone(utteranceId: String?) = Unit

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) = Unit
      }
    )

    val params =
      Bundle().apply {
        putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
      }
    engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "preview_${System.currentTimeMillis()}")
  }

  fun shutdown() {
    tts?.stop()
    tts?.shutdown()
    tts = null
    isReady = false
  }
}
