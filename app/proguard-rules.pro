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
-keepclassmembers class com.brink.podcast.** {
    *** Companion;
}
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

# Media3 (ExoPlayer & MediaSession)
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Ktor 3 Client & OkHttp / CIO / Android Engine
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn kotlinx.atomicfu.**
-dontwarn java.lang.instrument.**
-dontwarn sun.misc.Unsafe

# Coil 3 Image Loading
-keep class coil3.** { *; }
-dontwarn coil3.**

# Metro DI & AndroidX ViewModel
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class com.brink.podcast.di.** { *; }
-keep class dev.zacsweers.metro.** { *; }
-dontwarn dev.zacsweers.metro.**
