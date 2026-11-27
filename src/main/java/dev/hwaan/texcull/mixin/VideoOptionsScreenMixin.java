package dev.hwaan.texcull.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.hwaan.texcull.config.TexCullConfig;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.menu.options.VideoOptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;

/**
 * Mixin targeting vanilla VideoOptionsScreen (used when Sodium is not installed).
 * Adds a standard in-game toggle button to the top-right corner of video settings.
 */
@Mixin(VideoOptionsScreen.class)
public abstract class VideoOptionsScreenMixin extends Screen {

    private static final int TEXCULL_BTN_ID = 9912;

    @Inject(method = "init", at = @At("TAIL"))
    private void texcull$addOptionButton(CallbackInfo ci) {
        String label = "TexCull: " + (TexCullConfig.enabled ? "ON" : "OFF");
        // Place in top-right of the video options screen (x = width - 105, y = 6, w = 100, h = 20)
        this.buttons.add(new ButtonWidget(TEXCULL_BTN_ID, this.width - 105, 6, 100, 20, label));
    }

    @Inject(method = "buttonClicked", at = @At("HEAD"))
    private void texcull$onButtonClicked(ButtonWidget button, CallbackInfo ci) {
        if (button.id == TEXCULL_BTN_ID) {
            TexCullConfig.enabled = !TexCullConfig.enabled;
            TexCullConfig.cullAnimatedTextures = TexCullConfig.enabled;
            TexCullConfig.save();

            button.message = "TexCull: " + (TexCullConfig.enabled ? "ON" : "OFF");

            // Sync to OneConfig if present
            try {
                dev.hwaan.texcull.compat.OneConfigCompat.sync();
            } catch (Throwable ignored) {
            }
        }
    }
}
