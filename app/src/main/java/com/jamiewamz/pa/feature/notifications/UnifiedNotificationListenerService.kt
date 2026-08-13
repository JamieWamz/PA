package com.jamiewamz.pa.feature.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.jamiewamz.pa.PaApplication
import com.jamiewamz.pa.core.database.AggregatedNotificationEntity
import com.jamiewamz.pa.core.database.NotificationSource
import com.jamiewamz.pa.core.database.TransactionEntity
import com.jamiewamz.pa.feature.finance.TransactionParser
import java.nio.charset.StandardCharsets
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class UnifiedNotificationListenerService : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        if (!NotificationClassifier.isSupported(sbn.packageName)) return
        if (sbn.notification.flags and Notification.FLAG_ONGOING_EVENT != 0) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().clean()
        val sender = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?.toString()
            .clean()
            .ifBlank { title }
        val body = (
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)
            )?.toString().clean()
        if (title.isBlank() && body.isBlank()) return

        val source = NotificationClassifier.classify(sbn.packageName)
        val stableKey = "${sbn.packageName}:${sbn.key}"
        val parsed = if (source == NotificationSource.SMS) {
            TransactionParser.parse("$title $body")
        } else {
            null
        }
        val notification = AggregatedNotificationEntity(
            stableKey = stableKey,
            packageName = sbn.packageName,
            source = source,
            sender = sender.take(MAX_SENDER_LENGTH),
            title = title.take(MAX_TITLE_LENGTH),
            body = body.take(MAX_BODY_LENGTH),
            postedAt = sbn.postTime,
            capturedAt = System.currentTimeMillis(),
            isFinancial = parsed != null,
        )

        val container = (application as PaApplication).container
        serviceScope.launch {
            runCatching {
                val wasInserted = container.notificationRepository.store(notification)
                if (wasInserted && parsed != null) {
                    container.ledgerRepository.addIfAbsent(
                        TransactionEntity(
                            id = stableUuid(stableKey),
                            amountMinor = parsed.amountMinor,
                            currency = parsed.currency,
                            direction = parsed.direction,
                            counterparty = parsed.counterparty,
                            note = parsed.note,
                            occurredAt = sbn.postTime,
                            createdAt = System.currentTimeMillis(),
                            sourceNotificationKey = stableKey,
                        ),
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun String?.clean(): String = this
        ?.replace(Regex("\\s+"), " ")
        ?.trim()
        .orEmpty()

    private fun stableUuid(key: String): String = UUID.nameUUIDFromBytes(
        key.toByteArray(StandardCharsets.UTF_8),
    ).toString()

    private companion object {
        const val MAX_SENDER_LENGTH = 160
        const val MAX_TITLE_LENGTH = 240
        const val MAX_BODY_LENGTH = 4_000
    }
}

