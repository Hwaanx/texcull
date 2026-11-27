# Changelog

All notable changes to TexCull are documented here.

---

## [1.1.0] — 2026-11-27

### Added
- **Frustum & occlusion-aware culling via Celeritas** — `GenericSectionSpriteTickerMixin` hooks into Celeritas's render-list iterator so only sprites in nearby, visible chunk sections tick.
- **Configurable max animation distance** (`1–16` chunks or Unlimited) — stop animating textures outside your configured radius.
- **Held item exemption** — the sprite for the item in your main hand always animates regardless of distance.
- **Item sprite exemption** — `items/*`, `clock`, and `compass` sprites are never culled.
- **Argentum Video Settings tab** — a native TexCull page in Argentum/Celeritas's sidebar, built via reflection (no compile-time dep).
- **OneConfig integration** — opt-in registration with Polyfrost OneConfig via reflection if present.
- **Vanilla Video Settings button** — fallback TexCull: ON/OFF toggle on the vanilla Video Options screen.
- **F3 debug overlay** — live culled/total/percentage stats, distance, nearby sprite count, and section counters.
- **In-game toggle keybind** (default: `O`) — instantly enable or disable TexCull.
- **UV-tracker fallback** — when Celeritas is absent, marks sprites visible via `getUMin/U/VMin/V` queries and culls after a 600-frame grace period.
- **Clear log lines** when optional integrations (Argentum, Sodium, OneConfig) are absent at startup.
- **JVM system-property overrides** for all config values (e.g. `-Dtexcull.enabled=false`).
- **`fabric.mod.json` `depends` block** now explicitly lists `osl-entrypoints >=0.26.0` and `osl-keybinds >=0.26.0`.

### Changed
- Mixin plugin (`TexCullMixinPlugin`) now logs one clear INFO line whenever a Sodium or Argentum mixin is skipped because the mod is absent.

### Technical
- Compiled to Java 8 bytecode (`release = 8`), Mixin `compatibilityLevel = JAVA_8`.
- All mixin-injected members use the `texcull$` prefix and `@Unique`.
- Optional mixin config (`texcull-sodium.mixins.json`) has `required = false` and `defaultRequire = 0`.

---

## [1.0.1] — 2026-11-24

### Added
- Initial public release.
- Basic `TextureAtlasSpriteMixin` to cancel `tick()` on non-visible sprites.
- `TextureAtlasSpriteUVTrackerMixin` to mark sprites active on UV queries.
- `MinecraftClientMixin` for frame counter and keybind handling.
- `CompiledChunkMixin` / `ChunkSpriteHolder` for per-chunk sprite registry.
- `BlockRenderDispatcherMixin` and `LiquidRendererMixin` for chunk-compile-time sprite tracking.
- `DebugOverlayMixin` for F3 HUD stats.
- Config file at `.minecraft/config/texcull.properties`.
- OSL entrypoint and keybind registration.
