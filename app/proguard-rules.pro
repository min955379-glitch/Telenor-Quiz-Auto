# Fixes M28: keep app classes (accessed reflectively via manifest/R),
# but do not blanket-suppress every warning.
-keep class com.ibrahim.telenorquizauto.** { *; }
-dontwarn android.**
