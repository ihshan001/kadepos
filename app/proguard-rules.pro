# R8 rules for Arro-POS.
#
# R8 is ON for release (see app/build.gradle.kts). That matters for the frame
# budget, not just APK size: the 60/90fps target is measured on a release build,
# and an unshrunk release carries code paths and reflective lookups that never
# run in the hot path but still cost class-loading time at first paint.
#
# Keep line numbers for readable crash reports — costs a few KB, worth it.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# --- Kotlin metadata -------------------------------------------------------
# Compose and Room both reflect over Kotlin metadata.
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**

# --- Room ------------------------------------------------------------------
# Entities are read by generated code; keep their fields addressable.
-keep class com.example.data.model.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase { <init>(); }
-dontwarn androidx.room.paging.**

# --- Moshi / Retrofit ------------------------------------------------------
# Moshi generates JsonAdapter classes by name at runtime.
-keep class **JsonAdapter { *; }
-keep @com.squareup.moshi.JsonQualifier interface *
-keepclasseswithmembers class * {
    @com.squareup.moshi.* <methods>;
}
-keepclassmembers class kotlin.Metadata { public <methods>; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**

# --- RevenueCat ------------------------------------------------------------
# The SDK is reflection-heavy around Play Billing and its own models.
-keep class com.revenuecat.purchases.** { *; }
-dontwarn com.revenuecat.purchases.**

# --- Google Play Billing ---------------------------------------------------
-keep class com.android.billingclient.** { *; }
-dontwarn com.android.billingclient.**

# --- Google Sign-In / Credential Manager ----------------------------------
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.** { *; }
-dontwarn com.google.android.gms.**

# --- Compose ---------------------------------------------------------------
# Compose runtime keeps what it needs via its own consumer rules; these silence
# the remaining warnings that otherwise fail a warn-as-error build.
-dontwarn androidx.compose.**

# --- App ------------------------------------------------------------------
# Our own code is safe to shrink. Nothing in it is reflectively constructed.
-dontwarn com.example.**
