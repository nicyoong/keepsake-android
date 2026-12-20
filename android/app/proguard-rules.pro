# Keepsake release rules
-keep class com.keepsake.** { *; }
-dontwarn kotlinx.serialization.**
-dontwarn com.gemalto.jp2.**
-keepclassmembers enum * { public static final *; }
-keepclassmembers class * { @com.google.gson.annotations.SerializedName <fields>; }
