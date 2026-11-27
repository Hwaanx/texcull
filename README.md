# TexCull

**TexCull** is a lightweight client-side performance mod for **Minecraft 1.8.9 (Ornithe Gen2 / Fabric)** that culls off-screen, occluded, and distant animated texture updates to reduce CPU overhead and GPU texture uploads (`glTexSubImage2D`).

---

## Requirements and Installation

| Requirement | Version | Notes |
|---|---|---|
| Minecraft | `1.8.9` | Ornithe Gen2 |
| Fabric Loader | `>=0.17.3` | |
| OSL — Entrypoints | `>=0.26.0` | Ornithe Standard Library |
| OSL — Keybinds | `>=0.26.0` | Ornithe Standard Library |
| Java | `8+` | Compiled to Java 8 bytecode; tested on Java 25.0.5 |
| Argentum + Celeritas | Optional | Required for frustum/occlusion-aware distance culling |
| Pylon / OneConfig | Optional | Alternative settings UI integration |

**To install:** Drop the `texcull-*.jar` from the [Releases](https://github.com/Hwaanx/texcull/releases) page into your Ornithe Gen2 mods folder.

> [!NOTE]
> OSL (Ornithe Standard Libraries) ships as part of Ornithe Gen2 loaders — you do not need to install it separately if you use the Ornithe installer or Prism with the Ornithe Gen2 Fabric profile.

---

## Features

- **Frustum & Occlusion-Aware Culling (Argentum / Celeritas):** Hooks into Celeritas's `GenericSectionSpriteTicker` render lists so animated textures behind the camera or hidden underground/behind terrain are skipped.
- **Configurable Max Animation Distance (`1–16` chunks or `Unlimited`):** Keeps nearby animations running smoothly while freezing distant-only animated textures.
- **Held Item & Item Sprite Exemption:** 2D item sprites (`items/*`, `clock`, `compass`) and the block/item currently held in your main hand always stay animated.
- **Native Video Settings Integration:** Adds a **TexCull** tab directly in Argentum/Celeritas Video Settings (with fallback support for OneConfig and vanilla Video Settings).
- **Rich F3 Debug Telemetry:** Displays live culled/total ticks, percentage saved, distance setting, nearby sprite count, and active sprite sections (toggleable in Video Settings).
- **In-Game Keybind (`O`):** Quickly toggle TexCull ON/OFF anytime to compare performance.
- **Zero-Overhead When Disabled:** All chunk-meshing and sprite-tracking hooks short-circuit immediately when turned off.

---

## Benchmark (1.8.9 + Argentum + LB Photo Realism, 30s Spark @ 1ms)

> [!NOTE]
> These numbers are from **one test scene on one machine** with a 128× resource pack. The absolute savings are small (fractions of a millisecond per tick on the client thread). Results will vary significantly depending on your hardware, resource pack, scene, render distance, and Java version.
> Machine specs: TODO (owner to fill in — CPU, GPU, RAM, Java version, render distance, settings).
> Additional benchmark scenes: TODO (owner to fill in).

| Client Thread Metric | TexCull Disabled | TexCull Enabled | Reduction |
|---|---:|---:|---:|
| `TextureManager.tick()` / `TextureAtlas.tick()` | `0.81%` (`0.40 ms/tick`) | `0.26%` (`0.13 ms/tick`) | **−68%** |
| `TextureAtlasSprite.tick()` / `TextureUtil.upload()` | `0.59%` (`178 ms` total) | `0.17%` (`51 ms` total) | **−71%** |
| `AtlasUploads.flush()` (`glBufferData` / `glTexSubImage2D`) | `0.20%` | `0.08%` | **−60%** |
| `Minecraft.tick()` total | `1.97%` (`592 ms`) | `1.51%` (`453 ms`) | **−23%** |

---

## Configuration

Settings are stored in `.minecraft/config/texcull.properties` and can also be edited in-game via **Video Settings → TexCull**:

| Property | Default | Description |
|---|---:|---|
| `enabled` | `true` | Master toggle for TexCull |
| `cullAnimatedTextures` | `true` | Enable animated texture culling |
| `maxAnimationDistance` | `4` | Max chunk distance (`1–16`, `17` = Unlimited) |
| `showF3Debug` | `true` | Show TexCull stats on the F3 debug screen |
| `debugLogging` | `false` | Periodic console status logging |

JVM property overrides are also supported (e.g. `-Dtexcull.enabled=false`).

---

## Compatibility

> [!NOTE]
> All entries below are **Untested** unless otherwise noted. Fill in real results after you've loaded the game with each mod.

| Mod | Version tested | Status |
|---|---|---|
| Argentum | — | Untested |
| Celeritas (via Argentum) | — | Untested |
| Pylon | — | Untested |
| OneConfig | — | Untested |
| Sodium (standalone) | — | Untested |
| Other optimization mods | — | Untested |

---

## Without Argentum / Celeritas

If Argentum (and its bundled Celeritas) is not installed:

- **Distance culling falls back to UV-tracker mode.** When a sprite's UV coordinates (`getUMin`, `getU`, `getVMin`, `getV`) are queried by the renderer, it is marked "recently seen". Any sprite not queried within the last **600 render frames** (~10 seconds at 60 fps) is culled.
- **No Video Settings TexCull tab** is added (the Argentum-specific Mixin is skipped). A simple **TexCull: ON/OFF** button appears in the vanilla Video Options screen instead.
- **Frustum / occlusion culling is disabled.** Only the distance and UV-query-based heuristic applies.
- The in-game keybind (`O`) and F3 overlay work normally.

A log line like `[TexCull] Argentum not found - skipping Argentum/Celeritas mixins` will appear in the game log when Argentum is absent.

---

## Known Issues

TODO (owner to fill in after testing).

---

## Building from Source

```bash
./gradlew build
```

Output JAR: `build/libs/texcull-<version>+mc1.8.9.jar`

---

## Links

- **GitHub:** https://github.com/Hwaanx/texcull
- **Modrinth:** https://modrinth.com/mod/texcull *(pending approval)*
- **Releases:** https://github.com/Hwaanx/texcull/releases

---

## License

This project is licensed under [CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/) — public domain.

---

*Written with [Google's Antigravity](https://antigravity.dev), reviewed and tested by Kaan (Hwaanx).*
