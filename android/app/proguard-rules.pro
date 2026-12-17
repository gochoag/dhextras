# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.dhextras.app.core.data.network.**$$serializer { *; }
-keepclassmembers class com.dhextras.app.core.data.network.** {
    *** Companion;
}
-keepclasseswithmembers class com.dhextras.app.core.data.network.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.dhextras.app.core.data.security.**$$serializer { *; }
-keepclassmembers class com.dhextras.app.core.data.security.** {
    *** Companion;
}
-keepclasseswithmembers class com.dhextras.app.core.data.security.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.dhextras.app.core.data.update.**$$serializer { *; }
-keepclassmembers class com.dhextras.app.core.data.update.** {
    *** Companion;
}
-keepclasseswithmembers class com.dhextras.app.core.data.update.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Strip verbose debug logs in release
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
