# STUDYxPANDA Admin - ProGuard / R8 rules
-keep class org.json.** { *; }
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*
-dontwarn org.json.**
