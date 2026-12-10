package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.alarm.AlarmScheduler
import com.example.alarm.ReminderReceiver
import com.example.data.AppDatabase
import com.example.data.SettingsPreferences
import com.example.data.TaskRepository
import com.example.network.GoogleSheetApi

class AppContainer(context: Application) {
  private val database = AppDatabase.getInstance(context)
  val settingsPreferences = SettingsPreferences(context)
  val googleSheetApi = GoogleSheetApi()
  val alarmScheduler = AlarmScheduler(context)
  val taskRepository =
    TaskRepository(
      context = context,
      taskDao = database.taskDao(),
      settingsPreferences = settingsPreferences,
      googleSheetApi = googleSheetApi,
      alarmScheduler = alarmScheduler,
    )
}

class SmaranApp : Application(), Configuration.Provider {
  lateinit var container: AppContainer
    private set

  override val workManagerConfiguration: Configuration
    get() = Configuration.Builder().build()

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    ReminderReceiver.ensureNotificationChannel(this)
    container.taskRepository.schedulePeriodicSync()
  }
}
