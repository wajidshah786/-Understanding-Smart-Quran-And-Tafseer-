# R8 rules for the release build (isMinifyEnabled = true).

# Readable crash stack traces in Play Console / logcat
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# --- Moshi with KotlinJsonAdapterFactory (reflection) ---
# Moshi reads Kotlin metadata + constructor parameter names at runtime, so keep them for our JSON models.
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keep class kotlin.Metadata { *; }
-keep class com.example.data.remote.model.** { *; }
-keep class com.example.data.remote.api.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}

# --- Retrofit service interfaces (generic return types are read by reflection) ---
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# --- App data models / enums used by name (ScholarType.valueOf, saved settings, Room entities) ---
-keep class com.example.data.model.** { *; }
-keep class com.example.data.local.entity.** { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# OkHttp / Okio optional platform classes
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
