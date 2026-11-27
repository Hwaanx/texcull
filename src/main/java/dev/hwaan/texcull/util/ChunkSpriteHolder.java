package dev.hwaan.texcull.util;

import java.util.Collections;
import java.util.Set;
import net.minecraft.client.render.texture.TextureAtlasSprite;

/**
 * Interface injected onto CompiledChunk to hold the set of animated
 * sprites contained in that 16x16x16 subchunk.
 */
public interface ChunkSpriteHolder {

    /**
     * Adds an animated sprite found in this chunk.
     */
    void texcull$addAnimatedSprite(TextureAtlasSprite sprite);

    /**
     * Gets the unmodifiable set of animated sprites referenced by this chunk.
     */
    Set<TextureAtlasSprite> texcull$getAnimatedSprites();
}
