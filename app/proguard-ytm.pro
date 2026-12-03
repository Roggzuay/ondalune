# GitHub build only (YouTube Music). NewPipe Extractor runs YouTube's player JavaScript in
# Rhino, which loads classes by reflection, and finds its date patterns by class name.
-keep class org.schabi.newpipe.extractor.** { *; }
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.**
-dontwarn javax.script.**
-dontwarn java.beans.**
-dontwarn jdk.dynalink.**
-dontwarn org.jsoup.**
