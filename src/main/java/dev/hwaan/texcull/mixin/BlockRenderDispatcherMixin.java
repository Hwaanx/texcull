package dev.hwaan.texcull.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.hwaan.texcull.config.TexCullConfig;
import dev.hwaan.texcull.util.ChunkSpriteHolder;
import dev.hwaan.texcull.util.FrameTracker;
import dev.hwaan.texcull.util.TrackedSprite;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.render.block.BlockRenderDispatcher;
import net.minecraft.client.render.model.block.BakedModel;
import net.minecraft.client.render.texture.TextureAtlasSprite;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.world.ChunkCompileTask;
import net.minecraft.client.render.world.CompiledChunk;
import net.minecraft.client.render.world.RenderChunk;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;

/**
 * Mixin that intercepts block rendering inside chunk compilation.
 *
 * Whenever a block model is dispatched to render into a chunk buffer,
 * we check if its particle/base sprite is animated. If so, we register
 * that sprite into the chunk's CompiledChunk so we know the chunk uses it.
 */
@Mixin(BlockRenderDispatcher.class)
public class BlockRenderDispatcherMixin {

    /**
     * Captures the model being rendered for a block and records its animated sprite
     * into the actively compiling chunk (if applicable).
     */
    @Inject(method = "render", at = @At("HEAD"))
    private void texcull$onBlockRender(BlockState state, BlockPos pos, WorldView world, BufferBuilder bufferBuilder,
                                       CallbackInfoReturnable<Boolean> cir) {
        if (!TexCullConfig.enabled || FrameTracker.nearbyModeActive || state == null) {
            return;
        }

        try {
            BlockRenderDispatcher dispatcher = (BlockRenderDispatcher) (Object) this;
            BakedModel model = dispatcher.getModel(state, world, pos);
            if (model != null) {
                TextureAtlasSprite sprite = model.getParticleIcon();
                if (sprite != null && sprite.isAnimated()) {
                    // Mark sprite visible immediately for initial load frames
                    if (sprite instanceof TrackedSprite) {
                        ((TrackedSprite) sprite).texcull$markVisible(dev.hwaan.texcull.util.FrameTracker.getCurrentFrame());
                    }
                }
            }
        } catch (Throwable ignored) {
            // Defensive programming: never crash chunk compilation if a modded block has a broken getModel()
        }
    }
}
