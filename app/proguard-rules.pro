# Keep app classes
-keep class com.soswatch.app.** { *; }

# CameraX
-keep class androidx.camera.** { *; }

# Location Services
-keep class com.google.android.gms.location.** { *; }

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }

# Keep data classes
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
