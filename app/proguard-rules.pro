# Retrofit & OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# Gson DTOs for Gemini API
-keep class com.voicefinance.app.data.remote.** { *; }

# Picovoice Porcupine JNI
-keep class ai.picovoice.porcupine.** { *; }
