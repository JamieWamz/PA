package com.jamiewamz.pa.feature.notifications

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.BaseColumns
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.jamiewamz.pa.core.database.AggregatedNotificationEntity
import com.jamiewamz.pa.core.database.NotificationSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SmsImportSummary(
    val importedMessages: Int,
    val importedTransactions: Int,
    val alreadyIndexed: Int,
)

class SmsHistoryImporter(
    private val context: Context,
    private val ingestor: NotificationIngestor,
) {
    suspend fun importLatest(limit: Int = MAX_IMPORT_COUNT): SmsImportSummary =
        withContext(Dispatchers.IO) {
            require(limit in 1..MAX_IMPORT_COUNT) { "SMS import limit must be 1–$MAX_IMPORT_COUNT" }
            check(
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
                    PackageManager.PERMISSION_GRANTED,
            ) { "SMS permission is required" }

            var imported = 0
            var transactions = 0
            var alreadyIndexed = 0
            val projection = arrayOf(
                BaseColumns._ID,
                Telephony.TextBasedSmsColumns.ADDRESS,
                Telephony.TextBasedSmsColumns.BODY,
                Telephony.TextBasedSmsColumns.DATE,
            )
            val cursor = context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                null,
                null,
                Telephony.Sms.DEFAULT_SORT_ORDER,
            ) ?: error("The SMS provider did not return a result")

            cursor.use {
                val idIndex = it.getColumnIndexOrThrow(BaseColumns._ID)
                val addressIndex = it.getColumnIndexOrThrow(Telephony.TextBasedSmsColumns.ADDRESS)
                val bodyIndex = it.getColumnIndexOrThrow(Telephony.TextBasedSmsColumns.BODY)
                val dateIndex = it.getColumnIndexOrThrow(Telephony.TextBasedSmsColumns.DATE)
                while (it.moveToNext() && imported + alreadyIndexed < limit) {
                    val record = SmsImportRecord(
                        providerId = it.getLong(idIndex),
                        sender = it.getString(addressIndex).orEmpty(),
                        body = it.getString(bodyIndex).orEmpty(),
                        occurredAt = it.getLong(dateIndex),
                    )
                    val result = ingestor.ingest(
                        notification = SmsImportMapper.toNotification(record),
                        transactionText = record.body,
                    )
                    if (result.notificationInserted) imported++ else alreadyIndexed++
                    if (result.transactionInserted) transactions++
                }
            }
            SmsImportSummary(imported, transactions, alreadyIndexed)
        }

    private companion object {
        const val MAX_IMPORT_COUNT = 2_000
    }
}

internal data class SmsImportRecord(
    val providerId: Long,
    val sender: String,
    val body: String,
    val occurredAt: Long,
)

internal object SmsImportMapper {
    fun toNotification(
        record: SmsImportRecord,
        now: Long = System.currentTimeMillis(),
    ): AggregatedNotificationEntity {
        val sender = record.sender.replace(Regex("\\s+"), " ").trim().take(160)
        val occurredAt = record.occurredAt.takeIf { it > 0 } ?: now
        return AggregatedNotificationEntity(
            stableKey = "sms-history:${record.providerId}",
            packageName = "android.provider.Telephony",
            source = NotificationSource.SMS,
            sender = sender.ifBlank { "Unknown sender" },
            title = "Imported SMS",
            body = record.body.replace(Regex("\\s+"), " ").trim().take(4_000),
            postedAt = occurredAt,
            capturedAt = occurredAt,
            isRead = true,
        )
    }
}
