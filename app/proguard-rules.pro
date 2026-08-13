# MediaPipe and SQLCipher both cross JNI boundaries.
-keep class com.google.mediapipe.** { *; }
-keep class net.zetetic.database.sqlcipher.** { *; }
-keepclasseswithmembernames class * { native <methods>; }

