package dev.hwaan.texcull.mixin;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.hwaan.texcull.TexCull;
import dev.hwaan.texcull.config.TexCullConfig;
import dev.hwaan.texcull.util.FrameTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

/**
 * Mixin into Celeritas/Argentum's GenericSectionSpriteTicker.
 *
 * Celeritas's renderLists already contains only sections that passed frustum
 * culling (in front of the camera) and occlusion culling (not hidden behind terrain).
 *
 * Strategy:
 *   Walks renderLists, collects animatedSprites from sections within
 *   maxAnimationDistance into an identity-backed Set, and publishes it to
 *   FrameTracker.nearbySpritesThisFrame at HEAD of tickVisibleRenders().
 *   Uses MethodHandles for low-overhead invocation inside the section loop.
 */
@Mixin(targets = "org.embeddedt.embeddium.impl.render.chunk.sprite.GenericSectionSpriteTicker", remap = false)
public class GenericSectionSpriteTickerMixin {

    // --- MethodHandle state (resolved once per instance) ---
    @Unique private volatile boolean texcull$methodsResolved = false;
    @Unique private Class<?> texcull$dataClass;
    @Unique private MethodHandle texcull$getRegionMH;
    @Unique private MethodHandle texcull$getSectionsWithSpritesCountMH;
    @Unique private MethodHandle texcull$sectionsWithSpritesIterMH;
    @Unique private MethodHandle texcull$iterHasNextMH;
    @Unique private MethodHandle texcull$iterNextByteMH;
    @Unique private MethodHandle texcull$getSectionMH;
    @Unique private MethodHandle texcull$getChunkXMH;
    @Unique private MethodHandle texcull$getChunkZMH;
    @Unique private MethodHandle texcull$getBuiltContextMH;
    @Unique private MethodHandle texcull$animatedSpritesGetterMH;

    // --- Cached render-list state (cross-thread: written on chunk-graph thread, read on client thread) ---
    @Unique private volatile List<?> texcull$lastRenderLists = null;
    @Unique private volatile Set<Object> texcull$nearbySprites = Collections.emptySet();
    @Unique private volatile int texcull$lastDistance = -1;
    @Unique private volatile int texcull$lastCamChunkX = Integer.MIN_VALUE;
    @Unique private volatile int texcull$lastCamChunkZ = Integer.MIN_VALUE;

    // Failure tracking — retry every call, but cap log spam
    @Unique private int texcull$failCount = 0;
    @Unique private static final int LOG_EVERY_N_FAILS = 50;

    @Inject(method = "onRenderListUpdated", at = @At("TAIL"), remap = false)
    private void texcull$onRenderListUpdated(List<?> renderLists, CallbackInfo ci) {
        this.texcull$lastRenderLists = renderLists;
        if (TexCullConfig.enabled && TexCullConfig.maxAnimationDistance < 17) {
            this.texcull$tryRebuild(renderLists);
        }
    }

    @Inject(method = "tickVisibleRenders", at = @At("HEAD"), remap = false)
    private void texcull$publishNearbySet(CallbackInfo ci) {
        if (!TexCullConfig.enabled || TexCullConfig.maxAnimationDistance >= 17) {
            FrameTracker.nearbyModeActive = false;
            return;
        }

        List<?> lists = this.texcull$lastRenderLists;
        if (lists != null) {
            Entity cam = this.texcull$getCameraEntity();
            if (cam != null) {
                int cx = ((int) Math.floor(cam.x)) >> 4;
                int cz = ((int) Math.floor(cam.z)) >> 4;
                if (this.texcull$lastDistance != TexCullConfig.maxAnimationDistance
                        || this.texcull$lastCamChunkX != cx
                        || this.texcull$lastCamChunkZ != cz) {
                    this.texcull$tryRebuild(lists);
                }
            }
        }

        FrameTracker.nearbySpritesThisFrame = this.texcull$nearbySprites;
        FrameTracker.nearbyModeActive = true;
    }

