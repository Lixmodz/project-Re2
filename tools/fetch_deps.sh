#!/bin/sh
# Fetch the pinned third-party sources used by the build into third_party/ (never committed):
#   - dxvk-native (zlib, Direct3D 11 -> Vulkan) at tag native-1.9.2b
#   - SDL 3.2.12 (zlib, Android window/input/gamepad/audio)
#   - libadrenotools (BSD-2-Clause, custom Vulkan driver loader)
#   - Mesa Turnip v26.0.0-R8 GMEM (MIT, Adreno 6xx/7xx Vulkan driver)
set -e
ROOT=$(cd "$(dirname "$0")/.." && pwd)
TP=$ROOT/third_party

DXVK_REPO=https://github.com/Joshua-Ashton/dxvk-native.git
DXVK_TAG=native-1.9.2b

mkdir -p "$TP/dl"
cd "$TP"
get() { [ -s "$2" ] || curl -fsSL -o "$2" "$1"; }

# stb_vorbis is included by runtime/src/vorbis.c. Pin the upstream commit so
# clean CI builds always fetch the exact source expected by the runtime.
STB_COMMIT=6b5799bae8a1fe3792691ef4b72ae26434c3e799
mkdir -p "$TP/stb"
if [ ! -s "$TP/stb/stb_vorbis.c" ]; then
  echo "fetch stb_vorbis at $STB_COMMIT"
  get "https://raw.githubusercontent.com/nothings/stb/$STB_COMMIT/stb_vorbis.c" "$TP/stb/stb_vorbis.c"
fi
grep -q "Ogg Vorbis audio decoder" "$TP/stb/stb_vorbis.c" || {
  echo "error: fetched stb_vorbis.c is invalid" >&2
  rm -f "$TP/stb/stb_vorbis.c"
  exit 1
}

if [ ! -d dxvk-native/.git ]; then
  git clone -q --depth 1 --branch "$DXVK_TAG" "$DXVK_REPO" dxvk-native
  echo "dxvk-native $DXVK_TAG"
fi

if [ ! -d dxvk-gplall/.git ]; then
  git clone -q --depth 1 --branch GPLALL-master-2.6.9 https://github.com/Digger1955/dxvk-gplall.git dxvk-gplall
  echo "dxvk-gplall GPLALL-master-2.6.9"
fi

# DXVK's DirectX, Vulkan and SPIR-V headers are Git submodules. A normal
# shallow clone leaves these directories empty and silently falls back to the
# older Vulkan headers bundled with the Android NDK.
git -C dxvk-gplall submodule update --init --depth 1 \
  include/native/directx include/vulkan include/spirv
if [ ! -s dxvk-gplall/include/native/directx/d3dcommon.h ]; then
  echo "error: DXVK DirectX headers missing (d3dcommon.h)" >&2
  exit 1
fi
# Vulkan-Headers and SPIRV-Headers keep their own upstream include/
# directory inside each submodule. DXVK's Meson build adds these exact roots.
if [ ! -s dxvk-gplall/include/vulkan/include/vulkan/vulkan_core.h ]; then
  echo "error: DXVK Vulkan-Headers missing (include/vulkan/vulkan_core.h)" >&2
  exit 1
fi
if [ ! -s dxvk-gplall/include/spirv/include/spirv/unified1/spirv.h ]; then
  echo "error: DXVK SPIRV-Headers missing (include/spirv/unified1/spirv.h)" >&2
  exit 1
fi

[ -d SDL3-3.2.12 ] || {
  get https://github.com/libsdl-org/SDL/releases/download/release-3.2.12/SDL3-3.2.12.tar.gz dl/SDL3-3.2.12.tar.gz
  tar xzf dl/SDL3-3.2.12.tar.gz
}

if [ ! -f libadrenotools/CMakeLists.txt ]; then
  echo "fetch libadrenotools"
  git clone -q --depth 1 --recursive https://github.com/bylaws/libadrenotools.git libadrenotools
fi

if [ ! -f turnip/libvulkan_turnip.so ]; then
  echo "fetch Mesa Turnip v26.0.0-R8 GMEM"
  mkdir -p turnip
  TMPZIP=$(mktemp /tmp/turnip.XXXXXX.zip)
  if curl -fsSL -o "$TMPZIP" "https://github.com/K11MCH1/AdrenoToolsDrivers/releases/download/v26.0.0-rc08/Turnip_v26.0.0_R8_Gmem.zip"; then
    python3 -c 'import zipfile, sys; z=zipfile.ZipFile(sys.argv[1]); n=[x for x in z.namelist() if x.endswith(".so")][0]; open(sys.argv[2],"wb").write(z.read(n))' "$TMPZIP" turnip/libvulkan_turnip.so
  else
    echo "warning: could not fetch Turnip ZIP; building without bundled Turnip"
  fi
  rm -f "$TMPZIP"
fi

echo "third_party ready"
