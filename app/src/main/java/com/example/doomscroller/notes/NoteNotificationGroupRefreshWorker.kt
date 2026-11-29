package com.example.doomscroller.notes

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class NoteNotificationGroupRefreshWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {
    override fun doWork(): Result = runCatching {
        NoteNotificationCenter.refreshGroupSummary(applicationContext)
        Result.success()
    }.getOrElse {
        Result.retry()
    }
}
