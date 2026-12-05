#!/usr/bin/env bash
# 一键加固出包：R8 混淆压缩 -> 签名校验 -> 复制加固包 -> 生成校验信息。
# 用法：
#   ./scripts/harden-release.sh [输出目录]
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT_DIR="${1:-$ROOT_DIR/dist}"
APK_NAME="StarRailCheckin-2.31-code95-hardened.apk"

export JAVA_HOME="${JAVA_HOME:-/home/user/jdk-17.0.12+7}"
export ANDROID_HOME="${ANDROID_HOME:-/home/user/android-sdk}"
BUILD_TOOLS="$ANDROID_HOME/build-tools/36.0.0"

cd "$ROOT_DIR"

echo "[1/5] 编译 Release 加固包..."
./gradlew :app:assembleRelease --no-parallel --no-daemon -x lintVitalRelease -x lint

SRC_APK="$ROOT_DIR/app/build/outputs/apk/release/app-release.apk"
if [[ ! -f "$SRC_APK" ]]; then
  echo "未找到 Release APK: $SRC_APK" >&2
  exit 1
fi

echo "[2/5] 签名与对齐校验..."
"$BUILD_TOOLS/apksigner" verify --print-certs "$SRC_APK"
"$BUILD_TOOLS/zipalign" -c -v 4 "$SRC_APK" >/dev/null

mkdir -p "$OUT_DIR"
OUT_APK="$OUT_DIR/$APK_NAME"
cp -f "$SRC_APK" "$OUT_APK"

echo "[3/5] 生成校验信息..."
md5sum "$OUT_APK" | tee "$OUT_APK.md5"
sha256sum "$OUT_APK" | tee "$OUT_APK.sha256"
stat -c '%n %s bytes' "$OUT_APK"

echo "[4/5] 敏感串抽查（只查文本配置/资源/资产，DEX 字段名不视为泄露）..."
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT
unzip -q "$OUT_APK" -d "$TMP_DIR"
if find "$TMP_DIR" -type f \
  ! -name "*.dex" ! -name "*.webp" ! -name "*.png" ! -name "*.jpg" ! -name "*.so" \
  -print0 | xargs -0 grep -lniE "(ltoken|cookie_token|stoken|password|api_key|appsecret)=[A-Za-z0-9_.-]{12,}" \
  >/dev/null 2>&1; then
  echo "APK 内发现疑似敏感明文，请停止发布并排查。" >&2
  exit 1
fi

echo "[5/5] 完成：$OUT_APK"
