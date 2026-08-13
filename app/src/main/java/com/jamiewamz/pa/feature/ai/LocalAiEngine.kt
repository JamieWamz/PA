package com.jamiewamz.pa.feature.ai

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import java.io.Closeable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface LocalAiEngine {
    suspend fun generate(prompt: String): Result<String>
    fun isModelBundled(): Boolean
}

class LiteRtLmLocalAiEngine(
    context: Context,
    private val installer: AssetModelInstaller = AssetModelInstaller(context),
) : LocalAiEngine, Closeable {
    private val appContext = context.applicationContext
    private val mutex = Mutex()
    private var inference: Engine? = null

    override fun isModelBundled(): Boolean = runCatching {
        appContext.assets.openFd(MODEL_ASSET).use { it.length >= MIN_MODEL_BYTES }
    }.getOrDefault(false)

    override suspend fun generate(prompt: String): Result<String> = withContext(Dispatchers.Default) {
        runCatching {
            require(prompt.isNotBlank()) { "Prompt cannot be blank" }
            require(prompt.length <= MAX_PROMPT_CHARS) { "Prompt exceeds local context budget" }
            mutex.withLock {
                val engine = inference ?: createInference().also { inference = it }
                engine.createConversation(
                    ConversationConfig(
                        samplerConfig = SamplerConfig(
                            topK = MAX_TOP_K,
                            topP = 0.9,
                            temperature = 0.4,
                            seed = 17,
                        ),
                        maxOutputToken = MAX_OUTPUT_TOKENS,
                    ),
                ).use { conversation ->
                    conversation.sendMessage(prompt).contents.contents
                        .filterIsInstance<Content.Text>()
                        .joinToString(separator = "") { it.text }
                }.trim().also {
                    check(it.isNotBlank()) { "The local model returned an empty response" }
                }
            }
        }
    }

    private fun createInference(): Engine {
        val model = installer.installIfNeeded().getOrThrow()
        fun initialized(backend: Backend): Engine = Engine(
            EngineConfig(
                modelPath = model.absolutePath,
                backend = backend,
                maxNumTokens = MAX_CONTEXT_TOKENS,
                cacheDir = appContext.cacheDir.absolutePath,
            ),
        ).also(Engine::initialize)

        return runCatching { initialized(Backend.GPU()) }
            .recoverCatching { initialized(Backend.CPU()) }
            .getOrThrow()
    }

    override fun close() {
        inference?.close()
        inference = null
    }

    private companion object {
        const val MODEL_ASSET = "models/pa-manager.litertlm"
        const val MIN_MODEL_BYTES = 50L * 1024 * 1024
        const val MAX_PROMPT_CHARS = 12_000
        const val MAX_OUTPUT_TOKENS = 512
        const val MAX_TOP_K = 64
        const val MAX_CONTEXT_TOKENS = 4_096
    }
}
