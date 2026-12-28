package com.example.services

import com.example.data.preferences.PremiumPlan
import java.security.MessageDigest
import java.util.Locale

/**
 * Offline cryptographic activation code validator for Yemen & Arab markets.
 *
 * Supported formats:
 * 1. Lifetime (no expiration): SDLF-XXXX-YYYY-ZZZZZZ
 *    Where ZZZZZZ matches the first 6 uppercase hex chars of SHA-256("SMARTDEBT-LIFE-2026:SDLF-XXXX-YYYY").
 *
 * 2. Legacy 1-year: SD2Y-XXXX-YYYY-ZZZZ
 *    Where ZZZZ matches the first 4 uppercase hex chars of SHA-256("SMARTDEBT-YE-2026:SD2Y-XXXX-YYYY").
 */
object ActivationCodeValidator {

    private const val LIFETIME_SALT = "SMARTDEBT-LIFE-2026"
    private const val YEARLY_SALT = "SMARTDEBT-YE-2026"
    private const val ONE_YEAR_MILLIS = 365L * 24L * 60L * 60L * 1000L
    private const val INVALID_MESSAGE = "الكود غير صحيح، تأكد منه وحاول مرة أخرى."

    sealed interface ValidationResult {
        data class Valid(
            val plan: PremiumPlan,
            val expiresAt: Long
        ) : ValidationResult

        data class Invalid(val messageAr: String) : ValidationResult
    }

    fun validate(rawInput: String): ValidationResult {
        val normalized = rawInput
            .trim()
            .uppercase(Locale.US)
            .replace(" ", "")
            .replace("–", "-")
            .replace("—", "-")
            .replace("ـ", "")

        // Check Lifetime code: SDLF-XXXX-YYYY-ZZZZZZ
        val lifetimeRegex = Regex("^SDLF-([A-Z0-9]{4})-([A-Z0-9]{4})-([A-F0-9]{6})$")
        lifetimeRegex.matchEntire(normalized)?.let { match ->
            val part1 = match.groupValues[1]
            val part2 = match.groupValues[2]
            val providedSig = match.groupValues[3]
            val expectedSig = computeHexDigest(LIFETIME_SALT, "SDLF-$part1-$part2", length = 6)

            return if (MessageDigest.isEqual(providedSig.toByteArray(), expectedSig.toByteArray())) {
                ValidationResult.Valid(plan = PremiumPlan.LIFETIME, expiresAt = 0L)
            } else {
                ValidationResult.Invalid(INVALID_MESSAGE)
            }
        }

        // Check Legacy 1-year code: SD2Y-XXXX-YYYY-ZZZZ
        val yearlyRegex = Regex("^SD2Y-([A-Z0-9]{4})-([A-Z0-9]{4})-([A-F0-9]{4})$")
        yearlyRegex.matchEntire(normalized)?.let { match ->
            val part1 = match.groupValues[1]
            val part2 = match.groupValues[2]
            val providedSig = match.groupValues[3]
            val expectedSig = computeHexDigest(YEARLY_SALT, "SD2Y-$part1-$part2", length = 4)

            return if (MessageDigest.isEqual(providedSig.toByteArray(), expectedSig.toByteArray())) {
                ValidationResult.Valid(
                    plan = PremiumPlan.CODE_1Y,
                    expiresAt = System.currentTimeMillis() + ONE_YEAR_MILLIS
                )
            } else {
                ValidationResult.Invalid(INVALID_MESSAGE)
            }
        }

        return ValidationResult.Invalid(INVALID_MESSAGE)
    }

    internal fun computeHexDigest(salt: String, payload: String, length: Int): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest("$salt:$payload".toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02X".format(it) }.take(length)
    }
}
