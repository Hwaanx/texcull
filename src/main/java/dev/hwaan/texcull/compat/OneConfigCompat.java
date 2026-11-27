package dev.hwaan.texcull.compat;

import java.lang.reflect.Method;

import dev.hwaan.texcull.TexCull;
import dev.hwaan.texcull.config.TexCullConfig;

/**
 * Dynamic integration for Polyfrost OneConfig.
 *
 * Uses reflection to register with OneConfig's ConfigManager if present,
 * without any hard compile-time dependency.
 */
public class OneConfigCompat {

    public static class TexCullConfigHolder {
        public boolean enabled = true;
        public boolean debugLogging = false;

        public TexCullConfigHolder() {
            this.enabled = TexCullConfig.enabled;
            this.debugLogging = TexCullConfig.debugLogging;
        }
    }

    private static TexCullConfigHolder holder = null;

    public static void tryRegister() {
        try {
            ClassLoader cl = OneConfigCompat.class.getClassLoader();
            Class<?> managerClass = Class.forName("org.polyfrost.oneconfig.api.config.v1.ConfigManager", true, cl);
            Method activeMethod = managerClass.getMethod("active");
            Object activeManager = activeMethod.invoke(null);

            if (activeManager != null) {
                holder = new TexCullConfigHolder();
                Method registerMethod = activeManager.getClass().getMethod("register", Object.class, String.class);
                registerMethod.invoke(activeManager, holder, "texcull.json");
                TexCull.LOGGER.info("[TexCull] Successfully registered with OneConfig!");
            }
        } catch (Throwable t) {
            // OneConfig not installed or incompatible - skip integration
            TexCull.LOGGER.info("[TexCull] OneConfig not found or incompatible - skipping OneConfig integration.");
        }
    }

    public static void sync() {
        if (holder != null) {
            holder.enabled = TexCullConfig.enabled;
            holder.debugLogging = TexCullConfig.debugLogging;
        }
    }
}
