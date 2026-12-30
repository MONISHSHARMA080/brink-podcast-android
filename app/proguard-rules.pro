-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

-keep class com.brink.podcast.BrinkPodcastApplication { *; }
-keep class com.brink.podcast.MainActivity { *; }
-keep class com.brink.podcast.playback.PodcastPlaybackService { *; }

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

-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite {
    <fields>;
}

-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep class com.brink.podcast.data.source.local.**_Impl { *; }
-dontwarn androidx.room.paging.**

-dontwarn androidx.media3.**

-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn kotlinx.atomicfu.**
-dontwarn java.lang.instrument.**
-dontwarn sun.misc.Unsafe

-dontwarn coil3.**

-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-dontwarn dev.zacsweers.metro.**
