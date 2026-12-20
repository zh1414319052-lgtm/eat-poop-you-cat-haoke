# Keep @Serializable data models and custom serializers for R8/ProGuard
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class dev.develsinthedetails.eatpoopyoucat.data.**$$serializer { *; }
-keepclassmembers class dev.develsinthedetails.eatpoopyoucat.data.** {
    *** Companion;
}
-keepclasseswithmembers class dev.develsinthedetails.eatpoopyoucat.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class dev.develsinthedetails.eatpoopyoucat.data.UUIDSerializer { *; }
-keep class dev.develsinthedetails.eatpoopyoucat.data.DateSerializer { *; }

-keep,includedescriptorclasses class dev.develsinthedetails.eatpoopyoucat.lan.**$$serializer { *; }
-keepclassmembers class dev.develsinthedetails.eatpoopyoucat.lan.** {
    *** Companion;
}
-keepclasseswithmembers class dev.develsinthedetails.eatpoopyoucat.lan.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class dev.develsinthedetails.eatpoopyoucat.utilities.**$$serializer { *; }
-keepclassmembers class dev.develsinthedetails.eatpoopyoucat.utilities.** {
    *** Companion;
}
-keepclasseswithmembers class dev.develsinthedetails.eatpoopyoucat.utilities.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class dev.develsinthedetails.eatpoopyoucat.updates.**$$serializer { *; }
-keepclassmembers class dev.develsinthedetails.eatpoopyoucat.updates.** {
    *** Companion;
}
-keepclasseswithmembers class dev.develsinthedetails.eatpoopyoucat.updates.** {
    kotlinx.serialization.KSerializer serializer(...);
}
