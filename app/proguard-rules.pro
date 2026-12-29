# Preserve annotations, generic signatures, and nested class metadata for serialization & reflection
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod

# kotlinx.serialization runtime & generated serializers
-dontnote kotlinx.serialization.AnnotationsKt
-dontnote kotlinx.serialization.SerializationKt
-dontnote kotlinx.serialization.internal.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# App data models (explicit safeguard for release R8 builds)
-keep enum com.cdlmaster.app.data.model.** { *; }
-keep,includedescriptorclasses class com.cdlmaster.app.data.model.** { *; }
-keep,includedescriptorclasses class com.cdlmaster.app.data.model.**$$serializer { *; }
-keepclassmembers class com.cdlmaster.app.data.model.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

# kotlinx.coroutines service loaders and Android Main dispatcher
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.debug.**
-dontwarn java.lang.instrument.**
-dontwarn sun.misc.Signal*

# AndroidX DataStore Preferences & Protobuf reflection helpers
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-keep class androidx.datastore.preferences.protobuf.** { *; }
-dontwarn androidx.datastore.**

# Jetpack Compose runtime / lifecycle / navigation reflection safety
-keep class androidx.lifecycle.** { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-dontwarn androidx.compose.**
