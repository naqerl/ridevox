#!/usr/bin/env bash
# Builds the official TinyASR Rust runtime for Android arm64-v8a and links a JNI
# shared library. Language packs are not bundled; the app downloads them later.
#
# Pinned source: https://github.com/dkaraush/tinyasr at c2e03f26442ab2e4b9e14c3919a85eede2f86d84
# Requires: rustc/cargo with target aarch64-linux-android, Android NDK, curl, tar.
set -euo pipefail

HERE="$(cd "$(dirname "$0")/.." && pwd)"
PIN="c2e03f26442ab2e4b9e14c3919a85eede2f86d84"
SRC="${TINYASR_SRC:-$HERE/.tinyasr-src}"
OUT="$HERE/app/src/main/jniLibs/arm64-v8a"
NDK="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}"
if [ -z "$NDK" ]; then
  SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/android-sdk}}"
  NDK="$(ls -d "$SDK"/ndk/* 2>/dev/null | sort | tail -1 || true)"
fi
if [ -z "$NDK" ] || [ ! -d "$NDK" ]; then
  echo "Android NDK not found. Set ANDROID_NDK_HOME." >&2
  exit 1
fi

HOST_TAG="linux-x86_64"
PREBUILT="$NDK/toolchains/llvm/prebuilt/$HOST_TAG"
CLANG="$PREBUILT/bin/aarch64-linux-android34-clang"
if [ ! -x "$CLANG" ]; then
  echo "NDK clang not found at $CLANG" >&2
  exit 1
fi

if [ ! -d "$SRC/.git" ]; then
  GIT_LFS_SKIP_SMUDGE=1 git clone --filter=blob:none --no-checkout https://github.com/dkaraush/tinyasr.git "$SRC"
  git -C "$SRC" fetch --depth 1 origin "$PIN"
  git -C "$SRC" checkout --force "$PIN"
fi
got="$(git -C "$SRC" rev-parse HEAD)"
if [ "$got" != "$PIN" ]; then
  echo "TinyASR checkout is $got, expected $PIN" >&2
  exit 1
fi

rustup target add aarch64-linux-android >/dev/null
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$CLANG"
export CC_aarch64_linux_android="$CLANG"
export AR_aarch64_linux_android="$PREBUILT/bin/llvm-ar"

(
  cd "$SRC"
  cargo build --release --features c-api --target aarch64-linux-android
)

LIB="$SRC/target/aarch64-linux-android/release/libtinyasr.a"
if [ ! -f "$LIB" ]; then
  echo "TinyASR static library was not produced." >&2
  exit 1
fi

mkdir -p "$OUT"
"$CLANG" -shared -fPIC -O2 \
  -I"$HERE/app/src/main/cpp" \
  -o "$OUT/libtinyasr_jni.so" \
  "$HERE/app/src/main/cpp/tinyasr_jni.c" \
  "$LIB" \
  -llog -ldl -lm \
  -Wl,-z,max-page-size=16384 \
  -Wl,--gc-sections

echo "wrote $OUT/libtinyasr_jni.so"
ls -lh "$OUT/libtinyasr_jni.so"
