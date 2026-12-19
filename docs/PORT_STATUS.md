# Port status and next gate

## Confirmed game package facts
- Eight split 7z volumes were joined; archive header and next-header CRC checks passed.
- The archive metadata lists 80 entries.
- The extracted executable is `ProjectAether-Win64-Shipping.exe` (133,291,008 bytes).
- PE inspection confirms PE32+ x86-64 (`Machine=0x8664`, optional-header magic `0x20b`).
- The extracted metadata/content files currently present in the inspection directory are:
  - `ProjectAether-Windows.utoc` (11,455,962 bytes)
  - `global.utoc` (662 bytes)
  - `ProjectAether-Windows.pak` (18,596,468 bytes)
  - `ProjectAether-Win64-Shipping.exe` (133,291,008 bytes)
- The archive metadata indicates an Unreal IoStore package. However, the large `.ucas` payload has NOT been extracted and verified as a local file yet.
- The package is a Windows x64 build. No Android executable, Android native libraries, or editable Unreal project/source have been identified.

## What this means
The current game files are not an Android build. The Windows EXE cannot be launched as a native Android app. A game-specific Android launcher can select and inspect the folder/ZIP, but actual gameplay requires a compatible execution path (for example, a suitable Windows compatibility runtime) or an Android build made from the original Unreal project/source. Feasibility and performance for this exact build are not yet established.

## Android app status
- Landscape Android application host.
- Folder and ZIP selection.
- Bounded folder scan and ZIP central-directory scan for `.exe`, `.utoc`, `.ucas`, and `.pak`.
- Gyroscope reading and basic device telemetry.
- 4 GB / 6 GB / 8 GB profile placeholders.
- No playable game runtime, no real in-game touch mapping, and no verified APK yet.

## Next technical gates
1. Complete extraction and verification of the large IoStore `.ucas` payload and inspect its metadata.
2. Identify the exact Unreal Engine build/version and graphics API requirements from the executable and package metadata.
3. Evaluate a game-specific Windows compatibility runtime on Android. Do not assume it will work until tested with this exact executable.
4. If compatibility is not viable, obtain the original Unreal project/source and build an Android target.

## Important limits
- The current folder/ZIP picker scans files; it does not extract or execute them.
- ZIP scanning temporarily copies the archive into app cache, so very large ZIPs may exceed available storage.
- Split 7z import is not implemented in the Android picker.
- Original game archives and copyrighted game payloads must stay out of this GitHub repository.
