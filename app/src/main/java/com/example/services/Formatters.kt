package com.example.services

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val moneyFormat = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd - hh:mm a", Locale.US)

    fun money(amount: Double, currency: String = ""): String {
        val formatted = moneyFormat.format(amount)
        return if (currency.isBlank()) formatted else "$formatted $currency"
    }

    fun quantity(qty: Double): String = moneyFormat.format(qty)

    fun date(epochMillis: Long?): String {
        if (epochMillis == null || epochMillis <= 0L) return "غير محدد"
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(dateFormatter)
    }

    fun dateTime(epochMillis: Long): String {
        if (epochMillis <= 0L) return "-"
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(dateTimeFormatter)
    }

    fun daysRemaining(targetMillis: Long): Long {
        val diff = targetMillis - System.currentTimeMillis()
        return diff / (1000L * 60L * 60L * 24L)
    }

    fun normalizePhoneForWhatsApp(rawPhone: String, defaultCountryCode: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return when {
            digits.startsWith("00") -> digits.removePrefix("00")
            digits.startsWith(defaultCountryCode) && digits.length >= 11 -> digits
            digits.startsWith("0") -> defaultCountryCode + digits.removePrefix("0")
            digits.length <= 9 -> defaultCountryCode + digits
            else -> digits
        }
    }
}
