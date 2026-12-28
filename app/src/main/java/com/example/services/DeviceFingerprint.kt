package com.example.services

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest

object DeviceFingerprint {

    private const val SALT = "SMARTDEBT-FP-2026"

    @SuppressLint("HardwareIds")
    fun get(context: Context): String {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.takeIf { it.isNotBlank() }

        val rawIdentifier = androidId
            ?: "${Build.MANUFACTURER}|${Build.BRAND}|${Build.MODEL}|${Build.DEVICE}"

        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$SALT:$rawIdentifier".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02X".format(it) }

        return "FP-${digest.substring(0, 4)}-${digest.substring(4, 8)}-${digest.substring(8, 12)}"
    }
}
