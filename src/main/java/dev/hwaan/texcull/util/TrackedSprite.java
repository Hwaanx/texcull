package dev.hwaan.texcull.util;

/**
 * Duck-interface implemented onto TextureAtlasSprite via Mixin.
 *
 * In Fabric/Mixin modding, an "interface injection" allows us to cast
 * a vanilla class (like TextureAtlasSprite) to this interface and call
 * our custom tracking methods directly in high-performance loops
 * without reflection or slow Map lookups.
 */
public interface TrackedSprite {

    /**
     * Marks this sprite as actively visible/rendered on the given frame.
     *
     * @param frameIndex The current global frame counter (incremented each frame).
     */
    void texcull$markVisible(long frameIndex);

    /**
     * Checks if this sprite was visible recently enough to require GPU animation uploads.
     *
     * @param currentFrame The current global frame counter.
     * @param maxThresholdFrames How many frames a sprite may be non-visible before uploads pause.
     * @return true if the sprite was marked visible within the threshold.
     */
    boolean texcull$isVisibleRecently(long currentFrame, long maxThresholdFrames);

    /**
     * Returns the last frame index this sprite was marked visible.
     */
    long texcull$getLastVisibleFrame();
}
