# Cadence Podcast Player — R8 / ProGuard Rules

# Preserve source file names and line numbers for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Android App Components (Application, Activity, Media3 Foreground Service)
-keep class com.brink.podcast.BrinkPodcastApplication { *; }
-keep class com.brink.podcast.MainActivity { *; }
-keep class com.brink.podcast.playback.PodcastPlaybackService { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.brink.podcast.**$$serializer { *; }
-keepclasseswithmembers class com.brink.podcast.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# Room Database & Generated Implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep class com.brink.podcast.data.source.local.**_Impl { *; }
-dontwarn androidx.room.paging.**

# Media3 (ExoPlayer & MediaSession) — rely on Media3's bundled consumer R8 rules
-dontwarn androidx.media3.**

# Ktor 3 Client & OkHttp — rely on Ktor's bundled consumer R8 rules
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn kotlinx.atomicfu.**
-dontwarn java.lang.instrument.**
-dontwarn sun.misc.Unsafe

# Coil 3 Image Loading — rely on Coil's bundled consumer R8 rules
-dontwarn coil3.**

# Metro DI (compile-time) & AndroidX ViewModel
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-dontwarn dev.zacsweers.metro.**
