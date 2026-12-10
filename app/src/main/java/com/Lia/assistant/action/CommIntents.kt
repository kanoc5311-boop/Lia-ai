package com.Lia.assistant.action

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import java.util.Locale

object CommIntents {
    fun hasCallPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
            PackageManager.PERMISSION_GRANTED

    fun call(number: String) = Intent(Intent.ACTION_CALL, Uri.fromParts("tel", number, null))

    fun dial(number: String) = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))

    fun sms(number: String, body: String): Intent =
        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number)))
            .putExtra("sms_body", body)

    /** wa.me needs a country code, so local numbers are converted using the SIM's country. */
    fun whatsApp(context: Context, number: String, body: String): Intent {
        val telephony = context.getSystemService(TelephonyManager::class.java)
        val country = telephony?.simCountryIso?.takeIf { it.isNotBlank() } ?: Locale.getDefault().country
        val e164 = PhoneNumberUtils.formatNumberToE164(number, country.uppercase(Locale.ROOT))
        val digits = (e164 ?: number).filter { it.isDigit() }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=${Uri.encode(body)}"))
        whatsAppPackage(context)?.let(intent::setPackage)
        return intent
    }

    fun whatsAppPackage(context: Context): String? = listOf("com.whatsapp", "com.whatsapp.w4b")
        .firstOrNull { context.packageManager.getLaunchIntentForPackage(it) != null }
}
