package com.Lia.assistant.action

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ContactResolver {
    private const val SCAN_LIMIT = 50

    sealed interface Result {
        data class Found(val name: String, val number: String) : Result
        object NoPermission : Result
        object NotFound : Result
    }

    suspend fun lookup(context: Context, query: String): Result = withContext(Dispatchers.IO) {
        val name = query.trim()
        if (name.isEmpty()) return@withContext Result.NotFound
        if (ContactRanking.looksLikeNumber(name)) return@withContext Result.Found(name, name)
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
        if (granted != PackageManager.PERMISSION_GRANTED) return@withContext Result.NoPermission

        val matches = mutableListOf<Result.Found>()
        context.contentResolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER),
            "${Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$name%"),
            Phone.DISPLAY_NAME,
        )?.use { cursor ->
            while (matches.size < SCAN_LIMIT && cursor.moveToNext()) {
                val found = cursor.getString(0) ?: continue
                val number = cursor.getString(1) ?: continue
                matches += Result.Found(found, number)
            }
        }
        matches.minByOrNull { ContactRanking.rank(name, it.name) } ?: Result.NotFound
    }
}
