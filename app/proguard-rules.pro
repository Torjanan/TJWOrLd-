# Play Store Release Optimization & ProGuard Rules for TJ CHATT

# Preserve Firestore data classes & annotations
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class com.example.data.model.** { *; }
-keep class com.example.data.model.** { *; }

# Keep Firebase & Credential Manager classes
-keepnames class com.google.firebase.firestore.** { *; }
-dontwarn com.google.errorprone.annotations.**

# Keep WebRTC native/JNI classes
-keep class org.webrtc.** { *; }
-dontwarn org.webrtc.**
