# STUDYxPANDA - ProGuard / R8 rules
# Everything NOT listed here gets renamed (a, b, c...) and stripped if unused.
# These keep rules exist only for code the Android framework finds by name/reflection,
# which R8 cannot see is "used" by just reading the bytecode.

# Entry points declared in the manifest (Activities, Services) are already kept
# automatically by the Android Gradle plugin - no rule needed for those.

# WebView -> JavaScript bridge: methods called FROM the page's JS must survive
# obfuscation with their exact name, or window.App.xxx() calls in the page break.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# org.json: parsed with string keys at runtime (Store.java, Gate.java, admin app) -
# the class/method names themselves aren't reflected on, but keep them intact since
# they're a thin wrapper most of the app depends on and stripping saves almost nothing.
-keep class org.json.** { *; }

# Keep line numbers in crash stack traces (helps debugging a release build) without
# keeping full file names, so traces are useful but the source layout stays hidden.
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# Standard Android rules (enums, native methods, Parcelable CREATOR, annotations).
-keepclassmembers enum * { public static **[] values(); public static ** valueOf(java.lang.String); }
-keepclassmembers class * implements android.os.Parcelable { public static final android.os.Parcelable$Creator CREATOR; }
-keepattributes *Annotation*

-dontwarn org.json.**

# C++ guard library: JNI looks these up by exact name
-keep class com.studyxpanda.store.Native { native <methods>; }
