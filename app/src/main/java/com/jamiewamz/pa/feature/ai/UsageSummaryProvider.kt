package com.jamiewamz.pa.feature.ai

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process

data class AppUsageSummary(val packageName: String, val foregroundMinutes: Long)

class UsageSummaryProvider(private val context: Context) {
    fun hasPermission(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        return appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        ) == AppOpsManager.MODE_ALLOWED
    }

    fun topApps(since: Long, limit: Int = 8): List<AppUsageSummary> {
        if (!hasPermission()) return emptyList()
        val manager = context.getSystemService(UsageStatsManager::class.java)
        return manager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            since,
            System.currentTimeMillis(),
        )
            .asSequence()
            .filter { it.packageName != context.packageName && it.totalTimeInForeground > 0 }
            .groupBy { it.packageName }
            .map { (packageName, values) ->
                AppUsageSummary(packageName, values.sumOf { it.totalTimeInForeground } / 60_000)
            }
            .sortedByDescending(AppUsageSummary::foregroundMinutes)
            .take(limit)
            .toList()
    }
}

