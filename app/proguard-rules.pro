# Keep Retrofit DTOs and Room models
-keepattributes Signature, *Annotation*
-keep class com.pixelai.app.data.remote.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
