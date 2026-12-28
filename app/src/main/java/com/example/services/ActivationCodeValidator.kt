package com.example.services

import java.security.MessageDigest
import java.util.Locale

/**
 * Offline cryptographic activation code validator for Yemen & Arab markets
 * where Google Play Billing payment methods may not be available.
 *
 * Format: SD2Y-XXXX-YYYY-ZZZZ
 * Where ZZZZ matches the first 4 uppercase hex chars of SHA-256("SMARTDEBT-YE-2026:SD2Y-XXXX-YYYY").
 */
object ActivationCodeValidator {

    private const val SALT = "SMARTDEBT-YE-2026"
    private const val ONE_YEAR_MILLIS = 365L * 24L * 60L * 60L * 1000L

    sealed interface ValidationResult {
        data class Valid(val expiresAt: Long) : ValidationResult
        data class Invalid(val messageAr: String) : ValidationResult
    }

    fun validate(rawInput: String): ValidationResult {
        val normalized = rawInput
            .trim()
            .uppercase(Locale.US)
            .replace(" ", "")

        val regex = Regex("^SD2Y-([A-Z0-9]{4})-([A-Z0-9]{4})-([A-F0-9]{4})$")
        val match = regex.matchEntire(normalized)
            ?: return ValidationResult.Invalid("صيغة الكود غير صحيحة. يجب أن تكون بهذا الشكل: SD2Y-XXXX-YYYY-ZZZZ")

        val part1 = match.groupValues[1]
        val part2 = match.groupValues[2]
        val providedSig = match.groupValues[3]
        val expectedSig = computeChecksum("SD2Y-$part1-$part2")

        return if (MessageDigest.isEqual(providedSig.toByteArray(), expectedSig.toByteArray())) {
            ValidationResult.Valid(expiresAt = System.currentTimeMillis() + ONE_YEAR_MILLIS)
        } else {
            ValidationResult.Invalid("كود التفعيل غير صالح أو منتهي. يرجى التحقق والمحاولة مرة أخرى.")
        }
    }

    internal fun computeChecksum(payload: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest("$SALT:$payload".toByteArray(Charsets.UTF_8))
        return hash.take(2).joinToString("") { "%02X".format(it) }
    }
}
