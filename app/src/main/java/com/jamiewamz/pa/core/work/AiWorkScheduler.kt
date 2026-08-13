package com.jamiewamz.pa.core.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object AiWorkScheduler {
    private const val UNIQUE_WORK_NAME = "pa-daily-local-briefing"

    fun schedule(context: Context, hour: Int = 7) {
        require(hour in 0..23)
        val now = ZonedDateTime.now()
        var nextRun = now.toLocalDate().atTime(hour, 0).atZone(now.zone)
        if (!nextRun.isAfter(now)) nextRun = nextRun.plusDays(1)

        val request = PeriodicWorkRequestBuilder<DailyBriefingWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(Duration.between(now, nextRun))
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .setRequiresStorageNotLow(true)
                    .build(),
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
}

