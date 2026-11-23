# Lumio R8 / ProGuard Optimization Rules

# Keep Kotlinx Serialization Models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keepclassmembers class * {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}

# AndroidX Media3 / ExoPlayer rules
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Room Database rules
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Native JNI / Codec probes
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep Data Models in :core:model
-keep class org.lumio.core.model.** { *; }

# Google Cast Framework OptionsProvider
-keep class org.lumio.player.cast.LumioCastOptionsProvider { *; }
-keep class * implements com.google.android.gms.cast.framework.OptionsProvider { *; }

# Native Decoders
-keep class org.lumio.native.ffmpeg.** { *; }
-keep class org.jellyfin.media3.** { *; }
-keep class androidx.media3.decoder.ffmpeg.** { *; }

# Keep Media3 playback engine implementation, service, and internal processors
-keep class org.lumio.media.playback.media3.** { *; }
-keep interface org.lumio.media.playback.media3.** { *; }
-dontwarn org.lumio.media.playback.media3.**


