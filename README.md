<p align="center">
  <img src="docs/icon_512.png" width="128" alt="Resident Evil 2 Android Icon" />
</p>

# Resident Evil 2 — Android ARM64 (Clean-Room Lazy JIT & Self-Build AOT)

**[Deutsch (README.de.md)](README.de.md)**

A clean-room x86-64 → ARM64 recompilation runtime for **Resident Evil 2 / Biohazard RE:2** (PC Steam **DirectX 11 non-RT** branch, AppID `883710`) on Android — offering **both** a prebuilt 100% clean-room **Lazy JIT APK** and a reproducible **Self-Build ARM64 AOT APK** path (with automatic Lazy-JIT fallback). No Wine, no Box64, no x86 emulator, and **zero copyrighted game files** in this repository or release APK.

> **Legal Notice:** You must own a legal PC copy of *Resident Evil 2 / Biohazard RE:2* (Steam DX11 non-RT beta branch: `dx11_non-rt`). The APK contains only open-source engine/runtime code and compiles functions on-device from your own `re2.exe` into a persistent local cache.

## Android ARM64 Hardware Screenshots (AYN Odin3 · Adreno 830 & Galaxy Tab S8 Ultra · Adreno 730)

| Playable 3D Gas Station (`59.8 fps` · Odin3 720p Balanced) | MIZOIL Interior & Flashlight (`59.8 fps` · Odin3 720p Balanced) |
|---|---|
| ![Gas Station 3D Gameplay](docs/images/android-gas-station-3d.jpg) | ![Gas Station Flashlight Interior](docs/images/android-gas-station-flashlight.jpg) |

| Galaxy Tab S8 Ultra (`30.0 fps` locked · Adreno 730 · Turnip 26) | Native 720p High (`50.5 fps` · Odin3 4 GB Tex) |
|---|---|
| ![Tab S8 Ultra Gas Station 30 FPS](docs/images/android-tabs8u-gas-station-30fps.jpg) | ![Gas Station 720p High](docs/images/android-gas-station-high.jpg) |

| Verified `8.00 GB` VRAM & Graphics Settings | Bilingual Android Launcher (DE / EN) |
|---|---|
| ![Graphics VRAM Settings](docs/images/android-graphics-vram.jpg) | ![Android Launcher](docs/images/android-launcher-de.jpg) |

> **Hardware Verification (`v0.3.1`):**
> - **AYN Odin3 (Snapdragon 8 Elite · Adreno 830 · 16 GB RAM · Android 15):** **`59.7–59.8 fps`** at **720p Low**, **`58.9–59.8 fps`** at **720p Balanced** (Default: `3 GB` High textures, HBAO+, SSR, SSSS, Contact Shadows, `75–78%` GPU, `thermal=0`), **`55.6–56.4 fps`** at **900p Balanced** (`p99 19.0 ms`), and **`50.3–50.5 fps`** at **720p High** (`4 GB` textures, Native 100%).
> - **Samsung Galaxy Tab S8 Ultra (Snapdragon 8 Gen 1 · Adreno 730 · 8 GB RAM · Android 16):** **Locked `30.0 fps`** out of the box (`720p` `1280×800` Low · Interlaced · Auto **Mesa Turnip 26** Vulkan `1.4.335`) across **1,200 consecutive frames** in 2+ min continuous Gas Station gameplay (`p50 33.3 ms / p95 33.6 ms / max 35.0 ms`, `thermal_pwrlevel=0`, `3.48 GB` PSS, `0/1000` AAudio underruns, SD-card 23.5 GB PAK). See [port/RECOMP_STATUS.md](port/RECOMP_STATUS.md) for the full benchmark matrix.

