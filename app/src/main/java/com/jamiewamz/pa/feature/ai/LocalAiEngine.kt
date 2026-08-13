package com.jamiewamz.pa.feature.ai

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import java.io.Closeable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface LocalAiEngine {
    suspend fun generate(prompt: String): Result<String>
    fun isModelBundled(): Boolean
}

class MediaPipeLocalAiEngine(
    context: Context,
    private val installer: AssetModelInstaller = AssetModelInstaller(context),
) : LocalAiEngine, Closeable {
    private val appContext = context.applicationContext
    private val mutex = Mutex()
    private var inference: LlmInference? = null

    override fun isModelBundled(): Boolean = runCatching {
        appContext.assets.openFd(MODEL_ASSET).use { it.length >= MIN_MODEL_BYTES }
    }.getOrDefault(false)

    override suspend fun generate(prompt: String): Result<String> = withContext(Dispatchers.Default) {
        runCatching {
            require(prompt.isNotBlank()) { "Prompt cannot be blank" }
            require(prompt.length <= MAX_PROMPT_CHARS) { "Prompt exceeds local context budget" }
            mutex.withLock {
                val engine = inference ?: createInference().also { inference = it }
                engine.generateResponse(prompt).trim().also {
                    check(it.isNotBlank()) { "The local model returned an empty response" }
                }
            }
        }
    }

    private fun createInference(): LlmInference {
        val model = installer.installIfNeeded().getOrThrow()
        val options = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(model.absolutePath)
            .setMaxTokens(MAX_OUTPUT_TOKENS)
            .setMaxTopK(MAX_TOP_K)
            .setPreferredBackend(LlmInference.Backend.GPU)
            .build()
        return runCatching { LlmInference.createFromOptions(appContext, options) }
            .recoverCatching {
                LlmInference.createFromOptions(
                    appContext,
                    options.toBuilder().setPreferredBackend(LlmInference.Backend.CPU).build(),
                )
            }
            .getOrThrow()
    }

    override fun close() {
        inference?.close()
        inference = null
    }

    private companion object {
        const val MODEL_ASSET = "models/pa-manager.task"
        const val MIN_MODEL_BYTES = 50L * 1024 * 1024
        const val MAX_PROMPT_CHARS = 12_000
        const val MAX_OUTPUT_TOKENS = 512
        const val MAX_TOP_K = 64
    }
}

