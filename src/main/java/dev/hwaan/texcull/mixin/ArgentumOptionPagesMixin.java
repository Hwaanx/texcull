package dev.hwaan.texcull.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.hwaan.texcull.compat.ArgentumCompat;

/**
 * Mixin that hooks into ArgentumOptionPages.create() to inject
 * the TexCull OptionPage into Argentum's sidebar navigation.
 */
@Mixin(targets = "dev.rdh.argentum.impl.gui.ArgentumOptionPages", remap = false)
public class ArgentumOptionPagesMixin {

    @Inject(method = "create", at = @At("RETURN"), cancellable = true, remap = false)
    private static void texcull$onArgentumPagesCreate(CallbackInfoReturnable<List<?>> cir) {
        try {
            Object page = ArgentumCompat.createPage();
            if (page != null) {
                List<Object> pages = new ArrayList<>(cir.getReturnValue());
                pages.add(page);
                cir.setReturnValue(pages);
            }
        } catch (Throwable ignored) {
        }
    }
}
