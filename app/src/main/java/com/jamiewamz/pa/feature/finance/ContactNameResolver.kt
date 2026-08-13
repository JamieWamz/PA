package com.jamiewamz.pa.feature.finance

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract.PhoneLookup
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ResolvedCounterparty(
    val displayName: String,
    val phoneNumber: String,
) {
    val ledgerLabel: String get() = "$displayName ($phoneNumber)"
}

fun interface CounterpartyResolver {
    suspend fun resolve(text: String): ResolvedCounterparty?
}

class ContactNameResolver(private val context: Context) : CounterpartyResolver {
    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CONTACTS,
    ) == PackageManager.PERMISSION_GRANTED

    override suspend fun resolve(text: String): ResolvedCounterparty? = withContext(Dispatchers.IO) {
        val phoneNumber = PhoneNumberCandidateExtractor.find(text) ?: return@withContext null
        if (!hasPermission()) return@withContext null

        runCatching {
            val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber))
            context.contentResolver.query(
                uri,
                arrayOf(PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val name = cursor.getString(
                    cursor.getColumnIndexOrThrow(PhoneLookup.DISPLAY_NAME),
                ).orEmpty().trim().take(MAX_NAME_LENGTH)
                name.takeIf(String::isNotBlank)?.let {
                    ResolvedCounterparty(it, phoneNumber.take(MAX_PHONE_LENGTH))
                }
            }
        }.getOrNull()
    }

    private companion object {
        const val MAX_NAME_LENGTH = 100
        const val MAX_PHONE_LENGTH = 32
    }
}

internal object PhoneNumberCandidateExtractor {
    private val phonePattern = Regex(
        """(?<!\d)(?:(?:\+?260|0)[79]\d(?:[\s-]?\d){7}|\+\d(?:[\s-]?\d){7,14})(?!\d)""",
    )

    fun find(text: String): String? = phonePattern.find(text)?.value
        ?.replace(Regex("""[\s-]"""), "")
}
