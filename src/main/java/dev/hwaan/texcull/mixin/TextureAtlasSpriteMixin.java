package dev.hwaan.texcull.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.hwaan.texcull.config.TexCullConfig;
import dev.hwaan.texcull.util.FrameTracker;
import dev.hwaan.texcull.util.TrackedSprite;
import net.minecraft.client.render.texture.TextureAtlasSprite;

/**
 * Mixin targeting TextureAtlasSprite.
 *
 * Implements TrackedSprite to add an active frame marker,
 * and intercepts tick() to skip expensive GPU uploads for invisible textures.
 *
 * Adheres strictly to Rule 2 (Mixin hygiene):
 * - Uses @Inject at HEAD with cancellable = true.
 * - Non-injected helper methods/fields are prefixed with "texcull$" and marked @Unique.
 * - Original behavior is only altered when config is enabled AND visibility check fails.
 */
@Mixin(TextureAtlasSprite.class)
public abstract class TextureAtlasSpriteMixin implements TrackedSprite {

    @Shadow
    @Final
    private String name;

    /**
     * Stores the frame index when this sprite was last rendered.
     * Initialized to -100 so newly loaded sprites don't update until rendered
     * (or until initial render ticks).
     */
    @Unique
    private long texcull$lastVisibleFrame = -100;

    /**
     * Certain essential UI / particle sprites should never be culled
     * even if chunk tracking doesn't catch them (e.g. clock, compass).
     */
    @Unique
    private Boolean texcull$isSpecialBuiltin = null;

    @Override
    public void texcull$markVisible(long frameIndex) {
        this.texcull$lastVisibleFrame = frameIndex;
    }

    @Override
    public boolean texcull$isVisibleRecently(long currentFrame, long maxThresholdFrames) {
        return (currentFrame - this.texcull$lastVisibleFrame) <= maxThresholdFrames;
    }

    @Override
    public long texcull$getLastVisibleFrame() {
        return this.texcull$lastVisibleFrame;
    }

    @Unique
    private boolean texcull$shouldAlwaysAnimate() {
        if (this.texcull$isSpecialBuiltin == null) {
            // Builtin items (compass, clock) and 2D item sprites (items/*) should always
            // animate in hand, hotbar, and GUI regardless of world chunk distance.
            this.texcull$isSpecialBuiltin = this.name.startsWith("builtin/")
                    || this.name.startsWith("items/")
                    || this.name.contains("/items/")
                    || this.name.contains("compass")
                    || this.name.contains("clock");
        }
        return this.texcull$isSpecialBuiltin;
    }

    /**
     * Intercepts TextureAtlasSprite.tick().
     *
     * Distance mode (maxAnimationDistance < 17):
     *   GenericSectionSpriteTickerMixin builds a "nearby sprites" set each frame
     *   and publishes it to FrameTracker.nearbySpritesThisFrame. We cancel tick()
     *   for any sprite not in that set. This is checked BEFORE the frame-based
     *   visibility because the UV/compile mixins mark ALL visible sprites as
     *   "recently seen" regardless of distance, which would otherwise defeat culling.
     *
     * Unlimited mode (maxAnimationDistance >= 17):
     *   Culling is disabled; all sprites tick normally.
     *
     * Fallback (Celeritas not present / nearbyModeActive false):
     *   Falls back to 600-frame grace period to keep sprites alive between rebuilds.
     */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void texcull$onSpriteTick(CallbackInfo ci) {
        // Master switch: zero overhead when disabled (skip stats tracking)
        if (!TexCullConfig.enabled || !TexCullConfig.cullAnimatedTextures) {
            return;
        }

        // Unlimited distance — no culling at all
        if (TexCullConfig.maxAnimationDistance >= 17) {
            FrameTracker.recordUpload(false);
            return;
        }

        // Always allow essential builtin / item sprites and the currently held item's sprite
        if (this.texcull$shouldAlwaysAnimate() || FrameTracker.heldItemSprite == this) {
            FrameTracker.recordUpload(false);
            return;
        }

        // Distance mode — use set membership populated by GenericSectionSpriteTickerMixin.
        // This is the accurate path: only sprites confirmed to be in a nearby visible
        // section are allowed to tick; all others are culled immediately.
        if (FrameTracker.nearbyModeActive) {
            if (FrameTracker.nearbySpritesThisFrame.contains(this)) {
                // Also refresh lastVisibleFrame so the fallback path stays consistent
                this.texcull$lastVisibleFrame = FrameTracker.getCurrentFrame();
                FrameTracker.recordUpload(false);
            } else {
                FrameTracker.recordUpload(true);
                ci.cancel();
            }
            return;
        }

        // Fallback path (no Celeritas, or first frame before the first render-list update):
        // use a 600-frame grace period so sprites don't freeze immediately on world load.
        long current = FrameTracker.getCurrentFrame();
        boolean visible = this.texcull$isVisibleRecently(current, 600);
        if (!visible) {
            FrameTracker.recordUpload(true);
            ci.cancel();
        } else {
            FrameTracker.recordUpload(false);
        }
    }
}
