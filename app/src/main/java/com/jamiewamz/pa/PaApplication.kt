package com.jamiewamz.pa

import android.app.Application
import com.jamiewamz.pa.core.work.AiWorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class PaApplication : Application() {
    val container by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { AppContainer(this) }
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            container.settingsRepository.settings
                .map { it.dailyBriefingEnabled to it.dailyBriefingHour }
                .distinctUntilChanged()
                .collect { (enabled, hour) ->
                    AiWorkScheduler.configure(this@PaApplication, enabled, hour)
                }
        }
    }
}
