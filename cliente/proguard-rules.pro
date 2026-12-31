# from moonlight/app/proguard-rules.pro; the app already has -dontobfuscate
-keep class com.limelight.** { *; }
-keep class sun.misc.Unsafe { *; }
-dontwarn java.nio.file.*
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn okio.**
-dontwarn javax.jmdns.impl.DNSCache
-dontwarn org.slf4j.**
