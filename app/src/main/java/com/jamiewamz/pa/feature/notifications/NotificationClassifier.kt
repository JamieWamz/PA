package com.jamiewamz.pa.feature.notifications

import com.jamiewamz.pa.core.database.NotificationSource

object NotificationClassifier {
    private val smsPackages = setOf(
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.android.mms",
    )
    private val whatsappPackages = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
    )
    private val emailPackages = setOf(
        "com.google.android.gm",
        "com.microsoft.office.outlook",
        "com.samsung.android.email.provider",
        "com.fsck.k9",
    )

    fun classify(packageName: String): NotificationSource = when (packageName) {
        in smsPackages -> NotificationSource.SMS
        in whatsappPackages -> NotificationSource.WHATSAPP
        in emailPackages -> NotificationSource.EMAIL
        else -> NotificationSource.OTHER
    }

    fun isSupported(packageName: String): Boolean = classify(packageName) != NotificationSource.OTHER
}

