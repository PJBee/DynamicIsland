# الخدمات والأكتيفيتي والـ Receivers محفوظة تلقائيًا من المانيفست.
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# كود التطبيق نفسه صغير: نحافظ عليه كامل عشان R8 ميكسرش الخدمات والكولباكس
-keep class com.mohamed.dynamicisland.** { *; }

# كولباكس النظام (MediaController / Camera / Audio) اللي بتتنادى من Android
-keepclassmembers class * extends android.media.session.MediaController$Callback { *; }
-keepclassmembers class * extends android.hardware.camera2.CameraManager$AvailabilityCallback { *; }
-keepclassmembers class * extends android.hardware.camera2.CameraManager$TorchCallback { *; }
-keepclassmembers class * extends android.media.AudioManager$AudioRecordingCallback { *; }

-dontwarn org.jetbrains.annotations.**
