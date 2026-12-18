-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod

# Keep Kotlinx Serialization & Firebase AI models
-keep class com.nila.jarvis.core.model.** { *; }
-keep class com.nila.jarvis.ble.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
