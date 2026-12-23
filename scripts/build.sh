#!/usr/bin/env bash
# 无 Gradle 依赖的原生 Android 构建脚本（Android SDK command-line tools）
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SDK="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"
BT="$SDK/build-tools/34.0.0"
AJ="$SDK/platforms/android-34/android.jar"
JDK="${JAVA_HOME:-$HOME/jdk}"
export JAVA_HOME="$JDK"
export PATH="$JAVA_HOME/bin:$PATH"

OUT="${OUT_APK:-$ROOT/build/guangdong-interview-v2.2.2.apk}"
B="$ROOT/build"
rm -rf "$B/gen" "$B/classes" "$B/dex" "$B/unsigned.apk" "$B/aligned.apk" "$B/classes.txt" "$B/sources.txt"
mkdir -p "$B/gen" "$B/classes" "$B/dex"

echo "[1/6] 生成 R.java 并检查资源…"
"$BT/aapt" package -f -m -J "$B/gen" -M "$ROOT/app/src/main/AndroidManifest.xml" -S "$ROOT/app/src/main/res" -A "$ROOT/app/src/main/assets" -I "$AJ"

find "$B/gen" -name '*.java' > "$B/sources.txt"
find "$ROOT/app/src/main/java" -name '*.java' >> "$B/sources.txt"

echo "[2/6] 编译 Java 原生代码…"
javac -encoding UTF-8 --release 8 -cp "$AJ:$ROOT/libs/*" -d "$B/classes" @"$B/sources.txt"

echo "[3/6] 转换 DEX…"
"$BT/d8" --release --lib "$AJ" --output "$B/dex" $(find "$B/classes" -name '*.class') "$ROOT"/libs/*.jar

echo "[4/6] 打包资源、题库资产与 DEX…"
"$BT/aapt" package -f -M "$ROOT/app/src/main/AndroidManifest.xml" -S "$ROOT/app/src/main/res" -A "$ROOT/app/src/main/assets" -I "$AJ" -F "$B/unsigned.apk"
(cd "$B/dex" && zip -q -j ../unsigned.apk classes.dex)
if [ -d "$ROOT/app/src/main/jniLibs" ]; then
  rm -rf "$B/lib" && mkdir -p "$B/lib"
  cp -R "$ROOT/app/src/main/jniLibs/." "$B/lib/"
  (cd "$B" && zip -q -r unsigned.apk lib)
fi

echo "[5/6] 对齐 APK…"
"$BT/zipalign" -f 4 "$B/unsigned.apk" "$B/aligned.apk"

echo "[6/6] 签名 APK…"
if [[ -n "${KEYSTORE:-}" && -n "${KEY_ALIAS:-}" && -n "${KEYSTORE_PASS:-}" ]]; then
  "$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" --ks-pass "pass:$KEYSTORE_PASS" --key-pass "pass:${KEY_PASS:-$KEYSTORE_PASS}" --out "$OUT" "$B/aligned.apk"
  "$BT/apksigner" verify --verbose "$OUT" | head -8
else
  cp "$B/aligned.apk" "$OUT"
  echo "未提供 KEYSTORE 环境变量，输出未签名 APK：$OUT"
fi
ls -lh "$OUT"