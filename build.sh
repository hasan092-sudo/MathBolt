#!/usr/bin/env bash
# MathBolt manual build (no Gradle): tests -> javac -> R8 -> aapt2 -> zipalign -> apksigner
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-$HOME/workspace/toolchain/jdk}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/workspace/toolchain/android-sdk}"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$ANDROID_HOME/build-tools/34.0.0"
AJAR="$ANDROID_HOME/platforms/android-34/android.jar"
OUT=build; rm -rf "$OUT"; mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/aar" "$OUT/assets" "$OUT/gen"

echo "== unit tests =="
javac -encoding UTF-8 -cp "$AJAR" -d "$OUT/test-classes" \
  src/com/shahriar/mathbolt/Solution.java src/com/shahriar/mathbolt/Expr.java \
  src/com/shahriar/mathbolt/PhysicsChem.java src/com/shahriar/mathbolt/Solver.java \
  src/com/shahriar/mathbolt/Formulas.java src/com/shahriar/mathbolt/Online.java \
  src/com/shahriar/mathbolt/Units.java src/com/shahriar/mathbolt/Constants.java \
  src/com/shahriar/mathbolt/OcrQuality.java src/com/shahriar/mathbolt/VoicePipeline.java src/com/shahriar/mathbolt/GraphEngine.java src/com/shahriar/mathbolt/MathExtras.java tests/TestMain.java
java -cp "$OUT/test-classes:$AJAR" TestMain > "$OUT/tests.txt"; tail -3 "$OUT/tests.txt"

echo "== unpack ML Kit / AndroidX AARs =="
CP="$AJAR"
: > "$OUT/consumer-rules.pro"
for aar in libs/*.aar; do
  name=$(basename "$aar" .aar)
  # Unused AndroidX startup/emoji/lifecycle-process: excluded deliberately.
  # Their unbundled deps (androidx.tracing.Trace, DefaultLifecycleObserver)
  # crashed 1.1.0 at launch via InitializationProvider. App needs none of them.
  case "$name" in startup-runtime-*|emoji2-*|lifecycle-process-*) echo "skip unused $name"; continue;; esac
  mkdir -p "$OUT/aar/$name"
  (cd "$OUT/aar/$name" && unzip -o -q "../../../$aar")
  [ -f "$OUT/aar/$name/classes.jar" ] && CP="$CP:$OUT/aar/$name/classes.jar"
  # nested jars inside AARs (e.g. emoji2 libs/repackaged.jar flatbuffer) MUST be
  # included — omitting them shipped missing classes in 1.1.0
  for nj in "$OUT/aar/$name"/libs/*.jar; do [ -f "$nj" ] && CP="$CP:$nj"; done
  [ -f "$OUT/aar/$name/proguard.txt" ] && cat "$OUT/aar/$name/proguard.txt" >> "$OUT/consumer-rules.pro" || true
  if [ -d "$OUT/aar/$name/assets" ]; then cp -r "$OUT/aar/$name/assets/." "$OUT/assets/"; fi
done
for jar in libs/*.jar; do CP="$CP:$jar"; done
echo "classpath jars: $(echo "$CP" | tr ':' '\n' | wc -l)"

mkdir -p "$OUT/assets/tessdata"
cp libs/tessdata/ben.traineddata libs/tessdata/eng.traineddata "$OUT/assets/tessdata/"
echo "== resources =="
"$BT/aapt2" compile --dir res -o "$OUT/res-app.zip"
RES_ZIPS="$OUT/res-app.zip"
EXTRA_PKGS=""
for d in "$OUT"/aar/*/; do
  if [ -d "$d/res" ]; then
    name=$(basename "$d")
    "$BT/aapt2" compile --dir "$d/res" -o "$OUT/res-$name.zip" 2>/dev/null || { echo "res compile failed: $name (skipping)"; continue; }
    RES_ZIPS="$RES_ZIPS $OUT/res-$name.zip"
    pkg=$(grep -o 'package="[^"]*"' "$d/AndroidManifest.xml" | head -1 | cut -d'"' -f2)
    [ -n "$pkg" ] && EXTRA_PKGS="$EXTRA_PKGS:$pkg"
  fi
done
EXTRA_PKGS=${EXTRA_PKGS#:}
echo "extra packages: $EXTRA_PKGS"
"$BT/aapt2" link $RES_ZIPS -o "$OUT/mathbolt-unsigned.apk" -I "$AJAR" \
  --manifest AndroidManifest.xml --min-sdk-version 26 --target-sdk-version 34 \
  --extra-packages "$EXTRA_PKGS" --java "$OUT/gen" -A "$OUT/assets" \
  --auto-add-overlay

echo "== compile app =="
find src "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -g:none -encoding UTF-8 -source 8 -target 8 -cp "$CP" -d "$OUT/classes" @"$OUT/sources.txt" 2>&1 | grep -v 'warning' | head -20 || true
test -f "$OUT/classes/com/shahriar/mathbolt/MainActivity.class"

echo "== dex (R8 shrink) =="
cat proguard-rules.pro "$OUT/consumer-rules.pro" > "$OUT/all-rules.pro"
R8_JAR="$ANDROID_HOME/cmdline-tools/latest/lib/r8.jar"
LIB_JARS=$(echo "$CP" | tr ':' '\n' | grep -v "$AJAR" | tr '\n' ' ')
java -Xmx2g -cp "$R8_JAR" com.android.tools.r8.R8 \
  --release --min-api 26 --lib "$AJAR" \
  --pg-conf "$OUT/all-rules.pro" \
  --output "$OUT/dex" $(find "$OUT/classes" -name '*.class') $LIB_JARS 2>&1 | tail -5
ls -lh "$OUT/dex"

echo "== package =="
cd "$OUT/dex" && zip -q ../mathbolt-unsigned.apk classes*.dex && cd ../..
for abi in arm64-v8a armeabi-v7a x86_64; do
  mkdir -p "$OUT/lib/$abi"
  cp "$OUT/aar/text-recognition-bundled-common-17.0.0/jni/$abi/"*.so "$OUT/lib/$abi/"
  # Tesseract (ben+eng OCR) native libs
  cp "$OUT/aar/tesseract4android-4.8.0/jni/$abi/"*.so "$OUT/lib/$abi/"
  # sherpa-onnx (offline Bengali ASR) + ONNX Runtime native libs
  cp "$OUT/aar/lib-sherpa-onnx-6.25.21/jni/$abi/"*.so "$OUT/lib/$abi/"
  cp "$OUT/aar/lib-onnx-6.16.7/jni/$abi/libonnxruntime.so" "$OUT/lib/$abi/"
done
cd "$OUT" && zip -q -r mathbolt-unsigned.apk lib && cd ..
"$BT/zipalign" -f 4 "$OUT/mathbolt-unsigned.apk" "$OUT/mathbolt-aligned.apk"
if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=MathBolt Debug,O=Shahriar,C=BD"
fi
"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
  --out "$OUT/MathBolt-1.5.0.apk" "$OUT/mathbolt-aligned.apk"
"$BT/apksigner" verify --verbose "$OUT/MathBolt-1.5.0.apk" > "$OUT/sign-verify.txt"; head -5 "$OUT/sign-verify.txt"
"$BT/aapt" dump badging "$OUT/MathBolt-1.5.0.apk" > "$OUT/badging.txt"; head -8 "$OUT/badging.txt"
ls -lh "$OUT/MathBolt-1.5.0.apk"
echo "== verify APK (components, missing classes, native libs) =="
python3 verify_apk.py "$OUT/MathBolt-1.5.0.apk"
