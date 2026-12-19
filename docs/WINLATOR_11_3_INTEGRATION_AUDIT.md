# Winlator 11.3.0 runtime integration audit

## Scope

This audit pins the upstream source corresponding to the official Winlator 11.3.0 release and checks whether its runtime can be treated as a drop-in Android library. It cannot: upstream is a complete Android application with a native runtime, packaged root filesystem, graphics backends, and lifecycle/UI code.

## Verified upstream version

- Main repository: https://github.com/brunodev85/winlator
- Release tag: `v11.3.0`
- Release published: 2026-12-10
- Official release APK asset: `Winlator_11.3.apk` (157,728,899 bytes; SHA-256 `5593adf02d807874fed7a734bdc90b9bbbdd85aae1f4403c38369f17799630dc`)
- The release notes mention Vortek swapchain/present-mode and pipeline improvements, VKD3D workarounds, and Gladio rendering fixes.

## Exact submodule pins from v11.3.0

| Component | Repository | Commit |
|---|---|---|
| Android app | https://github.com/brunodev85/winlator-app | `a030f552f452158a2db64fdb32b490fa19c0b48d` |
| Vortek | https://github.com/brunodev85/vortek | `b1730c5def9b575672e671aee11d79ae7adc63d1` |
| Gladio | https://github.com/brunodev85/gladio | `116c0d14dedbea3bd057f98f1db138bb1efe225e` |

Do not substitute each submodule's current `main` branch for these pinned commits.

## Runtime components confirmed in the app source

The app source identifies these runtime dependencies:
- Wine for Windows API compatibility.
- Box64 for x86-64 user-space translation.
- Mesa graphics paths including Turnip, Zink, and VirGL.
- DXVK and VKD3D for Direct3D translation.
- Android audio integration including ALSA/PulseAudio-related components.

The pinned app tree includes packaged runtime assets:
- `rootfs.tzst`: 65,265,218 bytes.
- `rootfs_patches.tzst`: 4,174,031 bytes.
- `box64-0.4.4.tzst`: 4,540,371 bytes.
- `turnip-26.2.0.tzst`: 2,659,862 bytes.
- `vortek-2.1.tzst`: 124,813 bytes.
- `gladio-1.1.tzst`: 107,293 bytes.

The Android app source also contains substantial Java and native C/C++ code for Wine installation/management, rootfs setup, Box64 configuration, renderer IPC, audio, and process handling. These pieces are not represented by a single reusable runtime API.

## Build compatibility observations

- Upstream app namespace/application ID: `com.winlator`.
- Upstream app compile SDK: 35; minimum SDK: 26.
- Upstream app uses Android Gradle Plugin 8.4.2, NDK 24.0.8215888, and CMake 3.22.1.
- MATRIX currently uses Kotlin Gradle DSL and its own Android host package. A direct copy of the upstream app module would collide in application identity and duplicate activity/application lifecycle responsibilities.
- Upstream app source declares LGPL-2.1. The main Winlator repository also declares LGPL-2.1. Third-party runtime components have their own licenses and notices; the app's top-level license does not automatically relicense every bundled dependency.

## MATRIX-specific compatibility evidence

The user reports that the exact supplied Windows game build launches and runs on a Xiaomi Pad 7 Pro using the official Winlator 11.3 app. This is a valuable device-level proof of compatibility, but the container configuration, graphics driver choice, game settings, and stability measurements have not yet been captured. It does not prove that MATRIX itself can launch the game.

The game files remain local and must not be committed to this repository.

## Recommended integration strategy

1. Keep MATRIX as the user-facing launcher and device/game profile layer.
2. Do not copy the full Winlator Android app module into MATRIX as a first step.
3. First reproduce the known-good Winlator 11.3 container configuration on the Pad 7 Pro and record its Wine version, Box64 version/preset, graphics driver/backend, DXVK/VKD3D versions, resolution, audio mode, and game launch behavior.
4. Build a small integration spike around a clearly defined runtime boundary: container preparation, executable launch, process status/logging, display surface handoff, audio, and input. Reuse upstream source only at pinned commits and preserve all license notices/source obligations.
5. Keep runtime payloads separate from the MATRIX APK initially. Provide an explicit runtime installation/import step and verify checksums and free storage before installation.
6. Test the same flow on the Infinix HOT 60i only after the Pad 7 Pro integration is stable; do not promise compatibility or a target FPS before device testing.

## Current status

- Upstream source/version and submodule commits: verified.
- Runtime payload and major component inventory: verified from source tree.
- Successful launch on Pad 7 Pro in official Winlator 11.3: user-reported.
- MATRIX runtime integration: not implemented.
- MATRIX launch of the game: not tested.
- Infinix HOT 60i compatibility: not tested.
