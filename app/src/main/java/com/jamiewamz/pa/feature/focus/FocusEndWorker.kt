package com.jamiewamz.pa.feature.focus

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jamiewamz.pa.PaApplication

class FocusEndWorker(
    appContext: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(appContext, parameters) {
    override suspend fun doWork(): Result {
        val packages = inputData.getString(KEY_PACKAGES)
            ?.split(',')
            ?.filter(String::isNotBlank)
            ?.toSet()
            .orEmpty()
        if (packages.isEmpty()) return Result.failure()

        val root = (applicationContext as PaApplication).container.rootAutomationManager
        return if (root.disableFocus(packages).isSuccess) Result.success()
        else if (runAttemptCount < MAX_ATTEMPTS) Result.retry()
        else Result.failure()
    }

    companion object {
        const val KEY_PACKAGES = "blocked_packages"
        private const val MAX_ATTEMPTS = 3
    }
}

