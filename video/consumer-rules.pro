# youtubedl-android: يقرأ نتائج yt-dlp بـ Jackson عبر الانعكاس، ويفك بايثون بـ Commons Compress
-keep class com.yausername.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-keep class org.apache.commons.compress.archivers.zip.** { *; }
-keepattributes *Annotation*,EnclosingMethod,InnerClasses,Signature
-dontwarn java.beans.**
-dontwarn org.w3c.dom.bootstrap.**
# NewPipe Extractor: محرك Rhino وأنماط التواريخ تُحمَّل بالاسم
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.** { *; }
-keep class org.schabi.newpipe.extractor.timeago.patterns.** { *; }
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite { <fields>; }
-dontwarn org.mozilla.javascript.**
-dontwarn javax.script.**
-dontwarn jdk.dynalink.**
-dontwarn com.google.re2j.**
-dontwarn javax.annotation.**
-dontwarn org.jspecify.annotations.**
