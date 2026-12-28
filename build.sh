#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SDK_DIR="${ANDROID_HOME:-/opt/android-sdk}"
BUILD_TOOLS="$SDK_DIR/build-tools/35.0.0"
PLATFORM_JAR="$SDK_DIR/platforms/android-35/android.jar"

BUILD_DIR="$PROJECT_DIR/build"
GEN_DIR="$BUILD_DIR/gen"
OBJ_DIR="$BUILD_DIR/obj"
DEX_DIR="$BUILD_DIR/dex"
OUT_APK="$BUILD_DIR/PulseWidgets-v1.0.1.apk"
KEYSTORE="$PROJECT_DIR/pulse-release.jks"
KEY_ALIAS="pulsewidgets"
KEY_PASS="pulsewidgets123"

rm -rf "$BUILD_DIR"
mkdir -p "$GEN_DIR" "$OBJ_DIR" "$DEX_DIR"

echo "[1/6] Compiling resources with aapt2..."
"$BUILD_TOOLS/aapt2" compile \
    --dir "$PROJECT_DIR/res" \
    -o "$BUILD_DIR/compiled_res.zip"

echo "[2/6] Linking resources and generating R.java..."
"$BUILD_TOOLS/aapt2" link \
    -I "$PLATFORM_JAR" \
    --manifest "$PROJECT_DIR/AndroidManifest.xml" \
    --java "$GEN_DIR" \
    --min-sdk-version 26 \
    --target-sdk-version 35 \
    --auto-add-overlay \
    -o "$BUILD_DIR/unaligned.apk" \
    "$BUILD_DIR/compiled_res.zip"

echo "[3/6] Compiling Java sources..."
mapfile -t JAVA_FILES < <(find "$PROJECT_DIR/src" "$GEN_DIR" -name "*.java" | sort)
javac \
    -source 11 \
    -target 11 \
    -encoding UTF-8 \
    -cp "$PLATFORM_JAR" \
    -d "$OBJ_DIR" \
    "${JAVA_FILES[@]}"

echo "[4/6] Converting bytecode to DEX with d8..."
mapfile -t CLASS_FILES < <(find "$OBJ_DIR" -name "*.class" | sort)
"$BUILD_TOOLS/d8" \
    --min-api 26 \
    --lib "$PLATFORM_JAR" \
    --output "$DEX_DIR" \
    "${CLASS_FILES[@]}"

echo "[5/6] Packaging and zipaligning APK..."
(
    cd "$DEX_DIR"
    zip -qj "$BUILD_DIR/unaligned.apk" classes.dex
)
"$BUILD_TOOLS/zipalign" -f -p 4 "$BUILD_DIR/unaligned.apk" "$BUILD_DIR/aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
    echo "    Generating signing keystore..."
    keytool -genkeypair \
        -keystore "$KEYSTORE" \
        -storetype PKCS12 \
        -alias "$KEY_ALIAS" \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -storepass "$KEY_PASS" \
        -keypass "$KEY_PASS" \
        -dname "CN=Pulse Widgets, O=PulseWidgets, C=IN" >/dev/null 2>&1
fi

echo "[6/6] Signing APK (v1 + v2 + v3)..."
"$BUILD_TOOLS/apksigner" sign \
    --ks "$KEYSTORE" \
    --ks-key-alias "$KEY_ALIAS" \
    --ks-pass "pass:$KEY_PASS" \
    --key-pass "pass:$KEY_PASS" \
    --v1-signing-enabled true \
    --v2-signing-enabled true \
    --v3-signing-enabled true \
    --out "$OUT_APK" \
    "$BUILD_DIR/aligned.apk"

echo "Done! Built signed APK:"
ls -lh "$OUT_APK"
