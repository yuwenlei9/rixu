#!/bin/bash
# 日序 Android APK 打包（无 Gradle：javac + d8 + aapt2 + zipalign + apksigner）
# 用法（在仓库根目录或 android/ 下均可）：
#   ANDROID_JAR=/path/to/android-36/android.jar \
#   BUILD_TOOLS=/path/to/build-tools \
#   KEYSTORE=/path/to/your.keystore \
#   KEYSTORE_PASSWORD_FILE=/path/to/keystore-password.txt \
#   bash android/build_apk.sh
# keystore-password.txt 两行：第 1 行 store 口令，第 2 行 key 口令。
# keystore 与口令文件绝不进仓库（见 .gitignore）；覆盖升级必须同包名同签名。
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?需要 ANDROID_JAR（android.jar 路径，API 36）}"
: "${BUILD_TOOLS:?需要 BUILD_TOOLS（aapt2/d8/zipalign/apksigner 所在目录）}"
: "${KEYSTORE:?需要 KEYSTORE（签名 keystore 路径，勿放进仓库）}"
: "${KEYSTORE_PASSWORD_FILE:?需要 KEYSTORE_PASSWORD_FILE（两行口令文件，勿放进仓库）}"
PW=$(head -1 "$KEYSTORE_PASSWORD_FILE")
KPW=$(tail -1 "$KEYSTORE_PASSWORD_FILE")
mkdir -p assets out/classes out/dex
# 唯一源 html 生成 Android 版 assets（只改平台开关，不改内容）
sed 's/const android = false;/const android = true;/' ../src/index.html > assets/index.html
javac -encoding UTF-8 -source 17 -target 17 -cp "$ANDROID_JAR" \
  -d out/classes $(find src -name '*.java')
"$BUILD_TOOLS/d8" --lib "$ANDROID_JAR" --output out/dex $(find out/classes -name '*.class')
"$BUILD_TOOLS/aapt2" compile --dir res -o out/compiled.zip
"$BUILD_TOOLS/aapt2" link -o out/unsigned.apk -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml -A assets out/compiled.zip
(cd out/dex && zip -q ../unsigned.apk classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 out/unsigned.apk out/aligned.apk
"$BUILD_TOOLS/apksigner" sign --v1-signing-enabled true --v2-signing-enabled true \
  --v3-signing-enabled true --ks "$KEYSTORE" --ks-pass "pass:$PW" \
  --key-pass "pass:$KPW" --out out/signed.apk out/aligned.apk
"$BUILD_TOOLS/apksigner" verify --verbose out/signed.apk
"$BUILD_TOOLS/aapt2" dump badging out/signed.apk | head -5
ls -l out/signed.apk
sha256sum out/signed.apk
