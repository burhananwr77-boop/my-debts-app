package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

private val Context.dataStore by preferencesDataStore(name = "smart_debt_prefs")

enum class ThemeMode(val labelAr: String) {
    SYSTEM("تلقائي"),
    LIGHT("فاتح"),
    DARK("داكن")
}

enum class PremiumPlan(val labelAr: String) {
    FREE("الباقة المجانية"),
    MONTHLY("اشتراك شهري"),
    YEARLY("اشتراك سنوي"),
    LIFETIME("مدى الحياة"),
    CODE_1Y("كود تفعيل (سنة)")
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val shopName: String = "دفتر الديون الذكي",
    val shopPhone: String = "",
    val currency: String = "ر.ي",
    val pinHash: String = "",
    val pinSalt: String = "",
    val biometricEnabled: Boolean = false,
    val isPremiumFlag: Boolean = false,
    val premiumPlan: PremiumPlan = PremiumPlan.FREE,
    val premiumExpiresAt: Long = 0L,
    val notificationsEnabled: Boolean = true,
    val defaultOverdueDays: Int = 30,
    val lastBackupAt: Long = 0L,
    val countryDialCode: String = "967",
    val hasCompletedOnboarding: Boolean = false
) {
    val isPinEnabled: Boolean
        get() = pinHash.isNotEmpty()

    val isPremiumActive: Boolean
        get() {
            if (!isPremiumFlag) return false
            if (premiumPlan == PremiumPlan.LIFETIME) return true
            if (premiumExpiresAt == 0L) return true
            return System.currentTimeMillis() < premiumExpiresAt
        }
}

class AppPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val SHOP_PHONE = stringPreferencesKey("shop_phone")
        val CURRENCY = stringPreferencesKey("currency")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val IS_PREMIUM = booleanPreferencesKey("is_premium")
        val PREMIUM_PLAN = stringPreferencesKey("premium_plan")
        val PREMIUM_EXPIRES_AT = longPreferencesKey("premium_expires_at")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DEFAULT_OVERDUE_DAYS = intPreferencesKey("default_overdue_days")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val COUNTRY_DIAL_CODE = stringPreferencesKey("country_dial_code")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val themeMode = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
        val plan = runCatching {
            PremiumPlan.valueOf(prefs[Keys.PREMIUM_PLAN] ?: PremiumPlan.FREE.name)
        }.getOrDefault(PremiumPlan.FREE)

        UserSettings(
            themeMode = themeMode,
            shopName = prefs[Keys.SHOP_NAME] ?: "دفتر الديون الذكي",
            shopPhone = prefs[Keys.SHOP_PHONE] ?: "",
            currency = prefs[Keys.CURRENCY] ?: "ر.ي",
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            isPremiumFlag = prefs[Keys.IS_PREMIUM] ?: false,
            premiumPlan = plan,
            premiumExpiresAt = prefs[Keys.PREMIUM_EXPIRES_AT] ?: 0L,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            defaultOverdueDays = prefs[Keys.DEFAULT_OVERDUE_DAYS] ?: 30,
            lastBackupAt = prefs[Keys.LAST_BACKUP_AT] ?: 0L,
            countryDialCode = prefs[Keys.COUNTRY_DIAL_CODE] ?: "967",
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setShopInfo(name: String, phone: String, currency: String, dialCode: String) {
        context.dataStore.edit {
            it[Keys.SHOP_NAME] = name.trim().ifEmpty { "دفتر الديون الذكي" }
            it[Keys.SHOP_PHONE] = phone.trim()
            it[Keys.CURRENCY] = currency.trim().ifEmpty { "ر.ي" }
            it[Keys.COUNTRY_DIAL_CODE] = dialCode.filter { ch -> ch.isDigit() }.ifEmpty { "967" }
        }
    }

    suspend fun setPin(pin: String) {
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        val salt = Base64.getEncoder().encodeToString(saltBytes)
        val hash = hashPin(pin, salt)
        context.dataStore.edit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
        }
    }

    suspend fun clearPin() {
        context.dataStore.edit {
            it[Keys.PIN_SALT] = ""
            it[Keys.PIN_HASH] = ""
            it[Keys.BIOMETRIC_ENABLED] = false
        }
    }

    fun verifyPin(pin: String, settings: UserSettings): Boolean {
        if (!settings.isPinEnabled) return true
        val candidate = hashPin(pin, settings.pinSalt)
        return MessageDigest.isEqual(candidate.toByteArray(), settings.pinHash.toByteArray())
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDefaultOverdueDays(days: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_OVERDUE_DAYS] = days.coerceIn(1, 365) }
    }

    suspend fun setLastBackupAt(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_AT] = timestamp }
    }

    suspend fun setPremium(plan: PremiumPlan, expiresAt: Long) {
        context.dataStore.edit {
            it[Keys.IS_PREMIUM] = plan != PremiumPlan.FREE
            it[Keys.PREMIUM_PLAN] = plan.name
            it[Keys.PREMIUM_EXPIRES_AT] = expiresAt
        }
    }

    suspend fun clearPremium() {
        context.dataStore.edit {
            it[Keys.IS_PREMIUM] = false
            it[Keys.PREMIUM_PLAN] = PremiumPlan.FREE.name
            it[Keys.PREMIUM_EXPIRES_AT] = 0L
        }
    }

    suspend fun setOnboardingCompleted() {
        context.dataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = true }
    }

    companion object {
        const val FREE_CUSTOMER_LIMIT = 10

        private fun hashPin(pin: String, salt: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(salt.toByteArray(Charsets.UTF_8))
            val bytes = digest.digest(pin.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
