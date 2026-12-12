-dontwarn **
-keep class com.shahriar.mathbolt.MainActivity { *; }
-keep class com.shahriar.mathbolt.MainActivity$* { *; }
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_** { *; }
-keep class com.google.firebase.components.** { *; }
-keep class com.google.android.datatransport.** { *; }
-keepattributes Signature,Exceptions,InnerClasses,EnclosingMethod,*Annotation*
# NOTE: do NOT keep androidx.startup/emoji2/lifecycle-process: unused, and
# their missing deps (androidx.tracing, DefaultLifecycleObserver) crashed 1.1.0 launch.
-keep class androidx.core.content.FileProvider { *; }
-keep class androidx.exifinterface.** { *; }

# Tesseract JNI (ben+eng OCR) — native methods must keep names
-keep class com.googlecode.** { *; }
-keep class cz.adaptech.** { *; }

# sherpa-onnx JNI (offline Bengali ASR) — native methods must keep names
-keep class com.k2fsa.sherpa.onnx.** { *; }
-keep class kotlin.** { *; }
