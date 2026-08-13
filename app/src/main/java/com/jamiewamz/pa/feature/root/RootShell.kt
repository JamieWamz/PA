package com.jamiewamz.pa.feature.root

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RootResult(
    val exitCode: Int,
    val output: String,
    val timedOut: Boolean,
) {
    val isSuccess: Boolean get() = !timedOut && exitCode == 0
}

class RootShell(
    private val timeoutSeconds: Long = 4,
) {
    suspend fun execute(command: RootCommand): RootResult = withContext(Dispatchers.IO) {
        val process = runCatching {
            ProcessBuilder("su", "-c", command.shell)
                .redirectErrorStream(true)
                .start()
        }.getOrElse { error ->
            return@withContext RootResult(
                exitCode = -1,
                output = error.message.orEmpty().take(MAX_OUTPUT_CHARS),
                timedOut = false,
            )
        }

        val completed = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
        if (!completed) {
            process.destroy()
            if (!process.waitFor(250, TimeUnit.MILLISECONDS)) process.destroyForcibly()
            return@withContext RootResult(exitCode = -1, output = "", timedOut = true)
        }

        RootResult(
            exitCode = process.exitValue(),
            output = process.inputStream.bufferedReader().use { it.readText() }
                .take(MAX_OUTPUT_CHARS)
                .trim(),
            timedOut = false,
        )
    }

    private companion object {
        const val MAX_OUTPUT_CHARS = 8_192
    }
}

