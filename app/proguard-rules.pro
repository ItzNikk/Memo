# Keep Kotlinx Serialization models for GitHub update metadata and backups
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.itznikk.memo.**$$serializer { *; }
-keepclassmembers class com.itznikk.memo.** {
    *** Companion;
}
-keepclasseswithmembers class com.itznikk.memo.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room & FTS
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# ONNX Runtime
-keep class ai.onnxruntime.** { *; }

# ML Kit
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