## Architecture
- **On-Device Cranelift ARM64 Lazy JIT (`jit/`, `re2jit-v4`):** `iced-x86` decoder + Cranelift `0.138` ARM64 backend with automatic mega-function chunk splitting (`MAX_INSNS = 4096`), full live `XMM0–XMM15` NEON vectorization, inline `LOCK`/atomic RMW/CAS, fused `CMP`/`TEST` branches, ARM64 x86-TSO acquire/release ordering default ON (`SE64_JIT_TSO=3`), per-thread L1 `CodeTable` cache, W^X 4 MiB slabs, Win64 SEH (`eh64.c`), cross-frame `setjmp`/`longjmp`, and persistent disk code cache (auto-cleaning older cache versions).
- **Direct3D 11 → Vulkan (`gfx/dxvk/`, `gfx/hp_d3d11.cpp`):** DXVK-Native `1.9.2b` with mobile TBDR optimizations (`VK_ATTACHMENT_STORE_OP_NONE` read-only depth, opaque fullscreen `LOAD_OP_DONT_CARE`, subpass dependency narrowing, `NO_ROBUST`/`NO_INVPOS`, `d3d11.floatControls = False`, `d3d11.relaxedBarriers = True`, `dxgi.maxFrameLatency = 3`, precision monotonic `30/60 FPS` frame pacer, Adreno UMA `VK_EXT_memory_budget` fallback, mega-compute guard, zero-copy `ID3D11DeviceContext` fast paths, `libadrenotools` Auto-Turnip 26 on Adreno 6xx & legacy-Vulkan `< 1.3` Adreno 7xx + System on Adreno 7xx `>= 1.3`/8xx & Mali + Custom `.zip`/`.so` import).
- **Win64 Runtime (`runtime/src/`):** Big.LITTLE performance-core CPU reporting (`w64_reported_cpus()`), lock-free atomic+futex SRW locks, `H_EVENT`, and recursive `CRITICAL_SECTION`, real per-thread Win32 message queues (`PostThreadMessageW`), thread-safe `re2_config.ini` INI persistence (`game_overlay/` COW with `DirectX11` guard), RAM-aware `SetupDi`/`D3DKMT` VRAM reporting (`8.00 GB` on 12+ GB / `3.00 GB` on 8 GB), WASAPI 48 kHz stereo float → SDL3 AAudio, native XInput + Raw Input, and offline async `ISteamRemoteStorage014` saves in `Android/media/ch.plum.re2recomp/saves/`.
- **Storage, Presets & Lifecycle (`Launcher.java`, `Re2Activity.java`, `GameImporter.java`):** Automatically detects removable SD cards (`getExternalFilesDirs`) for the ~23.5 GB `re_chunk_000.pak`, supports SAF folder import, ZIP/ZIP64 packs, USB/SD copy, `Low / Balanced / High` presets, `540p / 720p / 900p / Native` scaling, isolated `:game` process for clean restarts without Force-Stop, and 1-Tap Copy Log.

## Required PC Files
Switch your Steam copy to the **`dx11_non-rt`** beta branch (DirectX 11, non-raytraced) and provide your PC folder containing at minimum:
- `re2.exe` (~150.7 MB, DX11 non-RT build)
- `re_chunk_000.pak` (~23.0 GB) + any `patch_*.pak` and `re2_config_default.ini`

## Building from Source (Docker — Linux, macOS & Windows/WSL2)

### Option A: Clean-Room Lazy JIT APK (Zero PC Game Files Needed)
```sh
./build.sh --lazy
```
Outputs a 16-KiB-aligned, v2+v3-signed clean-room ARM64 APK (`0` lifted symbols) to `out/ResidentEvil2-Android-Lazy-<version>.apk` alongside `out/SHA256SUMS.txt`.

### Option B: Self-Build ARM64 AOT APK (With Automatic Lazy-JIT Fallback)
Precompiles all `.pdata` functions of your legally owned `re2.exe` (~314,000 functions, streamed in `< 2 GB` host RAM) into an ASLR-safe relocatable ARM64 AOT bundle (`re2jit-v4-aarch64-aot-c<caps>-t3-<sha16>.bin`) embedded inside your personal APK — eliminating first-launch and in-game JIT compilation stutters while keeping full `re2jit-v4` Lazy-JIT fallback for any unharvested targets. **Never share or redistribute AOT APKs compiled from your game copy:**

```sh
# Portable ARMv8-A AOT (runs on every ARM64 Android device):
./build.sh --aot "/path/to/RESIDENT EVIL 2  BIOHAZARD RE2"
# Shorthand (folder, ZIP, or re2.exe):
./build.sh "/path/to/RESIDENT EVIL 2  BIOHAZARD RE2"

# Optional: enable ARMv8.1+ LSE/FP16/DotProd instructions for modern Snapdragon 8 Gen 1/2/3/Elite:
./build.sh --aot "/path/to/RESIDENT EVIL 2  BIOHAZARD RE2" --caps 7
```
Outputs a 16-KiB-aligned, v2+v3-signed personal APK to `out/ResidentEvil2-Android-AOT-<version>.apk` alongside `out/SHA256SUMS.txt`. Temporary `assets/aot/` files are removed automatically when the build exits so your checkout remains 100% clean-room.

Run the clean-tree check before committing:
```sh
python3 tools/audit_clean_tree.py
```

## License
Original runtime, JIT glue, Android launcher, and tools are licensed under the [MIT License](LICENSE). Third-party dependencies fetched at build time (`dxvk-native`, `SDL3`, `libadrenotools`, `Mesa Turnip`, `Cranelift`, `iced-x86`) retain their respective open-source licenses.
