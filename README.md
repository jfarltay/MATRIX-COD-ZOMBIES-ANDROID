# MATRIX COD ZOMBIES ANDROID

A device-focused Android porting workspace for the user-supplied Call of Duty Zombies game files.

## Current phase
The Android host, touch-input, sensor, and performance layers are being prepared first. The supplied split archive (`call-of-duty-zombies.7z.001`–`.008`) still needs successful extraction and identification before a game-specific runtime can be implemented. This repository does **not** yet contain a playable game port or the original game data.

## Planned modules
- Android fullscreen host and lifecycle
- Touch HUD with configurable movement/look/action controls
- Gyroscope input abstraction
- FPS, frame-time, process-memory and thermal telemetry where Android exposes it
- 4 GB / 6 GB / 8 GB device profiles
- Renderer/runtime adapter selected after inspecting the actual game build

## Build
Open `android/` in Android Studio, or run `gradle :app:assembleDebug` with Android SDK 35 installed.

## Important
Do not commit proprietary game archives, executables, or extracted copyrighted assets. Keep game data local and load it at runtime where legally permitted.
