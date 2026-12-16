-keepattributes *Annotation*

# libtorrent4j talks to native code through JNI/SWIG.
-keep class org.libtorrent4j.** { *; }
-dontwarn org.libtorrent4j.**
