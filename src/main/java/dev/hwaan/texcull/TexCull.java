package dev.hwaan.texcull;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;

import net.minecraft.client.options.KeyBinding;

/**
 * Main entrypoint for TexCull.
 *
 * Implements both Fabric and OSL client initializers so the mod
 * starts reliably regardless of launcher/environment.
 */
public class TexCull implements net.fabricmc.api.ClientModInitializer,
        net.ornithemc.osl.entrypoints.api.client.ClientModInitializer {

    public static final Logger LOGGER = LogManager.getLogger("TexCull");
    public static final String MOD_ID = "texcull";

    // Global in-game toggle keybind (default: Key 'O')
    public static KeyBinding toggleKeyBinding;

    private static boolean initialized = false;

    @Override
    public void onInitializeClient() {
        init();
    }

    @Override
    public void initClient() {
        init();
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        // Load config from file / system properties
        dev.hwaan.texcull.config.TexCullConfig.load();

        // Instantiate global toggle keybind (default: Key 'O')
        toggleKeyBinding = new KeyBinding("key.texcull.toggle", Keyboard.KEY_O, "key.categories.misc");

        // Also try OSL registry if present
        try {
            net.ornithemc.osl.keybinds.api.KeyBindingEvents.REGISTER_KEYBINDS.register(registry -> {
                registry.register(toggleKeyBinding);
            });
        } catch (Throwable ignored) {
        }

        // Try OneConfig integration if present
        dev.hwaan.texcull.compat.OneConfigCompat.tryRegister();

        LOGGER.info("[TexCull] v1.1.0 initialized. Animated texture culling is {}.",
                dev.hwaan.texcull.config.TexCullConfig.enabled ? "ENABLED" : "DISABLED");
    }
}
