package com.jamiewamz.pa

import android.app.Application

class PaApplication : Application() {
    val container by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { AppContainer(this) }
}

