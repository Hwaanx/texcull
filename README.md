# TexCull

**TexCull** is a lightweight client-side performance mod for **Minecraft 1.8.9 (Ornithe Gen2 / Fabric)** that culls off-screen, occluded, and distant animated texture updates to reduce CPU overhead and GPU texture uploads (`glTexSubImage2D`).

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

## Building from Source

```bash
./gradlew build
```

Output JAR: `build/libs/texcull-<version>+mc1.8.9.jar`

## DISCLAIMER: Made with Google's Antigravity AI

## License

This project is licensed under [CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/).
