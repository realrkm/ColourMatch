# ColourMatch R8 / ProGuard Rules

# Keep @Serializable models & generated serializers for kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.colourmatch.app.data.model.**$$serializer { *; }
-keepclassmembers class com.colourmatch.app.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.colourmatch.app.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room entities and database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep Hilt / Dagger generated classes if referenced reflectively
-dontwarn dagger.hilt.**
