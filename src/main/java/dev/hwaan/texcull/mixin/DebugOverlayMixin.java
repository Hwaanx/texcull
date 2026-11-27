package dev.hwaan.texcull.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.hwaan.texcull.config.TexCullConfig;
import dev.hwaan.texcull.util.FrameTracker;
import net.minecraft.client.gui.overlay.DebugOverlay;

/**
 * Adds a live TexCull status line to the right side of the F3 Debug HUD
 * so players can see how many animated sprite uploads are being culled.
 */
@Mixin(DebugOverlay.class)
public class DebugOverlayMixin {

    @Inject(method = "getSystemInfo", at = @At("RETURN"))
    private void texcull$appendDebugInfo(CallbackInfoReturnable<List<String>> cir) {
        if (!TexCullConfig.showF3Debug) {
            return;
        }

        List<String> lines = cir.getReturnValue();
        if (lines == null) {
            return;
        }

        lines.add("");
        if (!TexCullConfig.enabled || !TexCullConfig.cullAnimatedTextures) {
            lines.add("TexCull: OFF");
        } else {
            int culled = FrameTracker.getDisplayCulledPerTick();
            int total = FrameTracker.getDisplayTotalPerTick();
            int pct = (total > 0) ? Math.round((culled * 100.0f) / total) : 0;
            String dist = TexCullConfig.maxAnimationDistance >= 17
                    ? "Unlimited"
                    : (TexCullConfig.maxAnimationDistance + " ch");
            lines.add("TexCull: " + culled + "/" + total + " culled (" + pct + "%) | Dist: " + dist);
            if (FrameTracker.nearbyModeActive) {
                int nearbySprites = FrameTracker.nearbySpritesThisFrame.size();
                lines.add("TexCull Sprites: " + nearbySprites + " nearby | Sections: "
                        + FrameTracker.nearbySpriteSections + "/" + FrameTracker.totalSpriteSections);
            }
        }
    }
}
