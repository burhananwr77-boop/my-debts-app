# ProGuard / R8 Rules for Smart Debt Notebook (com.burhan.smartdebt)

# Room Database
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Google Play Billing Library 6.x
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.android.billingclient.**

# AndroidX WorkManager
-keep class * extends androidx.work.Worker { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }

# AndroidX Biometric
-keep class androidx.biometric.** { *; }

# DataStore
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Kotlin Coroutines
-dontwarn kotlinx.coroutines.**

# App data models
-keep class com.example.data.local.** { *; }

# Strip verbose/debug/info logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
