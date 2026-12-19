# Windows runtime feasibility spike

## Candidate approach
The candidate is a Wine + Box64 based Android compatibility environment, similar in broad architecture to Winlator. Wine provides Windows API compatibility and Box64 translates x86-64 Linux user-space code; graphics translation and Android GPU drivers are separate requirements.

Reference implementation:
- https://github.com/brunodev85/winlator
- The upstream project describes itself as an Android app for running Windows x86_64 applications with Wine and Box86/Box64.
- Its source is licensed under LGPL-2.1. Any code reuse or fork must preserve the license obligations and notices.

## Why this is not yet an integrated runtime
- Winlator is a complete Android application and runtime environment, not a small Android library that can be called with one function.
- Integrating it means handling its native binaries, root filesystem/container setup, Wine prefix, graphics translation, audio, input, process lifecycle, and licensing.
- The game package is a cooked Windows x64 Unreal build. The presence of a PE32+ executable does not establish that Wine can run it.
- The game's exact Unreal version, DirectX feature level, required redistributables, and runtime behavior have not been confirmed.
- Android GPU driver support is device-dependent. The upstream Winlator documentation lists Vulkan and Adreno/Turnip-oriented requirements for its common configuration; other GPU paths are not guaranteed.

## Integration decision
Do not embed or redistribute a third-party runtime binary blindly. First run a controlled compatibility test with the exact game build on the target phone using a separately installed, properly licensed runtime distribution. Record:
1. Phone SoC, GPU, Vulkan version, and available RAM.
2. Whether the game process starts.
3. Whether the graphics backend initializes.
4. Whether the first game scene renders.
5. Audio, input, and thermal stability.

Only if those checks pass should MATRIX implement a game-specific runtime handoff or a legally compliant source integration. A native Android Unreal build from the original project/source remains the fallback.

## Current status
This is a feasibility plan only. MATRIX does not yet contain Wine, Box64, DXVK/VKD3D, a Windows root filesystem, or a working Windows game runtime. No claim of game launch or playable performance is made.
