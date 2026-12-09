# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Keep Moshi-annotated simulation and persistence models/enums intact if R8 minification is enabled
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers @com.squareup.moshi.JsonClass class * { *; }
-keep class com.deathvalleyos.game.sim.** { *; }
-keep class com.deathvalleyos.game.state.** { *; }
-keep class com.deathvalleyos.game.ui.theme.ThemeMode { *; }

