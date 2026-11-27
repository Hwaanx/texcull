package dev.hwaan.texcull.util;

import java.util.Collections;
import java.util.Set;

/**
 * Global tracker for client frame indexes and sprite statistics.
 *
 * Incremented once per rendered frame in Minecraft's main render loop.
 */
public class FrameTracker {

    // Monotonically increasing frame counter
    private static long currentFrame = 0;

    /**
     * When nearbyModeActive is true, only sprites present in nearbySpritesThisFrame
     * are allowed to tick. Set/cleared each frame by GenericSectionSpriteTickerMixin
     * at the HEAD of tickVisibleRenders(), before Celeritas calls tick() on each sprite.
     *
     * Both fields are volatile; tickVisibleRenders() and tick() run on the same
     * client thread, so reads and writes are always ordered correctly.
     */
    public static volatile boolean nearbyModeActive = false;
    public static volatile Set<Object> nearbySpritesThisFrame = Collections.emptySet();

    // Sprite for the item currently held in the player's main hand (exempted from culling)
    public static volatile Object heldItemSprite = null;

    // Section counts from the latest render-list scan (for richer F3 HUD)
    public static volatile int nearbySpriteSections = 0;
    public static volatile int totalSpriteSections = 0;

    // Accumulators during the current 1-second (20-tick) window
    private static int culledUploadsThisWindow = 0;
    private static int activeUploadsThisWindow = 0;

    // Snapshotted per-tick averages for the F3 Debug HUD
    private static int displayCulledPerTick = 0;
    private static int displayTotalPerTick = 0;

    /**
     * Called once at the beginning of each rendered frame.
     */
    public static void onFrameStart() {
        currentFrame++;
    }

    public static long getCurrentFrame() {
        return currentFrame;
    }

    public static void recordUpload(boolean culled) {
        if (culled) {
            culledUploadsThisWindow++;
        } else {
            activeUploadsThisWindow++;
        }
    }

    /**
     * Snapshots the accumulated counts over `ticksElapsed` ticks into per-tick
     * averages for the F3 overlay, then resets the accumulators.
     */
    public static void snapshotAndReset(int ticksElapsed) {
        int divisor = Math.max(1, ticksElapsed);
        int total = culledUploadsThisWindow + activeUploadsThisWindow;
        displayCulledPerTick = Math.round((float) culledUploadsThisWindow / divisor);
        displayTotalPerTick = Math.round((float) total / divisor);
        culledUploadsThisWindow = 0;
        activeUploadsThisWindow = 0;
    }

    public static int getDisplayCulledPerTick() {
        return displayCulledPerTick;
    }

    public static int getDisplayTotalPerTick() {
        return displayTotalPerTick;
    }

    public static int getCulledUploadsThisTick() {
        return culledUploadsThisWindow;
    }

    public static int getTotalUploadsThisTick() {
        return activeUploadsThisWindow;
    }
}
