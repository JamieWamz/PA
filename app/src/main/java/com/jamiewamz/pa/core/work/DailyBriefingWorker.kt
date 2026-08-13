package com.jamiewamz.pa.core.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jamiewamz.pa.PaApplication
import com.jamiewamz.pa.feature.ai.AiGenerationResult

class DailyBriefingWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val application = applicationContext as PaApplication
        return when (application.container.aiManager.generateDailyBriefing()) {
            is AiGenerationResult.Success, AiGenerationResult.ModelMissing -> Result.success()
            is AiGenerationResult.Failure -> if (runAttemptCount < MAX_ATTEMPTS) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 2
    }
}
