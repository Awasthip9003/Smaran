package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.SmaranApp
import com.example.data.SyncOutcome

class SyncWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val app = applicationContext as? SmaranApp
    val repository = app?.container?.taskRepository ?: return Result.failure()

    return when (val outcome = repository.syncWithGoogleSheet()) {
      is SyncOutcome.Success -> {
        Log.d(
          TAG,
          "SyncWorker succeeded: uploaded=${outcome.uploadedCount}, fetched=${outcome.fetchedCount}",
        )
        Result.success()
      }
      SyncOutcome.NotConfigured -> {
        Log.d(TAG, "SyncWorker skipped: Google Sheet URL not configured")
        Result.success()
      }
      is SyncOutcome.RetryableError -> {
        Log.w(TAG, "SyncWorker retrying: ${outcome.message}")
        if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
      }
      is SyncOutcome.PermanentError -> {
        Log.e(TAG, "SyncWorker permanent error: ${outcome.message}")
        Result.failure()
      }
    }
  }

  companion object {
    private const val TAG = "SyncWorker"
    private const val MAX_RETRIES = 3
  }
}
