package com.jamiewamz.pa.feature.root

class RootAutomationManager(
    private val ownPackageName: String,
    private val shell: RootShell,
) {
    suspend fun hasRootAccess(): Boolean {
        val result = shell.execute(RootCommand.CheckAccess)
        return result.isSuccess && "uid=0" in result.output
    }

    suspend fun isRunning(packageName: String): Boolean {
        validateTarget(packageName)
        return shell.execute(RootCommand.IsPackageRunning(packageName)).isSuccess
    }

    /**
     * Suspends selected third-party packages. If any command fails, already
     * suspended packages are restored before an error is returned.
     */
    suspend fun enableFocus(packageNames: Set<String>): Result<Unit> {
        val targets = packageNames.onEach(::validateTarget).sorted()
        val suspended = mutableListOf<String>()
        for (packageName in targets) {
            shell.execute(RootCommand.ForceStop(packageName))
            val result = shell.execute(RootCommand.SetSuspended(packageName, true))
            if (!result.isSuccess) {
                suspended.asReversed().forEach {
                    shell.execute(RootCommand.SetSuspended(it, false))
                }
                return Result.failure(
                    IllegalStateException("Root rejected focus restriction for $packageName"),
                )
            }
            suspended += packageName
        }
        return Result.success(Unit)
    }

    suspend fun disableFocus(packageNames: Set<String>): Result<Unit> {
        val failed = packageNames.onEach(::validateTarget).sorted().filter { packageName ->
            !shell.execute(RootCommand.SetSuspended(packageName, false)).isSuccess
        }
        return if (failed.isEmpty()) Result.success(Unit) else Result.failure(
            IllegalStateException("Could not restore: ${failed.joinToString()}")
        )
    }

    private fun validateTarget(packageName: String) {
        RootCommand.requireValidPackage(packageName)
        require(packageName != ownPackageName) { "PA cannot restrict itself" }
        require(packageName !in protectedPackages) { "Protected package cannot be restricted" }
        require(protectedPrefixes.none(packageName::startsWith)) {
            "System packages cannot be restricted"
        }
    }

    private companion object {
        val protectedPackages = setOf(
            "com.google.android.packageinstaller",
            "com.samsung.android.app.launcher",
            "com.topjohnwu.magisk",
        )
        val protectedPrefixes = setOf("android", "com.android.")
    }
}
