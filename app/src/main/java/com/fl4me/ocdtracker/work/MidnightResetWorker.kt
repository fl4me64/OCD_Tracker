package com.fl4me.ocdtracker.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.fl4me.ocdtracker.data.DataStoreManager
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class MidnightResetWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {
    override suspend fun doWork(): Result {
        val dataStoreManager = DataStoreManager(applicationContext)
        dataStoreManager.setLastResetDate(LocalDate.now())
        return Result.success()
    }
}

fun scheduleMidnightReset(context: Context) {
    val now = LocalDateTime.now()
    val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
    val delay = Duration.between(now, nextMidnight).toMinutes()

    val workRequest = PeriodicWorkRequestBuilder<MidnightResetWorker>(1, TimeUnit.DAYS)
        .setInitialDelay(delay, TimeUnit.MINUTES)
        .addTag("midnight_reset")
        .build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "midnight_reset",
        ExistingPeriodicWorkPolicy.UPDATE,
        workRequest
    )
}