#!/usr/bin/env bash
# 色彩工坊 · 一键构建脚本
#
# 依赖：
#   - JDK 11 及以上（javac / keytool）
#   - Android SDK：platforms;android-34、build-tools;34.0.0（其他版本会自动探测）
#
# 用法：
#   export ANDROID_HOME=/path/to/android-sdk
#   bash build.sh
#
# 产物：项目根目录下的 色彩工坊.apk

set -euo pipefail

# ---------- 定位 Android SDK ----------
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$SDK" ]; then
  for d in "$HOME/Android/Sdk" "$HOME/Library/Android/sdk" /opt/android-sdk; do
    if [ -d "$d" ]; then SDK="$d"; break; fi
  done
fi
if [ -z "$SDK" ] || [ ! -d "$SDK" ]; then
  echo "未找到 Android SDK，请先设置 ANDROID_HOME 环境变量。" >&2
  exit 1
fi
export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"

# ---------- 选择 build-tools 与 platform ----------
pick() { # pick <目录> <格式>：取版本号最大的那一项
  local dir="$1" pattern="$2"
  [ -d "$dir" ] || return 1
  ls -1 "$dir" 2>/dev/null | grep -E "$pattern" | sort -V | tail -1
}

BT_VER="$(pick "$SDK/build-tools" '^(3[0-9]|2[5-9])\..*' || true)"
PLAT_API="$(pick "$SDK/platforms" '^android-[0-9]+$' || true)"
if [ -z "$BT_VER" ] || [ -z "$PLAT_API" ]; then
  echo "缺少构建组件。请通过 sdkmanager 安装：" >&2
  echo "  sdkmanager \"platforms;android-34\" \"build-tools;34.0.0\"" >&2
  exit 1
fi
BT="$SDK/build-tools/$BT_VER"
AJAR="$SDK/platforms/$PLAT_API/android.jar"
TARGET_API="${PLAT_API#android-}"

HERE="$(cd "$(dirname "$0")" && pwd)"
cd "$HERE"

rm -rf build gen classes dex
mkdir -p build gen classes dex

echo "[1/6] 编译资源 (aapt2 compile)..."
"$BT/aapt2" compile --dir res -o build/res.zip

echo "[2/6] 链接资源与生成 R.java (aapt2 link)..."
"$BT/aapt2" link -o build/base.apk -I "$AJAR" \
  --manifest AndroidManifest.xml \
  --java gen --min-sdk-version 21 --target-sdk-version "$TARGET_API" \
  build/res.zip

echo "[3/6] 编译 Java..."
find gen src -name '*.java' > build/sources.txt
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options \
  -cp "$AJAR" -d classes @build/sources.txt 2> build/javac.log || {
  grep -v 'bootstrap class path' build/javac.log >&2 || true
  exit 1
}
grep -v 'bootstrap class path' build/javac.log || true

echo "[4/6] 生成 DEX (d8)..."
find classes -name '*.class' > build/classes.txt
"$BT/d8" --lib "$AJAR" --output dex @build/classes.txt

echo "[5/6] 打包 APK..."
cp build/base.apk build/unsigned.apk
(cd dex && zip -q ../build/unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk

echo "[6/6] 签名 (apksigner)..."
# 使用本地调试签名：固定保存在 keystore/debug.jks（已被 .gitignore 忽略），
# 首次构建自动生成；之后每次构建沿用同一密钥，新版本可直接覆盖安装。
KS="$HERE/keystore/debug.jks"
mkdir -p "$HERE/keystore"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -v -keystore "$KS" -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Color Studio Debug,O=Android,C=CN" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --out "$HERE/色彩工坊.apk" build/aligned.apk

"$BT/apksigner" verify --verbose "$HERE/色彩工坊.apk" | head -8
echo "构建完成：$HERE/色彩工坊.apk ($(du -h "$HERE/色彩工坊.apk" | cut -f1))"
