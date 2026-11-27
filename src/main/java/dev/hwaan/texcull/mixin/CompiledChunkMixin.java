package dev.hwaan.texcull.mixin;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import dev.hwaan.texcull.util.ChunkSpriteHolder;
import net.minecraft.client.render.texture.TextureAtlasSprite;
import net.minecraft.client.render.world.CompiledChunk;

/**
 * Mixin on CompiledChunk to store animated sprites found during compilation.
 *
 * Implements Rule 2 (Mixin hygiene):
 * - Extends functionality via @Unique members.
 * - Adds zero runtime overhead during rendering: lookup is a simple Set iteration
 *   only when the chunk is in the visible list.
 */
@Mixin(CompiledChunk.class)
public class CompiledChunkMixin implements ChunkSpriteHolder {

    @Unique
    private Set<TextureAtlasSprite> texcull$animatedSprites = null;

    @Override
    public void texcull$addAnimatedSprite(TextureAtlasSprite sprite) {
        if (sprite != null && sprite.isAnimated()) {
            if (this.texcull$animatedSprites == null) {
                this.texcull$animatedSprites = new HashSet<TextureAtlasSprite>(4);
            }
            this.texcull$animatedSprites.add(sprite);
        }
    }

    @Override
    public Set<TextureAtlasSprite> texcull$getAnimatedSprites() {
        if (this.texcull$animatedSprites == null) {
            return Collections.emptySet();
        }
        return this.texcull$animatedSprites;
    }
}
