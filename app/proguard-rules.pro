-repackageclasses 'x'
-allowaccessmodification
-renamesourcefileattribute S
-overloadaggressively

-keepattributes Signature,InnerClasses,EnclosingMethod,AnnotationDefault,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleTypeAnnotations
-keepattributes *Annotation*

-keep public class com.example.MainActivity
-keep public class com.example.RcApplication
-keep public class com.example.service.BackgroundWorkspaceService
-keep public class com.example.ui.components.OtpCopyActivity
-keep class com.example.data.model.** { *; }

-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

-keepclassmembers class com.example.ui.components.*JsBridge {
    public *;
}

-keepclassmembers class com.example.ui.components.*Bridge {
    public *;
}

-keep class androidx.lifecycle.ViewModel { *; }
-keep class androidx.lifecycle.AndroidViewModel { *; }
-keep public class * extends androidx.lifecycle.ViewModel { *; }
-keep public class * extends androidx.lifecycle.AndroidViewModel { *; }

-keep class retrofit2.** { *; }
-keepattributes *JavascriptInterface*
-keepattributes *Gson*, *Moshi*, *Serialization*
