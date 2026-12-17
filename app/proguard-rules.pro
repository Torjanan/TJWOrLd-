# Play Store Release Optimization & ProGuard Rules for TJ CHATT

# Preserve Firestore data classes & annotations
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class com.torjanan.tjchatt.data.model.** { *; }
-keep class com.torjanan.tjchatt.data.model.** { *; }

# Keep Firebase & Credential Manager classes
-keepnames class com.google.firebase.firestore.** { *; }
-dontwarn com.google.errorprone.annotations.**

# Keep WebRTC native/JNI classes
-keep class org.webrtc.** { *; }
-dontwarn org.webrtc.**

# Strip verbose/debug/info/warn/error logging from release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}
