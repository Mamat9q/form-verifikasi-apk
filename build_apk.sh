#!/usr/bin/env bash
set -euo pipefail

SDK=/opt/android-sdk
BT="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-34/android.jar"

rm -rf build
mkdir -p build/gen build/obj build/dex build/res_compiled

echo "[1/5] Compiling resources with aapt2..."
"$BT/aapt2" compile --dir res -o build/res_compiled/resources.zip
"$BT/aapt2" link \
  -o build/app-unsigned.apk \
  -I "$PLATFORM" \
  --manifest AndroidManifest.xml \
  --java build/gen \
  build/res_compiled/resources.zip

echo "[2/5] Compiling Java sources..."
javac -source 8 -target 8 \
  -classpath "$PLATFORM" \
  -d build/obj \
  build/gen/com/verifikasi/app/R.java \
  src/com/verifikasi/app/MainActivity.java

echo "[3/5] Converting bytecode to DEX with d8..."
"$BT/d8" --lib "$PLATFORM" --output build/dex $(find build/obj -name '*.class')

echo "[4/5] Packaging & aligning APK..."
cp build/app-unsigned.apk build/app-with-dex.apk
(cd build/dex && zip -q ../app-with-dex.apk classes.dex)
"$BT/zipalign" -f 4 build/app-with-dex.apk build/app-aligned.apk

echo "[5/5] Signing APK..."
if [ ! -f debug.keystore ]; then
  keytool -genkey -v -keystore debug.keystore \
    -storepass android -alias androiddebugkey -keypass android \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=VerifikasiApp,O=Dev,C=ID" >/dev/null 2>&1
fi
"$BT/apksigner" sign \
  --ks debug.keystore \
  --ks-pass pass:android \
  --key-pass pass:android \
  --out build/FormVerifikasi.apk \
  build/app-aligned.apk

"$BT/apksigner" verify build/FormVerifikasi.apk
ls -lh build/FormVerifikasi.apk
echo "SUCCESS: build/FormVerifikasi.apk siap dipasang!"
