#!/usr/bin/env bash
# 函数图像字母工坊 · 命令行打包脚本
# 流程：aapt2 编译/链接资源 → ECJ 编译 Java → d8 生成 classes.dex → zipalign → apksigner 签名
#
# 依赖：JDK 11+、Android build-tools 34.x、Android 14 (API 34) 的 android.jar、ecj-3.29.0.jar
# 可通过环境变量指定工具位置（不设则自动从 ANDROID_HOME 或 ~/Android/Sdk 里找最新的一份）：
#   BT=/path/to/build-tools/34.0.0
#   AJAR=/path/to/platforms/android-34/android.jar
#   ECJ=/path/to/ecj-3.29.0.jar
# 签名：默认使用本目录下的 release.keystore，不存在时会自动生成一个自签名密钥库。
#   KS=/path/to/your.keystore  KS_ALIAS=funcletter  KS_PASS=你的密码  bash build.sh
set -euo pipefail

PROJ="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
BT="${BT:-$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1 || true)}"
AJAR="${AJAR:-$(ls "$SDK"/platforms/android-*/android.jar 2>/dev/null | sort -V | tail -1 || true)}"
ECJ="${ECJ:-$PROJ/tools/ecj-3.29.0.jar}"
OUT="${OUT:-$PROJ/build}"

[ -x "$BT/aapt2" ] || { echo "找不到 build-tools（请设置 BT 或 ANDROID_HOME）"; exit 1; }
[ -f "$AJAR" ]     || { echo "找不到 android.jar（请设置 AJAR 或 ANDROID_HOME）"; exit 1; }
[ -f "$ECJ" ]      || { echo "找不到 ecj-3.29.0.jar（请设置 ECJ，默认在 $PROJ/tools/ 下）"; exit 1; }

VC="$(grep -o 'android:versionCode="[0-9]*"' "$PROJ/AndroidManifest.xml" | grep -o '[0-9]*')"
VN="$(grep -o 'android:versionName="[^"]*"' "$PROJ/AndroidManifest.xml" | sed 's/.*="//;s/"//')"
echo "== 函数图像字母工坊 v$VN (versionCode $VC) =="

rm -rf "$OUT"; mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "== 1. aapt2 compile =="
"$BT/aapt2" compile --dir "$PROJ/res" -o "$OUT/res.zip"

echo "== 2. aapt2 link =="
"$BT/aapt2" link -I "$AJAR" --manifest "$PROJ/AndroidManifest.xml" \
  -R "$OUT/res.zip" -A "$PROJ/assets" --java "$OUT/gen" \
  --auto-add-overlay --min-sdk-version 24 --target-sdk-version 34 \
  --version-code "$VC" --version-name "$VN" \
  -o "$OUT/unaligned.apk"

echo "== 3. javac (ECJ) =="
java -jar "$ECJ" -source 1.8 -target 1.8 -nowarn -proc:none \
  -bootclasspath "$AJAR" -classpath "$AJAR:$OUT/gen" -d "$OUT/classes" \
  $(find "$OUT/gen" "$PROJ/src" -name '*.java')

echo "== 4. d8 =="
mapfile -t CLASSES < <(find "$OUT/classes" -name '*.class')
"$BT/d8" --release --min-api 24 --lib "$AJAR" --output "$OUT/dex" "${CLASSES[@]}"

echo "== 5. add classes.dex =="
cp "$OUT/unaligned.apk" "$OUT/withdex.apk"
(cd "$OUT/dex" && zip -q "$OUT/withdex.apk" classes.dex)

echo "== 6. zipalign =="
"$BT/zipalign" -f 4 "$OUT/withdex.apk" "$OUT/aligned.apk"

echo "== 7. keystore =="
KS="${KS:-$PROJ/release.keystore}"
KS_ALIAS="${KS_ALIAS:-funcletter}"
KS_PASS="${KS_PASS:-funcletter}"
if [ ! -f "$KS" ]; then
  echo "未找到密钥库，自动生成自签名密钥库：$KS（可用环境变量 KS / KS_PASS 指定自己的）"
  keytool -genkeypair -keystore "$KS" -storetype PKCS12 -alias "$KS_ALIAS" -keyalg RSA -keysize 2048 \
    -validity 10950 -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -dname "CN=FuncLetter, OU=Personal, O=Personal, C=CN" >/dev/null 2>&1
fi

echo "== 8. apksigner sign =="
"$BT/apksigner" sign --ks "$KS" --ks-key-alias "$KS_ALIAS" \
  --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out "$OUT/FuncLetter-v$VN.apk" "$OUT/aligned.apk"

echo "== 9. verify =="
"$BT/apksigner" verify --verbose --print-certs "$OUT/FuncLetter-v$VN.apk" | head -12
ls -la "$OUT/FuncLetter-v$VN.apk"