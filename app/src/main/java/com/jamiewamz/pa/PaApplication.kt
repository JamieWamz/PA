package com.jamiewamz.pa

import android.app.Application
import com.jamiewamz.pa.core.work.AiWorkScheduler

class PaApplication : Application() {
    val container by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        AiWorkScheduler.schedule(this)
    }
}
