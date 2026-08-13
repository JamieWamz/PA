package com.jamiewamz.pa.feature.root

sealed interface RootCommand {
    val shell: String

    data object CheckAccess : RootCommand {
        override val shell = "id"
    }

    data class IsPackageRunning(val packageName: String) : RootCommand {
        init {
            requireValidPackage(packageName)
        }
        override val shell = "pidof $packageName"
    }

    data class ForceStop(val packageName: String) : RootCommand {
        init {
            requireValidPackage(packageName)
        }
        override val shell = "am force-stop $packageName"
    }

    data class SetSuspended(val packageName: String, val suspended: Boolean) : RootCommand {
        init {
            requireValidPackage(packageName)
        }
        override val shell = if (suspended) {
            "pm suspend --user 0 $packageName"
        } else {
            "pm unsuspend --user 0 $packageName"
        }
    }

    companion object {
        private val packagePattern = Regex("^[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)+$")

        fun requireValidPackage(packageName: String) {
            require(packagePattern.matches(packageName)) { "Invalid Android package name" }
        }
    }
}