    @Unique
    private Entity texcull$getCameraEntity() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return null;
        Entity cam = mc.getCamera();
        return (cam != null) ? cam : mc.player;
    }

    @Unique
    private void texcull$tryRebuild(List<?> renderLists) {
        if (renderLists == null) return;

        try {
            if (!this.texcull$methodsResolved) {
                ClassLoader cl = this.getClass().getClassLoader();
                MethodHandles.Lookup lookup = MethodHandles.lookup();

                Class<?> listClass    = Class.forName("org.embeddedt.embeddium.impl.render.chunk.lists.ChunkRenderList", true, cl);
                Class<?> iterClass    = Class.forName("org.embeddedt.embeddium.impl.util.iterator.ByteIterator", true, cl);
                Class<?> regionClass  = Class.forName("org.embeddedt.embeddium.impl.render.chunk.region.RenderRegion", true, cl);
                Class<?> sectionClass = Class.forName("org.embeddedt.embeddium.impl.render.chunk.RenderSection", true, cl);
                Class<?> dataClass    = Class.forName("org.embeddedt.embeddium.impl.render.chunk.data.MinecraftBuiltRenderSectionData", true, cl);

                this.texcull$dataClass                 = dataClass;
                this.texcull$getRegionMH               = lookup.unreflect(listClass.getMethod("getRegion"));
                try {
                    this.texcull$getSectionsWithSpritesCountMH = lookup.unreflect(listClass.getMethod("getSectionsWithSpritesCount"));
                } catch (NoSuchMethodException ignored) {
                    this.texcull$getSectionsWithSpritesCountMH = null;
                }
                this.texcull$sectionsWithSpritesIterMH = lookup.unreflect(listClass.getMethod("sectionsWithSpritesIterator"));
                this.texcull$iterHasNextMH             = lookup.unreflect(iterClass.getMethod("hasNext"));

                Method nextByteMethod;
                try {
                    nextByteMethod = iterClass.getMethod("nextByteAsInt");
                } catch (NoSuchMethodException e) {
                    nextByteMethod = iterClass.getMethod("nextByte");
                }
                this.texcull$iterNextByteMH = lookup.unreflect(nextByteMethod);
                this.texcull$getSectionMH   = lookup.unreflect(regionClass.getMethod("getSection", int.class));
                this.texcull$getChunkXMH    = lookup.unreflect(texcull$findMethod(sectionClass, "getChunkX", "getSectionX", "getOriginX"));
                this.texcull$getChunkZMH    = lookup.unreflect(texcull$findMethod(sectionClass, "getChunkZ", "getSectionZ", "getOriginZ"));
                this.texcull$getBuiltContextMH = lookup.unreflect(texcull$findMethod(sectionClass,
                        "getBuiltContext", "getBuiltData", "getCompiledSection", "getContext"));

                Field animatedSpritesField = dataClass.getField("animatedSprites");
                this.texcull$animatedSpritesGetterMH = lookup.unreflectGetter(animatedSpritesField);

                this.texcull$methodsResolved = true;
                TexCull.LOGGER.info("[TexCull] GenericSectionSpriteTicker MethodHandles resolved OK.");
            }

            Entity cam = this.texcull$getCameraEntity();
            if (cam == null) return;
            int camCX = ((int) Math.floor(cam.x)) >> 4;
            int camCZ = ((int) Math.floor(cam.z)) >> 4;
            int maxDist = TexCullConfig.maxAnimationDistance;

            // Identity-backed Set: O(1) reference comparison (==) in TextureAtlasSpriteMixin.tick()
            Set<Object> nearby = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
            int totalSections = 0;
            int nearbySections = 0;

            for (Object renderList : renderLists) {
                if (renderList == null) continue;
                if (this.texcull$getSectionsWithSpritesCountMH != null
                        && (int) this.texcull$getSectionsWithSpritesCountMH.invoke(renderList) == 0) {
                    continue;
                }

                Object region = this.texcull$getRegionMH.invoke(renderList);
                Object iter   = this.texcull$sectionsWithSpritesIterMH.invoke(renderList);
                if (region == null || iter == null) continue;

                while ((boolean) this.texcull$iterHasNextMH.invoke(iter)) {
                    totalSections++;
                    Object rawIdx = this.texcull$iterNextByteMH.invoke(iter);
                    if (rawIdx == null) continue;
                    int idx = ((Number) rawIdx).intValue();

                    Object section = this.texcull$getSectionMH.invoke(region, idx);
                    if (section == null) continue;

                    int cx = ((Number) this.texcull$getChunkXMH.invoke(section)).intValue();
                    int cz = ((Number) this.texcull$getChunkZMH.invoke(section)).intValue();

                    if (Math.max(Math.abs(cx - camCX), Math.abs(cz - camCZ)) <= maxDist) {
                        nearbySections++;
                        Object built = this.texcull$getBuiltContextMH.invoke(section);
                        if (built != null && this.texcull$dataClass.isInstance(built)) {
                            Object sprites = this.texcull$animatedSpritesGetterMH.invoke(built);
                            if (sprites instanceof Collection<?>) {
                                nearby.addAll((Collection<?>) sprites);
                            }
                        }
                    }
                }
            }

            this.texcull$nearbySprites  = nearby;
            this.texcull$lastDistance   = maxDist;
            this.texcull$lastCamChunkX  = camCX;
            this.texcull$lastCamChunkZ  = camCZ;
            FrameTracker.nearbySpriteSections = nearbySections;
            FrameTracker.totalSpriteSections  = totalSections;
            this.texcull$failCount = 0;

        } catch (Throwable t) {
            this.texcull$failCount++;
            if (this.texcull$failCount == 1 || this.texcull$failCount % LOG_EVERY_N_FAILS == 0) {
                TexCull.LOGGER.warn("[TexCull] Distance sprite rebuild failed (attempt {}): {} — {}",
                        this.texcull$failCount,
                        t.getClass().getSimpleName(),
                        t.getMessage());
            }
        }
    }

    @Unique
    private static Method texcull$findMethod(Class<?> cls, String... names) throws NoSuchMethodException {
        for (String name : names) {
            try {
                return cls.getMethod(name);
            } catch (NoSuchMethodException ignored) {}
        }
        throw new NoSuchMethodException(cls.getName() + ".[" + String.join("|", names) + "]()");
    }
}
