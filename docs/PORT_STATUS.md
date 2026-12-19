# Port status and next gate

## Archive inspection
- The eight split 7z volumes were joined locally and opened successfully with libarchive.
- The archive contains 80 entries.
- The staged build is Windows x64: `ProjectAether-Win64-Shipping.exe` is a PE32+ x86-64 executable.
- The package uses Unreal Engine packaging conventions and IoStore containers: `.utoc` + `.ucas`, plus a small `.pak`.
- Main content container: `ProjectAether-Windows.ucas` (4,260,395,424 bytes).
- Project/runtime identifiers found: `ProjectAether`; the executable contains Unreal Engine runtime symbols and Windows-specific D3D/XAudio paths.
- No Android executable, Android libraries, Unreal project source, or editable project files were present in the archive listing.

## What this means
This is a cooked Windows build, not an Android build. The Windows executable and Windows-specific binaries cannot be used as the Android runtime. The cooked content may help identify and recover assets, but it does not replace the original Unreal project/source or an Android-capable build pipeline. The exact Unreal Engine version and whether the cooked assets can be reused on Android are not confirmed yet.

## Android foundation
- Landscape Android application host.
- Initial touch HUD placeholders and gyroscope reading.
- FPS/UI sampling, process memory, and Android thermal telemetry.
- 4 GB / 6 GB / 8 GB device profile placeholders.

## Not yet implemented or verified
- Original game runtime integration.
- Touch controls connected to a game engine.
- Real render-scale/quality controls or asset streaming.
- Verified FPS targets or a playable APK.
- Full archive payload integrity beyond the archive headers and successful metadata reads.

## Required next
1. Inspect the IoStore metadata and executable version information further to identify the engine/build.
2. Determine whether the user can provide the original Unreal project/source or an official Android build of this same project.
3. Only then choose a technically valid Android integration path. Do not upload the original game archive or copyrighted game payloads to this repository.


## Game source selection milestone
- Added Android Storage Access Framework selection for a game folder and a ZIP file.
- Added a bounded folder scan and ZIP central-directory scan for Windows executables and Unreal IoStore files (`.exe`, `.utoc`, `.ucas`, `.pak`).
- The UI reports detected file counts and whether an Unreal IoStore pair is present.
- This milestone identifies files only: it does not extract the ZIP, copy the game into app storage, execute the Windows EXE, or connect an Unreal runtime.
- ZIP inspection temporarily copies the selected archive into the app cache; very large ZIP files may exceed available storage. Split 7z archives are not supported by this picker yet.
