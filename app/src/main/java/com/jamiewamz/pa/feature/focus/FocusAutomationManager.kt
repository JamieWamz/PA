package com.jamiewamz.pa.feature.focus

import android.content.Context
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.jamiewamz.pa.core.database.FocusSessionEntity
import com.jamiewamz.pa.data.repository.FocusRepository
import com.jamiewamz.pa.feature.root.RootAutomationManager
import java.util.UUID
import java.util.concurrent.TimeUnit

class FocusAutomationManager(
    private val context: Context,
    private val repository: FocusRepository,
    private val root: RootAutomationManager,
) {
    suspend fun start(
        title: String,
        durationMinutes: Int,
        blockedPackages: Set<String>,
    ): Result<FocusSessionEntity> {
        require(title.isNotBlank()) { "Focus title is required" }
        require(durationMinutes in 5..480) { "Focus duration must be 5–480 minutes" }
        require(blockedPackages.isNotEmpty()) { "Choose at least one package to restrict" }

        return root.enableFocus(blockedPackages).mapCatching {
            val now = System.currentTimeMillis()
            FocusSessionEntity(
                id = UUID.randomUUID().toString(),
                title = title.trim().take(80),
                startsAt = now,
                endsAt = now + TimeUnit.MINUTES.toMillis(durationMinutes.toLong()),
                blockedPackages = blockedPackages.sorted().joinToString(","),
            ).also { session ->
                runCatching {
                    repository.save(session)
                    scheduleRestore(session)
                }.getOrElse { error ->
                    root.disableFocus(blockedPackages)
                    throw error
                }
            }
        }
    }

    private fun scheduleRestore(session: FocusSessionEntity) {
        val request = OneTimeWorkRequestBuilder<FocusEndWorker>()
            .setInitialDelay(
                (session.endsAt - System.currentTimeMillis()).coerceAtLeast(0),
                TimeUnit.MILLISECONDS,
            )
            .setInputData(
                Data.Builder()
                    .putString(FocusEndWorker.KEY_PACKAGES, session.blockedPackages)
                    .build(),
            )
            .addTag("focus-end")
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "focus-end-${session.id}",
            androidx.work.ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}

