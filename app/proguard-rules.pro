# CARTAVIA ProGuard / R8 Rules (G0-G3)

# Preserve Annotations & Line Numbers
-keepattributes *Annotation*,SourceFile,LineNumberTable

# Kotlinx Serialization (DTOs, Journal snapshots, Type-safe Navigation routes)
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep,includedescriptorclasses class com.cartavia.app.data.local.** { *; }
-keep,includedescriptorclasses class com.cartavia.app.data.remote.** { *; }
-keep,includedescriptorclasses class com.cartavia.app.core.database.JournalDrawnCardSnapshot** { *; }
-keep,includedescriptorclasses class com.cartavia.app.presentation.navigation.CartaviaDestination** { *; }
-keepclassmembers class **$$serializer {
    static ** INSTANCE;
}
-keepclassmembers class * {
    *** Companion;
}

# Room Database, Entities, and DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep,includedescriptorclasses class com.cartavia.app.core.database.** { *; }
-dontwarn androidx.room.paging.**

# Hilt / Dagger DI
-keepclassmembers class * {
    @javax.inject.Inject <init>(...);
}
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# LiteRT-LM JNI & On-Device Runtime
-keep class com.google.ai.edge.litertlm.** { *; }
-dontwarn com.google.ai.edge.litertlm.**
-keepclasseswithmembernames class * {
    native <methods>;
}

# OkHttp / Okio optional platform classes
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
