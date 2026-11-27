package dev.hwaan.texcull.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.hwaan.texcull.config.TexCullConfig;
import dev.hwaan.texcull.util.FrameTracker;
import dev.hwaan.texcull.util.TrackedSprite;
import net.minecraft.client.render.texture.TextureAtlasSprite;

/**
 * Mixin that intercepts UV coordinate lookups on TextureAtlasSprite.
 *
 * Why this works with Celeritas, Argentum, and all custom renderers:
 * Whether a model is built by vanilla Minecraft, Celeritas, Argentum,
 * or a modded entity renderer, placing an animated texture onto vertices
 * requires calculating or sampling its UV bounds (uMin, uMax, vMin, vMax).
 *
 * Calling getUMin(), getUMax(), getU(), getVMin(), getVMax(), or getV()
 * is definitive proof that something in the game is using this sprite!
 *
 * By marking the sprite active when its UV coordinates are queried,
 * we never rely on fragile chunk dispatcher hooks that Celeritas bypasses.
 */
@Mixin(TextureAtlasSprite.class)
public abstract class TextureAtlasSpriteUVTrackerMixin {

    @Inject(method = "getUMin", at = @At("HEAD"))
    private void texcull$onGetUMin(CallbackInfoReturnable<Float> cir) {
        if (TexCullConfig.enabled && !FrameTracker.nearbyModeActive) {
            ((TrackedSprite) this).texcull$markVisible(FrameTracker.getCurrentFrame());
        }
    }

    @Inject(method = "getU(D)F", at = @At("HEAD"))
    private void texcull$onGetU(double delta, CallbackInfoReturnable<Float> cir) {
        if (TexCullConfig.enabled && !FrameTracker.nearbyModeActive) {
            ((TrackedSprite) this).texcull$markVisible(FrameTracker.getCurrentFrame());
        }
    }

    @Inject(method = "getVMin", at = @At("HEAD"))
    private void texcull$onGetVMin(CallbackInfoReturnable<Float> cir) {
        if (TexCullConfig.enabled && !FrameTracker.nearbyModeActive) {
            ((TrackedSprite) this).texcull$markVisible(FrameTracker.getCurrentFrame());
        }
    }

    @Inject(method = "getV(D)F", at = @At("HEAD"))
    private void texcull$onGetV(double delta, CallbackInfoReturnable<Float> cir) {
        if (TexCullConfig.enabled && !FrameTracker.nearbyModeActive) {
            ((TrackedSprite) this).texcull$markVisible(FrameTracker.getCurrentFrame());
        }
    }
}
