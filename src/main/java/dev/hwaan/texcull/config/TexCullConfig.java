package dev.hwaan.texcull.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;
import dev.hwaan.texcull.TexCull;

/**
 * Configuration manager for TexCull.
 *
 * Implements Rule 3:
 * Provides an on/off config so optimizations can be toggled to compare performance.
 *
 * Checks in order of precedence:
 * 1. Java System Properties (e.g. -Dtexcull.enabled=false)
 * 2. Configuration file at .minecraft/config/texcull.properties
 * 3. Default fallback values (all optimizations enabled by default)
 */
public class TexCullConfig {

    private static final String CONFIG_FILE_NAME = "config/texcull.properties";

    // Master switch to enable/disable all TexCull optimizations
    public static boolean enabled = true;

    // Feature switch specifically for animated sprite culling
    public static boolean cullAnimatedTextures = true;

    // Max distance in chunks to animate textures (1-16 chunks, 17 = Unlimited)
    public static int maxAnimationDistance = 4;

    // Show TexCull telemetry on the F3 debug overlay
    public static boolean showF3Debug = true;

    // Verbose logging toggle for debugging which sprites are culled
    public static boolean debugLogging = false;

    /**
     * Loads configuration from file and system properties.
     * Called once during client startup (TexCull.initClient()).
     */
    public static void load() {
        File configFile = new File(CONFIG_FILE_NAME);
        Properties props = new Properties();

        // 1. Load existing file if present
        if (configFile.exists()) {
            try (FileInputStream in = new FileInputStream(configFile)) {
                props.load(in);
                enabled = Boolean.parseBoolean(props.getProperty("enabled", "true"));
                cullAnimatedTextures = Boolean.parseBoolean(props.getProperty("cullAnimatedTextures", "true"));
                maxAnimationDistance = parseDistance(props.getProperty("maxAnimationDistance", "4"));
                showF3Debug = Boolean.parseBoolean(props.getProperty("showF3Debug", "true"));
                debugLogging = Boolean.parseBoolean(props.getProperty("debugLogging", "false"));
            } catch (IOException e) {
                TexCull.LOGGER.error("[TexCull] Failed to read config file, using defaults.", e);
            }
        } else {
            // Save defaults to create the file for the user
            saveDefaults(configFile);
        }

        // 2. Allow JVM system property overrides (ideal for quick benchmark arguments)
        // e.g. -Dtexcull.enabled=false
        String sysEnabled = System.getProperty("texcull.enabled");
        if (sysEnabled != null) {
            enabled = Boolean.parseBoolean(sysEnabled);
        }

        String sysCull = System.getProperty("texcull.cullAnimatedTextures");
        if (sysCull != null) {
            cullAnimatedTextures = Boolean.parseBoolean(sysCull);
        }

        String sysDebug = System.getProperty("texcull.debugLogging");
        if (sysDebug != null) {
            debugLogging = Boolean.parseBoolean(sysDebug);
        }

        String sysDist = System.getProperty("texcull.maxAnimationDistance");
        if (sysDist != null) {
            maxAnimationDistance = parseDistance(sysDist);
        }

        String sysF3 = System.getProperty("texcull.showF3Debug");
        if (sysF3 != null) {
            showF3Debug = Boolean.parseBoolean(sysF3);
        }

        TexCull.LOGGER.info("[TexCull] Config loaded: enabled={}, cullAnimatedTextures={}, maxAnimationDistance={}, showF3Debug={}, debugLogging={}",
                enabled, cullAnimatedTextures, maxAnimationDistance, showF3Debug, debugLogging);
    }

    /**
     * Saves current runtime configuration back to disk.
     */
    public static void save() {
        File configFile = new File(CONFIG_FILE_NAME);
        try {
            File parent = configFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            Properties props = new Properties();
            props.setProperty("enabled", String.valueOf(enabled));
            props.setProperty("cullAnimatedTextures", String.valueOf(cullAnimatedTextures));
            props.setProperty("maxAnimationDistance", String.valueOf(maxAnimationDistance));
            props.setProperty("showF3Debug", String.valueOf(showF3Debug));
            props.setProperty("debugLogging", String.valueOf(debugLogging));

            try (FileOutputStream out = new FileOutputStream(configFile)) {
                props.store(out, "TexCull Configuration - Client-side Texture Optimization");
            }
        } catch (IOException e) {
            TexCull.LOGGER.error("[TexCull] Failed to save config file.", e);
        }
    }

    private static void saveDefaults(File configFile) {
        try {
            File parent = configFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            Properties props = new Properties();
            props.setProperty("enabled", "true");
            props.setProperty("cullAnimatedTextures", "true");
            props.setProperty("maxAnimationDistance", "4");
            props.setProperty("showF3Debug", "true");
            props.setProperty("debugLogging", "false");

            try (FileOutputStream out = new FileOutputStream(configFile)) {
                props.store(out, "TexCull Configuration - Client-side Texture Optimization");
            }
        } catch (IOException e) {
            TexCull.LOGGER.warn("[TexCull] Could not create default config file.", e);
        }
    }

    private static int parseDistance(String raw) {
        try {
            int val = Integer.parseInt(raw.trim());
            return Math.max(1, Math.min(17, val));
        } catch (NumberFormatException e) {
            return 4;
        }
    }
}
