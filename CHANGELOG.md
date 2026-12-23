# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.1.0-beta.7] - 2026-12-24

### Added

- A Support category in the settings, with links to Discord, the bug tracker, Ko-fi and my other mods, plus a button that copies debug info for bug reports.

## [0.1.0-beta.6] - 2026-12-23

### Fixed

- "Track moving entities" now works on 1.8.9 with Argentum installed.

## [0.1.0-beta.5] - 2026-12-23

### Added

- Shader packs can check for `RESOWOLUTION_TEMPORAL` to turn off their own TAA while a ResOwOlution temporal upscaler runs. The README explains how.

### Fixed

- The game no longer crashes when a shader pack is on with Cera 1.3.2.
- Shadows in Complementary r5.8.1 and newer stay soft with a temporal upscaler on. They used to turn blocky because turning off the pack's TAA also turned off its soft shadow filter.

## [0.1.0-beta.4] - 2026-12-21

### Changed

- Picking FSR, XeSS or DLSS no longer downloads the upscaler's files. The settings say where the files come from and how big they are, and ResOwOlution only downloads them when you click Download. Files you already downloaded keep working.

## [0.1.0-beta.3] - 2026-12-20

### Changed

- Now needs Fabric Loader 0.19.5 or newer, or 0.20.1 or newer on 26.4.
- Now needs PolyCompose 3.2.1 or newer.

### Fixed

- Picking AMD FSR no longer crashes the game on Linux.

## [0.1.0-beta.2] - 2026-12-18

### Changed

- Now needs OneConfig 1.12.1 or newer.
- The 26.4 build now targets 26.4.1.

### Fixed

- The game no longer crashes at startup on Minecraft 26.4.1.

## [0.1.0-beta.1] - 2026-12-17

### Added

- Render scale from 25% to 200%, with the HUD and menus kept at full resolution.
- Nearest, bilinear, bicubic and Lanczos filters for stretching the world to fit the screen.
- Precise GUI scale from 0.5 to 8 in steps of 0.05.
- FSR 1 and NVIDIA Image Scaling filters on 1.21 and newer.
- Sharpening slider that works with every filter.
- Quality presets, from Ultra Quality to Ultra Performance, each showing its render scale like Quality (67%), plus a Native AA preset that keeps full resolution and uses TAA, FSR, XeSS or DLSS only to smooth edges.
- Dynamic resolution that holds a target frame rate within a render scale range you choose. When it can read GPU time, it lowers the resolution only when the GPU is the bottleneck, and holds when the CPU is. F3 shows what it is looking at.
- ResOwOlution TAA, a temporal upscaler that works on every supported version, with OpenGL and Vulkan.
- AMD FSR, Intel XeSS and NVIDIA DLSS on the Vulkan renderer: vanilla on 26.2 and newer, Polydium on 1.21.11 and 26.1, and VulkanMod on 1.21.11. DLSS needs the separate ResOwOlution DLSS add-on.
- AMD FSR 3.1 and 2.3 built into the mod for Linux, so they run there without AMD's runtime files. FSR 4 needs AMD's runtime, so the FSR version list greys it out on Linux.
- A TAA history filter setting. Fast reads the last frame once instead of five times, which helps on Macs and integrated graphics. Integrated graphics start on Fast.
- Iris shader pack support for temporal upscaling. The pack's own TAA and motion blur are turned off while it runs.
- Cera shader pack support on 1.8.9.
- Temporal upscalers keep your hand, particles, rain and snow, clouds, see-through blocks, moving pistons and opening chests crisp.
- OneConfig menus follow the precise GUI scale.
- Temporal upscalers track moving mobs, players and items so they stay crisp. You can turn this off with "Track moving entities".
- FSR version choice (Auto, FSR 4, 3.1 or 2.3) and DLSS preset choice (Auto, J, K, L or M).
- A ResOwOlution section in F3 with the render size, upscaler, tracked entities and GPU time for the upscaler (or the built-in TAA). On 1.21.11 and newer you can turn it on or off from the F3 options screen.
- Texture detail boost: block textures stay sharp when the world renders below your screen resolution.
- "Compare upscaling" keybind, unbound by default. It splits the screen into the plain stretched frame and the upscaled one.
- "Compare native and upscaled" keybind that freezes a full-resolution frame next to an upscaled one. Drag the divider to compare them.
- MineBench benchmarks, when MineBench is installed: one runs every upscaler at Native AA, Quality and Performance against the mod turned off, on still terrain and in flight, and records each upscaler's GPU time. Another shows what "Track moving entities" costs with 100 moving cows in view. A worst-case one runs TAA, FSR, XeSS and DLSS with rain and running pistons in view. Each runs at a fixed render distance and graphics setting, with an extra TAA case on Fabulous graphics.
- Works with Argentum's direct rendering on 1.8.9.
- Works with Argentum Extras' FXAA and other post effects on 1.8.9.
- A status card at the top of the settings page says what ResOwOlution is doing right now.
- A one-time message when your chosen upscaler can't run, saying what's used instead and how to fix it.
- Every upscaler keeps glowing outlines, the hand and the F3 crosshair sharp at lower render scales.
