#!/bin/sh
# Build and package the native Android LSFG 3.1 backend (Bloodframe).
# The user's own Lossless.dll is read at runtime; no DLL or game files are bundled.
set -eu
ROOT=$(cd "$(dirname "$0")/.." && pwd)
SDK=${ANDROID_SDK:-/sdk}
NDK=${ANDROID_NDK:-$SDK/ndk/27.3.13750724}
[ -d "$NDK" ] || NDK=$(ls -d "$SDK"/ndk/27.* 2>/dev/null | head -n1)
[ -d "$NDK" ] || { echo "Bloodframe: Android NDK 27.x not found" >&2; exit 1; }
CMAKE=${CMAKE:-$SDK/cmake/3.31.6/bin/cmake}
[ -x "$CMAKE" ] || CMAKE=$(command -v cmake)
NINJA=${NINJA:-$SDK/cmake/3.31.6/bin/ninja}
[ -x "$NINJA" ] || NINJA=$(command -v ninja)
PATH="$(dirname "$CMAKE"):$(dirname "$NINJA"):$PATH"
export PATH
command -v glslangValidator >/dev/null 2>&1 || {
  echo "Bloodframe: glslangValidator is required (install glslang-tools)" >&2; exit 1;
}

SRC="$ROOT/third_party/bloodframe"
OUT="$ROOT/build/bloodframe"
DEST="$ROOT/android/app/src/main/jniLibs/arm64-v8a"
ASSETS="$ROOT/android/app/src/main/assets/licenses"
PIN="f4ac713aef58d9403a136e179b3b0d163d85eb66"

mkdir -p "$ROOT/third_party" "$DEST" "$ASSETS"
if [ ! -d "$SRC/.git" ]; then
  git clone -q https://github.com/ducvd89/bloodframe.git "$SRC"
fi
git -C "$SRC" fetch -q origin "$PIN"
git -C "$SRC" checkout -q --detach "$PIN"
git -C "$SRC" submodule update -q --init -- thirdparty/pe-parse thirdparty/volk

"$SRC/build-android.sh" --ndk "$NDK" --api 30 --out "$OUT" --build-dir "$OUT/cmake" --jobs "${JOBS:-4}"
[ -s "$OUT/lib/libbloodframe.so" ] || { echo "Bloodframe build produced no libbloodframe.so" >&2; exit 1; }
[ -s "$NDK/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/libc++_shared.so" ] || {
  echo "Bloodframe: NDK libc++_shared.so not found" >&2; exit 1;
}
cp "$OUT/lib/libbloodframe.so" "$DEST/libbloodframe.so"
cp "$NDK/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/libc++_shared.so" "$DEST/libc++_shared.so"
cp "$OUT"/licenses/* "$ASSETS"/
printf '%s\n' "Bloodframe source: $PIN" "LSFG 3.1 backend; user's Lossless.dll is not bundled." > "$ASSETS/bloodframe-build.txt"
echo "Bloodframe ARM64 backend packaged:"
ls -lh "$DEST/libbloodframe.so" "$DEST/libc++_shared.so"
