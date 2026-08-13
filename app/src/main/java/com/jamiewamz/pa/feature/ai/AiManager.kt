package com.jamiewamz.pa.feature.ai

import com.jamiewamz.pa.core.database.AiInsightEntity
import com.jamiewamz.pa.core.database.InsightKind
import com.jamiewamz.pa.data.repository.FocusRepository
import com.jamiewamz.pa.data.repository.InsightRepository
import com.jamiewamz.pa.data.repository.LedgerRepository
import com.jamiewamz.pa.data.repository.NotificationRepository
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed interface AiGenerationResult {
    data class Success(val insight: AiInsightEntity) : AiGenerationResult
    data object ModelMissing : AiGenerationResult
    data class Failure(val reason: String) : AiGenerationResult
}

class AiManager(
    private val notifications: NotificationRepository,
    private val ledger: LedgerRepository,
    private val focus: FocusRepository,
    private val insights: InsightRepository,
    private val usage: UsageSummaryProvider,
    private val synthesizer: AiContextSynthesizer,
    private val engine: LocalAiEngine,
) {
    suspend fun generateDailyBriefing(now: Long = System.currentTimeMillis()): AiGenerationResult {
        if (!engine.isModelBundled()) return AiGenerationResult.ModelMissing
        return runCatching {
            val prompt = synthesizer.dailyBriefingPrompt(
                notifications = notifications.since(now - TimeUnit.DAYS.toMillis(1)),
                transactions = ledger.since(now - TimeUnit.DAYS.toMillis(30)),
                focusSessions = focus.since(now - TimeUnit.DAYS.toMillis(7)),
                usage = usage.topApps(now - TimeUnit.DAYS.toMillis(1)),
                now = now,
            )
            val response = engine.generate(prompt).getOrThrow()
            AiInsightEntity(
                id = UUID.randomUUID().toString(),
                kind = InsightKind.DAILY_BRIEFING,
                title = "Daily briefing",
                body = response,
                createdAt = now,
            ).also { insights.save(it) }
        }.fold(
            onSuccess = AiGenerationResult::Success,
            onFailure = { AiGenerationResult.Failure(it.message ?: "Local inference failed") },
        )
    }
}

