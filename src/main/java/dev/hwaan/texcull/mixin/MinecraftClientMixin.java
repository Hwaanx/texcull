package dev.hwaan.texcull.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.hwaan.texcull.TexCull;
import dev.hwaan.texcull.config.TexCullConfig;
import dev.hwaan.texcull.util.FrameTracker;
import net.minecraft.client.Minecraft;

/**
 * Core mixin into the Minecraft client loop.
 *
 * Responsibilities:
 * 1. Increment the global frame counter each rendered frame (runGame)
 * 2. Handle the in-game toggle keybind (tick)
 * 3. Periodically log debug statistics (tick)
 */
@Mixin(Minecraft.class)
public class MinecraftClientMixin {

    @Unique
    private int texcull$tickCounter = 0;

    @Unique
    private boolean texcull$keybindAddedToOptions = false;

    /**
     * Called once per rendered frame at the start of the render loop.
     * Increments the global frame counter used for visibility tracking.
     */
    @Inject(method = "runGame", at = @At("HEAD"))
    private void texcull$onFrameStart(CallbackInfo ci) {
        FrameTracker.onFrameStart();

        // Ensure keybinding is registered with vanilla controls menu
        if (!this.texcull$keybindAddedToOptions) {
            Minecraft mc = (Minecraft) (Object) this;
            if (mc.options != null && TexCull.toggleKeyBinding != null) {
                mc.options.keyBindings = org.apache.commons.lang3.ArrayUtils.add(
                        mc.options.keyBindings, TexCull.toggleKeyBinding);
                this.texcull$keybindAddedToOptions = true;
            }
        }
    }

    /**
     * Called once per game tick (20 times per second).
     * Handles keybind toggle and debug logging.
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private void texcull$onClientTick(CallbackInfo ci) {
        // Handle in-game toggle keybind (Key O)
        if (TexCull.toggleKeyBinding != null && TexCull.toggleKeyBinding.consumeClick()) {
            // Simple 2-state toggle: ON or OFF
            TexCullConfig.enabled = !TexCullConfig.enabled;
            TexCullConfig.cullAnimatedTextures = TexCullConfig.enabled;
            TexCullConfig.save();

            // Sync to OneConfig if present
            try {
                dev.hwaan.texcull.compat.OneConfigCompat.sync();
            } catch (Throwable ignored) {
            }

            // Show status message in chat
            String status = TexCullConfig.enabled ? "\u00a7aEnabled" : "\u00a7cDisabled";
            Minecraft mc = (Minecraft) (Object) this;
            if (mc.gui != null && mc.gui.getChat() != null) {
                mc.gui.getChat().addMessage(
                        new net.minecraft.text.LiteralText("\u00a76[TexCull] \u00a7rOptimization is now " + status));
            }
        }

        this.texcull$tickCounter++;

        // Track the currently held item's sprite only when culling in distance mode
        Object heldSprite = null;
        if (TexCullConfig.enabled && TexCullConfig.cullAnimatedTextures && TexCullConfig.maxAnimationDistance < 17) {
            Minecraft mc = (Minecraft) (Object) this;
            if (mc.player != null && mc.player.inventory != null) {
                try {
                    net.minecraft.item.ItemStack held = mc.player.inventory.getSelectedItem();
                    if (held != null && mc.getItemRenderer() != null && mc.getItemRenderer().getModelShaper() != null) {
                        net.minecraft.client.render.model.block.BakedModel model =
                                mc.getItemRenderer().getModelShaper().getModel(held);
                        if (model != null) {
                            heldSprite = model.getParticleIcon();
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        FrameTracker.heldItemSprite = heldSprite;

        // Periodically sync from OneConfig if installed (every 10 ticks = 0.5s)
        if (this.texcull$tickCounter % 10 == 0) {
            try {
                dev.hwaan.texcull.compat.OneConfigCompat.sync();
            } catch (Throwable ignored) {
            }
        }

        // Every 20 ticks (1 second), update the F3 HUD snapshot and optionally log debug stats
        if (this.texcull$tickCounter % 20 == 0 && TexCullConfig.enabled) {
            if (TexCullConfig.debugLogging && this.texcull$tickCounter % 200 == 0) {
                TexCull.LOGGER.info("[TexCull] Status at tick #{}: culled={}, active={}",
                        this.texcull$tickCounter,
                        FrameTracker.getCulledUploadsThisTick(),
                        FrameTracker.getTotalUploadsThisTick());
            }
            FrameTracker.snapshotAndReset(20);
        }
    }
}
