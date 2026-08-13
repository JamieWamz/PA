package com.jamiewamz.pa.feature.ai

import android.content.Context
import java.io.File

class AssetModelInstaller(private val context: Context) {
    fun installIfNeeded(): Result<File> = runCatching {
        val targetDirectory = File(context.noBackupFilesDir, "models").apply {
            check(exists() || mkdirs()) { "Unable to create private model directory" }
        }
        val target = File(targetDirectory, MODEL_FILE)
        if (target.isFile && target.length() >= MIN_MODEL_BYTES) return@runCatching target

        val temporary = File(targetDirectory, "$MODEL_FILE.installing")
        context.assets.open(ASSET_PATH).use { input ->
            temporary.outputStream().buffered().use { output -> input.copyTo(output) }
        }
        check(temporary.length() >= MIN_MODEL_BYTES) { "Bundled model is not a valid model file" }
        check(temporary.renameTo(target)) { "Unable to finalize private model installation" }
        target
    }

    private companion object {
        const val MODEL_FILE = "pa-manager.litertlm"
        const val ASSET_PATH = "models/$MODEL_FILE"
        const val MIN_MODEL_BYTES = 50L * 1024 * 1024
    }
}
