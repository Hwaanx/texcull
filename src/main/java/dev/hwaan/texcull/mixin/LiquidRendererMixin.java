package dev.hwaan.texcull.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.hwaan.texcull.config.TexCullConfig;
import dev.hwaan.texcull.util.FrameTracker;
import dev.hwaan.texcull.util.TrackedSprite;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.render.block.LiquidRenderer;
import net.minecraft.client.render.texture.TextureAtlasSprite;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;

/**
 * Mixin that intercepts fluid (water and lava) rendering in chunks.
 *
 * Water and Lava textures are the heaviest animated textures in vanilla Minecraft.
 * When a fluid block is rendered into a chunk buffer, we mark its sprites as active.
 */
@Mixin(LiquidRenderer.class)
public class LiquidRendererMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void texcull$onLiquidRender(WorldView world, BlockState state, BlockPos pos, BufferBuilder bufferBuilder,
                                        CallbackInfoReturnable<Boolean> cir) {
        if (!TexCullConfig.enabled || FrameTracker.nearbyModeActive || state == null) {
            return;
        }

        long frame = FrameTracker.getCurrentFrame();
        // LiquidRenderer maintains lavaSprites and waterSprites.
        // If water or lava is rendered, mark the active frame.
        Material material = state.getBlock().getMaterial();
        if (material == Material.WATER || material == Material.LAVA) {
            // Fluid sprites are always on the blocks atlas
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc != null && mc.getBlocksAtlas() != null) {
                if (material == Material.WATER) {
                    TextureAtlasSprite waterStill = mc.getBlocksAtlas().getSprite("minecraft:blocks/water_still");
                    TextureAtlasSprite waterFlow = mc.getBlocksAtlas().getSprite("minecraft:blocks/water_flow");
                    if (waterStill instanceof TrackedSprite) {
                        ((TrackedSprite) waterStill).texcull$markVisible(frame);
                    }
                    if (waterFlow instanceof TrackedSprite) {
                        ((TrackedSprite) waterFlow).texcull$markVisible(frame);
                    }
                } else {
                    TextureAtlasSprite lavaStill = mc.getBlocksAtlas().getSprite("minecraft:blocks/lava_still");
                    TextureAtlasSprite lavaFlow = mc.getBlocksAtlas().getSprite("minecraft:blocks/lava_flow");
                    if (lavaStill instanceof TrackedSprite) {
                        ((TrackedSprite) lavaStill).texcull$markVisible(frame);
                    }
                    if (lavaFlow instanceof TrackedSprite) {
                        ((TrackedSprite) lavaFlow).texcull$markVisible(frame);
                    }
                }
            }
        }
    }
}
