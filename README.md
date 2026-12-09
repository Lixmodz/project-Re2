<p align="center">
  <img src="docs/icon_512.png" width="144" alt="Project Raccoon icon" />
</p>

<h1 align="center">Project Raccoon</h1>

<p align="center"><strong>Resident Evil 2 for Android</strong><br>Play the PC version on your Android device.</p>

<p align="center">
  <a href="https://github.com/XHYN-PH/project-raccoon/releases/latest"><img src="https://img.shields.io/github/v/release/XHYN-PH/project-raccoon?label=Release&amp;color=green" alt="Latest release" /></a>
  <img src="https://img.shields.io/badge/Android-10%2B-green" alt="Android 10 or newer" />
  <img src="https://img.shields.io/badge/Architecture-ARM64--v8a-blue" alt="ARM64 architecture" />
  <img src="https://img.shields.io/badge/Graphics-DXVK%20%2F%20Vulkan-orange" alt="DXVK / Vulkan graphics" />
</p>

<p align="center">
  <a href="https://github.com/XHYN-PH/project-raccoon/releases/latest"><strong>Download</strong></a> ·
  <a href="https://discord.gg/C6x8ZXBjvg"><strong>Discord</strong></a> ·
  <a href="https://youtube.com/@xhyn_ph"><strong>YouTube</strong></a>
</p>

---

## Overview

Project Raccoon brings the PC version of **Resident Evil 2** to Android with a launcher, touch controls and controller support. It is based on work by [zwaetschge](https://github.com/zwaetschge) and enhanced by XHYN_PH.

> [!IMPORTANT]
> The download does not include the game. You need your PC copy of **Resident Evil 2 (2019)** on the **DirectX 11 non-RT** branch and its files to play.

Play with **touch controls or a controller**, choose your resolution and frame rate, and adjust settings from the launcher or quick settings drawer.

## Requirements

- An **ARM64 Android device** running **Android 10 or newer**.
- A Vulkan-capable GPU. Graphics-driver support varies by device.
- Your PC copy of **Resident Evil 2 (2019)** on the **DirectX 11 non-RT** branch, including re2.exe, re_chunk_000.pak, and the matching game files and patches.
- Enough free space for the game files and generated caches.

Compatibility and performance depend on your device, driver and graphics settings.

## Get started

1. Open **[Download](https://github.com/XHYN-PH/project-raccoon/releases/latest)** and install `ResidentEvil2-Android-Lazy-0.3.5.apk`.
2. Copy your PC game files to your device, or prepare them as a ZIP file.
3. Open the app and choose **Choose Folder** or **Choose Data Pack (ZIP)**. Select the folder or ZIP containing re2.exe, re_chunk_000.pak, and the matching game files and patches.
4. Wait for the import to finish, adjust settings if needed, and tap **Play**.

The first launch may take longer while the app prepares code and graphics caches.

## Screenshots

<p align="center">
  <img src="docs/screenshots/re2-police-station.png" width="48%" alt="Leon in the Raccoon City police station" />
  <img src="docs/screenshots/re2-engine-intro.png" width="48%" alt="RE Engine intro with Android touch controls" />
  <img src="docs/screenshots/re2-title-screen.png" width="48%" alt="Resident Evil 2 title screen with touch controls" />
  <img src="docs/screenshots/re2-gas-station.png" width="48%" alt="Claire outside the gas station with touch controls" />
  <img src="docs/images/android-gas-station-pad.jpg" width="48%" alt="Resident Evil 2 on Android" />
  <img src="docs/images/android-gas-station-flashlight.jpg" width="48%" alt="Resident Evil 2 on Android" />
</p>

## Help

If the game does not start, check that the selected folder contains the files listed above and that your device has enough free storage. For graphical problems, try the other renderer or adjust the graphics options. You can share the app's runtime log when asking for help in Discord.

<details>
<summary><strong>Developer information and building from source</strong></summary>

The public APK uses on-device recompilation and DXVK to translate graphics to Vulkan. A separate AOT build uses your PC game files during compilation.

See [DEVELOPMENT.md](DEVELOPMENT.md) for build commands and technical references.

</details>

## Credits

- **[zwaetschge](https://github.com/zwaetschge)** — original Android runtime and foundational port work.
- **XHYN_PH** — project modifications and enhancements.
- Open-source components retain their respective licenses; see [third-party notices](THIRD_PARTY_NOTICES.md).

*Resident Evil 2 belongs to its respective owners. This project is not affiliated with the game's creators.*
