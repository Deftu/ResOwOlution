# ResOwOlution

Render the world below or above your screen resolution, and set your GUI scale in small steps.

---

[![Discord Badge](https://raw.githubusercontent.com/intergrav/devins-badges/v2/assets/cozy/social/discord-singular_64h.png)](https://s.deftu.dev/discord)
[![Ko-Fi Badge](https://raw.githubusercontent.com/intergrav/devins-badges/v2/assets/cozy/donate/kofi-singular_64h.png)](https://s.deftu.dev/kofi)
[![Modrinth Badge](https://raw.githubusercontent.com/intergrav/devins-badges/v2/assets/cozy/available/modrinth_64h.png)](https://modrinth.com/mod/BBvmW7S6)
[![CurseForge Badge](https://raw.githubusercontent.com/intergrav/devins-badges/v2/assets/cozy/available/curseforge_64h.png)](https://www.curseforge.com/projects/1877390)

---

## What it does

### Render scale
ResOwOlution renders the world at a share of your screen resolution, from 25% to 200%, then stretches it to fit. The HUD, menus and text are still drawn at full resolution, so they stay sharp.

- Below 100% the game has fewer pixels to draw, which helps on slow GPUs and very high-resolution screens.
- Above 100% the world is rendered larger and shrunk down, which smooths jagged edges.

You can pick how the world is stretched:

- Nearest keeps hard pixel edges.
- Bilinear is smooth and soft.
- Bicubic is smooth but sharper than bilinear.
- Lanczos is the sharpest, and keeps edges from getting halos.
- FSR 1 is AMD's upscaler. It sharpens edges as it stretches and suits lower render scales.
- NVIDIA Image Scaling (NIS) works like FSR 1 and gives a slightly different look. Both run on any GPU.

FSR 1 and NIS need 1.21 or newer. On 1.8.9 they fall back to bilinear.

The sharpening slider works with every filter. Quality presets set the render scale for you, and dynamic resolution lowers it when your frame rate drops below a target, then raises it again when there's room.

### Precise GUI scale
Vanilla only lets the GUI scale go in whole numbers, so on some screens 2 is too small and 3 is too big. ResOwOlution lets you pick any scale from 0.5 to 8 in steps of 0.05. OneConfig menus follow it too. Whole numbers still give the crispest text.

### Temporal upscaling
Temporal upscalers reuse detail from past frames, so a lower render scale still looks close to native. ResOwOlution tracks how each mob, player and item moved since the last frame, so moving things leave less of a trail.

- ResOwOlution TAA is the default and the best choice for most setups. It's the fastest, works on every supported version with OpenGL or Vulkan, and works with Iris shader packs.
- AMD FSR, Intel XeSS and NVIDIA DLSS cost a little more each frame. They're worth it at low render scales, like Performance or Ultra Performance, and at high resolutions. They need a Vulkan renderer: vanilla's on 26.2 and newer, Polydium on 1.8.9, 1.21.11 and 26.1, or VulkanMod on 1.21.11. Their files come from AMD, Intel or NVIDIA, and ResOwOlution only downloads them when you click Download in the settings. XeSS and DLSS need a restart after that. DLSS also needs the separate ResOwOlution DLSS add-on. Without it, DLSS shows up greyed out in the menu.

With an Iris shader pack on, ResOwOlution turns off the pack's own TAA and motion blur while a temporal upscaler runs, without changing your saved pack settings. This works with BSL, Complementary and many other packs. On 1.8.9 the same goes for Cera shader packs.

#### For shader pack authors
ResOwOlution defines `RESOWOLUTION_TEMPORAL` in your shaders and `shaders.properties` while one of its temporal upscalers is selected and can run on the current renderer. When it's defined, skip your TAA pass and your camera jitter, and leave everything else on:

```glsl
#if defined TAA && !defined RESOWOLUTION_TEMPORAL
    DoTAA(color);
#endif
```

ResOwOlution jitters the projection matrix and blends frames after your final pass, so noise that changes every frame still gets smoothed out. You don't need to write motion vectors. If any program in your pack checks for the macro, ResOwOlution leaves your TAA options alone and only turns off motion blur.

## Requirements
- Fabric Loader, or Ornithe on 1.8.9
- [OneConfig][oneconfig]
- Fabric Language Kotlin

Settings are in the OneConfig menu.

## Supported versions
1.8.9, 1.21.1, 1.21.11, 26.1, 26.2, 26.3 and 26.4.

On 26.2 and newer it works with both the OpenGL and Vulkan renderers.

## License
[AGPL-3.0](LICENSE.md), with an extra permission to load the separate DLSS add-on. The add-on isn't open source, because NVIDIA's DLSS SDK license doesn't allow that.

FSR 1 is ported from [AMD FidelityFX Super Resolution 1](https://github.com/GPUOpen-Effects/FidelityFX-FSR), and NIS from the [NVIDIA Image Scaling SDK](https://github.com/NVIDIAGameWorks/NVIDIAImageScaling). Both are MIT licensed; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

[oneconfig]: https://modrinth.com/mod/oneconfig
