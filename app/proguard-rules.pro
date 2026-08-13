# LiteRT-LM and SQLCipher both cross JNI boundaries.
-keep class com.google.ai.edge.litertlm.** { *; }
-keep class net.zetetic.database.sqlcipher.** { *; }
-keepclasseswithmembernames class * { native <methods>; }
