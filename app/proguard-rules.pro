# Add project specific ProGuard rules here.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*

# Kotlin Metadata (required by Moshi kotlin-reflect & Room KSP)
-keep class kotlin.Metadata { *; }

# Data Models, Moshi Codegen Adapters & WpFlexibleObjectAdapterFactory
-keep class com.tnblogspud.com.data.api.** { *; }
-keepclassmembers class com.tnblogspud.com.data.api.** { *; }
-keep class com.tnblogspud.com.data.api.WpFlexibleObjectAdapterFactory { *; }
-keep class com.tnblogspud.com.data.api.**JsonAdapter { *; }
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers @com.squareup.moshi.JsonClass class * { *; }
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class com.squareup.moshi.** { *; }
-keep class * extends com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
    public <init>(com.squareup.moshi.Moshi, java.lang.reflect.Type[]);
}
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Room Database Entities, DAOs & Generated Implementations
-keep class com.tnblogspud.com.data.db.** { *; }
-keepclassmembers class com.tnblogspud.com.data.db.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class com.tnblogspud.com.data.db.**_Impl { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**

# Retrofit & OkHttp
-keepclassmembers,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep class retrofit2.converter.moshi.** { *; }
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn okio.**

# Coil Image Loader
-keep class coil.** { *; }
-keep class coil.ImageLoaderFactory { *; }
-dontwarn coil.**

# Kotlin Coroutines
-dontwarn kotlinx.coroutines.**

# Firebase Cloud Messaging & Services
-keep class com.tnblogspud.com.service.BlogspudFirebaseMessagingService { *; }
-keep class com.google.firebase.messaging.** { *; }
-keep class * extends com.google.firebase.messaging.FirebaseMessagingService { *; }
-dontwarn com.google.firebase.**

# Google Mobile Ads (AdMob)
-keep class com.google.android.gms.ads.** { *; }
-keep interface com.google.android.gms.ads.** { *; }
-keep public class com.google.android.gms.ads.MobileAds { public *; }
-keep public class com.google.android.gms.ads.RequestConfiguration { public *; }
-keep public class com.google.android.gms.ads.nativead.** { public *; }
-keep public class com.google.android.gms.ads.appopen.** { public *; }
-keep public class com.google.android.gms.ads.interstitial.** { public *; }
-keep public class com.google.android.gms.ads.rewarded.** { public *; }

# AndroidX Compose & Lifecycle
-keep class androidx.lifecycle.ViewModel { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
