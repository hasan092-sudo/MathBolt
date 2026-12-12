# Third-party libraries (not committed)

The binary AAR/JAR files are excluded from this repository. Download each
artifact below from Google Maven (https://dl.google.com/android/repository/addons_list-5.xml
/ https://maven.google.com) or Maven Central, and place the files in this
`libs/` folder with exactly these names before running `./build.sh`.

ML Kit text recognition (bundled model — this is what makes photo OCR work
fully offline) and its dependencies:
- text-recognition-16.0.1.aar — com.google.mlkit:text-recognition:16.0.1
- text-recognition-bundled-common-17.0.0.aar — com.google.mlkit:text-recognition-bundled-common:17.0.0
- play-services-mlkit-text-recognition-19.0.1.aar — com.google.android.gms:play-services-mlkit-text-recognition:19.0.1
- play-services-mlkit-text-recognition-common-19.1.0.aar — com.google.android.gms:play-services-mlkit-text-recognition-common:19.1.0
- vision-common-17.3.0.aar — com.google.mlkit:vision-common:17.3.0
- vision-interfaces-16.3.0.aar — com.google.mlkit:vision-interfaces:16.3.0
- common-18.11.0.aar — com.google.mlkit:common:18.11.0
- image-1.0.0-beta1.aar — com.google.mlkit:image:1.0.0-beta1

Google Play services / Firebase components used by ML Kit:
- play-services-base-18.5.0.aar — com.google.android.gms:play-services-base:18.5.0
- play-services-basement-18.4.0.aar — com.google.android.gms:play-services-basement:18.4.0
- play-services-tasks-18.2.0.aar — com.google.android.gms:play-services-tasks:18.2.0
- firebase-components-16.1.0.aar — com.google.firebase:firebase-components:16.1.0
- firebase-encoders-16.1.0.jar — com.google.firebase:firebase-encoders:16.1.0
- firebase-encoders-json-17.1.0.aar — com.google.firebase:firebase-encoders-json:17.1.0
- firebase-annotations-16.0.0.jar — com.google.firebase:firebase-annotations:16.0.0
- transport-api-2.2.1.aar — com.google.android.datatransport:transport-api:2.2.1
- transport-backend-cct-2.3.3.aar — com.google.android.datatransport:transport-backend-cct:2.3.3
- transport-runtime-2.2.6.aar — com.google.android.datatransport:transport-runtime:2.2.6

AndroidX / support:
- core-1.2.0.aar — androidx.core:core:1.2.0
- core-common-2.0.0.jar — androidx.arch.core:core-common:2.0.0
- core-runtime-2.0.0.aar — androidx.arch.core:core-runtime:2.0.0
- lifecycle-common-2.0.0.jar — androidx.lifecycle:lifecycle-common:2.0.0
- lifecycle-livedata-core-2.0.0.aar — androidx.lifecycle:lifecycle-livedata-core:2.0.0
- lifecycle-process-2.4.1.aar — androidx.lifecycle:lifecycle-process:2.4.1
- lifecycle-runtime-2.0.0.aar — androidx.lifecycle:lifecycle-runtime:2.0.0
- customview-1.0.0.aar — androidx.customview:customview:1.0.0
- documentfile-1.0.0.aar — androidx.documentfile:documentfile:1.0.0
- emoji2-1.2.0.aar — androidx.emoji2:emoji2:1.2.0
- emoji2-views-helper-1.2.0.aar — androidx.emoji2:emoji2-views-helper:1.2.0
- exifinterface-1.0.0.aar — androidx.exifinterface:exifinterface:1.0.0
- localbroadcastmanager-1.0.0.aar — androidx.localbroadcastmanager:localbroadcastmanager:1.0.0
- startup-runtime-1.0.0.aar — androidx.startup:startup-runtime:1.0.0
- versionedparcelable-1.1.0.aar — androidx.versionedparcelable:versionedparcelable:1.1.0
- annotation-1.0.0.jar — androidx.annotation:annotation:1.0.0
- collection-1.0.0.jar — androidx.collection:collection:1.0.0

Other:
- kotlin-stdlib-1.7.10.jar — org.jetbrains.kotlin:kotlin-stdlib:1.7.10
- failureaccess-1.0.1.jar — com.google.guava:failureaccess:1.0.1
- javax.inject-1.jar — javax.inject:javax.inject:1
- listenablefuture-9999.0-empty-to-avoid-conflict-with-guava.jar — com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava

Tesseract OCR (Bengali+English script reading, v1.3.0):
- tesseract4android-4.8.0.aar — cz.adaptech.tesseract4android:tesseract4android:4.8.0
  from JitPack (https://jitpack.io/cz/adaptech/tesseract4android/tesseract4android/4.8.0/tesseract4android-4.8.0.aar)
  Apache-2.0 (Tesseract/Leptonica). Native libs for arm64-v8a/armeabi-v7a/x86_64
  are copied into the APK by build.sh.
- tessdata/ben.traineddata (0.86 MB) + tessdata/eng.traineddata (4.1 MB) —
  tessdata_fast models from https://github.com/tesseract-ocr/tessdata_fast
  (Apache-2.0), bundled into APK assets; the app can also re-download them
  in Settings. After extraction they work fully offline.

Offline Bengali ASR (own voice pipeline, v1.4.0):
- lib-sherpa-onnx-6.25.21.aar — com.bihe0832.android:lib-sherpa-onnx:6.25.21
  from Maven Central (sherpa-onnx Android AAR, Apache-2.0). Native
  libsherpa-onnx-jni.so for arm64-v8a/armeabi-v7a/x86_64 copied by build.sh.
- lib-audio-6.25.12.aar — com.bihe0832.android:lib-audio:6.25.12 (sherpa dep)
- lib-file-6.24.18.aar, lib-utils-common-6.12.0.aar, lib-gson-6.25.12.aar,
  lib-log-6.10.0.aar, lib-android-6.10.0.aar, lib-android-os-6.12.0.aar,
  lib-request-6.12.0.aar, lib-thread-5.1.7.aar, lib-encrypt-6.23.0.aar
  — com.bihe0832.android transitive deps (Maven Central)
- gson-2.10.1.jar — com.google.code.gson:gson:2.10.1
- lib-onnx-6.16.7.aar — com.bihe0832.android:lib-onnx:6.16.7 (sherpa dep;
  carries libonnxruntime.so per ABI, copied into the APK by build.sh)
- annotations-13.0.jar — org.jetbrains:annotations:13.0
- Bengali voice model is NOT bundled: the app auto-downloads it once
  (~90 MB, encoder/decoder/joiner/tokens) from
  https://huggingface.co/alphacep/vosk-model-small-streaming-bn
  (Vosk Bengali streaming Zipformer, Apache-2.0), size-verifies each file,
  then works fully offline.
