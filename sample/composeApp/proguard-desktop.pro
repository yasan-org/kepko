# JNA finds its own classes, fields and methods by name from native code.
-keep class com.sun.jna.** { *; }
# JNA maps libraries, structures and callbacks to native code by reflection.
-keep class * implements com.sun.jna.Library { *; }
-keep class * implements com.sun.jna.Callback { *; }
-keep class * extends com.sun.jna.Structure { *; }
-keep class * extends com.sun.jna.PointerType { *; }
