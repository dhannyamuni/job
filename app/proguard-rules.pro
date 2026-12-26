# Add project specific ProGuard rules here.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Data Models & Moshi Serialization
-keep class com.tnblogspud.com.data.api.** { *; }
-keepclassmembers class com.tnblogspud.com.data.api.** { *; }
-keep class com.tnblogspud.com.data.api.**JsonAdapter { *; }
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class com.squareup.moshi.** { *; }
-keep class * extends com.squareup.moshi.JsonAdapter { *; }

# Room Database Entities and DAOs
-keep class com.tnblogspud.com.data.db.** { *; }
-keepclassmembers class com.tnblogspud.com.data.db.** { *; }
-keep class androidx.room.RoomDatabase { *; }

# Retrofit & OkHttp
-keepattributes Signature
-keepattributes *Annotation*
-keepclassmembers,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn retrofit2.**

# Coil Image Loader
-dontwarn coil.**

# Kotlin Coroutines
-dontwarn kotlinx.coroutines.**

# Firebase
-dontwarn com.google.firebase.**

# Google Mobile Ads (AdMob)
-keep class com.google.android.gms.ads.** { *; }
-keep interface com.google.android.gms.ads.** { *; }

# AndroidX Compose & Lifecycle
-keep class androidx.lifecycle.ViewModel { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

