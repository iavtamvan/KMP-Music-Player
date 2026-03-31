# Ktor
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.musicflow.**$$serializer { *; }
-keepclassmembers class com.musicflow.** { *** Companion; }
-keepclasseswithmembers class com.musicflow.** { kotlinx.serialization.KSerializer serializer(...); }

# SQLDelight
-keep class app.cash.sqldelight.** { *; }

# Media3
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Koin
-keep class org.koin.** { *; }

# Kamel
-keep class media.kamel.** { *; }

# Voyager
-keep class cafe.adriel.voyager.** { *; }

# Data classes
-keep class com.musicflow.data.api.** { *; }
-keep class com.musicflow.util.** { *; }
