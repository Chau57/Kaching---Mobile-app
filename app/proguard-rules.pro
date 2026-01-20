# Add project specific ProGuard rules here.
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *

# MPAndroidChart
-keep class com.github.mikephil.charting.** { *; }

# ML Kit
-keep class com.google.mlkit.** { *; }
