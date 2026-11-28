# Keep Kotlinx Serialization models & generated serializers for local config + JSON backup/restore
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.clearhome.launcher.model.**$$serializer { *; }
-keepclassmembers class com.clearhome.launcher.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.clearhome.launcher.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.clearhome.launcher.model.** { *; }
