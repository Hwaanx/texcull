package dev.hwaan.texcull.mixin;

// Mixin is the bytecode-patching framework that lets us hook into
// Minecraft's code without modifying it directly.
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.hwaan.texcull.TexCull;

// TitleScreen is the main menu you see when Minecraft starts.
// In Feather mappings for 1.8.9, its package is net.minecraft.client.gui.screen.menu.TitleScreen
import net.minecraft.client.gui.screen.menu.TitleScreen;

/**
 * A simple "hello world" mixin that proves the mixin system is working.
 * It injects at the TAIL (end) of TitleScreen.init(), so after the
 * vanilla title screen has finished setting up, our code runs and
 * logs a message.
 *
 * We'll remove or repurpose this mixin in later phases; it exists
 * only to verify that mixins load correctly.
 */
@Mixin(TitleScreen.class)
public class TitleScreenMixin {

    /**
     * @Inject at "TAIL" means: run this code right before the
     * original init() method returns.
     *
     * The method name is prefixed with "texcull$" to avoid name
     * collisions with other mods that may also mixin to TitleScreen.
     */
    @Inject(method = "init", at = @At("TAIL"))
    private void texcull$onInit(CallbackInfo ci) {
        TexCull.LOGGER.info("[TexCull] TitleScreen.init() mixin fired — mixins are working!");
    }
}
