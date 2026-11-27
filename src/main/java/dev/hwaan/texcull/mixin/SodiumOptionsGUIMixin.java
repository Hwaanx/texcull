package dev.hwaan.texcull.mixin;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.hwaan.texcull.TexCull;

/**
 * Mixin that injects a "TexCull" page into the Sodium/Celeritas/Argentum
 * options GUI sidebar — the same sidebar where Sarcio, Argentum Extras,
 * and Cera add their pages.
 *
 * Uses remap=false because SodiumOptionsGUI is NOT a vanilla Minecraft class.
 * Uses "targets" string so the class doesn't need to exist at compile time.
 * All Sodium API calls are done via reflection to avoid compile dependencies.
 *
 * The mixin plugin (TexCullMixinPlugin) ensures this mixin is only applied
 * when SodiumOptionsGUI actually exists at runtime.
 */
@Mixin(targets = "me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI", remap = false)
public class SodiumOptionsGUIMixin {

    /**
     * Injects at the end of the SodiumOptionsGUI constructor to append
     * our TexCull options page to the sidebar page list.
     */
    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void texcull$addOptionsPage(CallbackInfo ci) {
        try {
            texcull$injectPage();
        } catch (Throwable t) {
            TexCull.LOGGER.warn("[TexCull] Failed to inject Sodium options page", t);
        }
    }

    /**
     * Uses reflection to build and inject an OptionPage into the pages list.
     *
     * Sodium's options architecture (used by Celeritas/Argentum):
     *   SodiumOptionsGUI has a List<OptionPage> pages field
     *   OptionPage has constructor(Text name, ImmutableList<OptionGroup> groups)
     *   OptionGroup uses a builder: OptionGroup.createBuilder().add(option).build()
     *   OptionImpl uses a builder: OptionImpl.createBuilder(type, storage).set...().build()
     *
     * We build all of this via reflection so there's zero compile dependency.
     */
    @SuppressWarnings("unchecked")
    private void texcull$injectPage() throws Exception {
        ClassLoader cl = this.getClass().getClassLoader();

        // --- Resolve all Sodium classes ---
        Class<?> optionPageClass = cl.loadClass(
                "me.jellysquid.mods.sodium.client.gui.options.OptionPage");
        Class<?> optionGroupClass = cl.loadClass(
                "me.jellysquid.mods.sodium.client.gui.options.OptionGroup");
        Class<?> optionImplClass = cl.loadClass(
                "me.jellysquid.mods.sodium.client.gui.options.OptionImpl");
        Class<?> optionBindingClass = cl.loadClass(
                "me.jellysquid.mods.sodium.client.gui.options.binding.OptionBinding");
        Class<?> optionStorageClass = cl.loadClass(
                "me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage");
        Class<?> tickBoxControlClass = cl.loadClass(
                "me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl");

        // Try to load Minecraft's Text class for the page name
        Class<?> textClass = cl.loadClass("net.minecraft.text.Text");
        Class<?> literalTextClass = cl.loadClass("net.minecraft.text.LiteralText");
        Constructor<?> literalTextCtor = literalTextClass.getConstructor(String.class);

        // --- Create the OptionBinding for our config ---
        // We'll create an anonymous inner proxy for OptionBinding
        // OptionBinding<S, T> has get(S storage) -> T and set(S storage, T value)
        Object texcullBinding = java.lang.reflect.Proxy.newProxyInstance(
                cl, new Class<?>[]{optionBindingClass},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("get".equals(name)) {
                        return dev.hwaan.texcull.config.TexCullConfig.enabled;
                    } else if ("set".equals(name)) {
                        boolean newVal = (Boolean) args[1];
                        dev.hwaan.texcull.config.TexCullConfig.enabled = newVal;
                        dev.hwaan.texcull.config.TexCullConfig.cullAnimatedTextures = newVal;
                        dev.hwaan.texcull.config.TexCullConfig.save();

                        // Sync to OneConfig if present
                        try {
                            dev.hwaan.texcull.compat.OneConfigCompat.sync();
                        } catch (Throwable ignored) {
                        }
                        return null;
                    } else if ("hashCode".equals(name)) {
                        return System.identityHashCode(proxy);
                    } else if ("equals".equals(name)) {
                        return proxy == args[0];
                    } else if ("toString".equals(name)) {
                        return "TexCullOptionBinding";
                    }
                    return null;
                });

        // --- Create the OptionStorage proxy ---
        // OptionStorage<T> has save() and T getData()
        Object texcullStorage = java.lang.reflect.Proxy.newProxyInstance(
                cl, new Class<?>[]{optionStorageClass},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("save".equals(name)) {
                        dev.hwaan.texcull.config.TexCullConfig.save();
                        return null;
                    } else if ("getData".equals(name)) {
                        // Return any non-null object as the "data"
                        return dev.hwaan.texcull.config.TexCullConfig.class;
                    } else if ("hashCode".equals(name)) {
                        return System.identityHashCode(proxy);
                    } else if ("equals".equals(name)) {
                        return proxy == args[0];
                    } else if ("toString".equals(name)) {
                        return "TexCullOptionStorage";
                    }
                    return null;
                });

        // --- Build the OptionImpl using its builder ---
        // OptionImpl.createBuilder(Class<V> type, OptionStorage<S> storage)
        Method createBuilder = optionImplClass.getMethod("createBuilder",
                Class.class, optionStorageClass);
        Object builder = createBuilder.invoke(null, boolean.class, texcullStorage);
        Class<?> builderClass = builder.getClass();

        // setName(Text name)
        // Some Sodium versions use String, some use Text — try Text first
        try {
            Method setName = builderClass.getMethod("setName", textClass);
            setName.invoke(builder, literalTextCtor.newInstance("TexCull Optimization"));
        } catch (NoSuchMethodException e) {
            // Try String variant
            Method setName = builderClass.getMethod("setName", String.class);
            setName.invoke(builder, "TexCull Optimization");
        }

        // setTooltip(Text tooltip)
        try {
            Method setTooltip = builderClass.getMethod("setTooltip", textClass);
            setTooltip.invoke(builder,
                    literalTextCtor.newInstance("Enable or disable animated texture culling. "
                            + "When ON, textures not visible on screen skip GPU uploads for better performance."));
        } catch (NoSuchMethodException e) {
            try {
                Method setTooltip = builderClass.getMethod("setTooltip", String.class);
                setTooltip.invoke(builder,
                        "Enable or disable animated texture culling. "
                        + "When ON, textures not visible on screen skip GPU uploads for better performance.");
            } catch (NoSuchMethodException e2) {
                // No tooltip method available, skip
            }
        }

        // setControl(Function<Option<V>, Control<V>> controlProvider)
        // TickBoxControl constructor takes Option<Boolean>
        // We pass TickBoxControl::new as a Function
        Class<?> optionClass = cl.loadClass(
                "me.jellysquid.mods.sodium.client.gui.options.Option");
        Class<?> controlClass = cl.loadClass(
                "me.jellysquid.mods.sodium.client.gui.options.control.Control");

        // Create a Function proxy that constructs TickBoxControl
        Class<?> functionClass = Class.forName("java.util.function.Function");
        Constructor<?> tickBoxCtor = tickBoxControlClass.getConstructor(optionClass);
        Object controlFunction = java.lang.reflect.Proxy.newProxyInstance(
                cl, new Class<?>[]{functionClass},
                (proxy, method, args) -> {
                    if ("apply".equals(method.getName())) {
                        return tickBoxCtor.newInstance(args[0]);
                    }
                    return null;
                });

        // setControl accepts a ControlValueFormatter or a Function
        // In Celeritas/Sodium: setControl(Function<Option<V>, Control<V>>)
        // But some versions use setControl(Control control) directly
        try {
            Method setControl = builderClass.getMethod("setControl", functionClass);
            setControl.invoke(builder, controlFunction);
        } catch (NoSuchMethodException e) {
            // Some versions may use a different mechanism; skip gracefully
            TexCull.LOGGER.warn("[TexCull] Could not set TickBoxControl, trying alternative...");
        }

        // setBinding(OptionBinding<S, V> binding)
        Method setBinding = builderClass.getMethod("setBinding", optionBindingClass);
        setBinding.invoke(builder, texcullBinding);

        // setImpact — optional, skip if not found
        try {
            Class<?> impactClass = cl.loadClass(
                    "me.jellysquid.mods.sodium.client.gui.options.OptionImpact");
            Field lowField = impactClass.getField("LOW");
            Object lowImpact = lowField.get(null);
            Method setImpact = builderClass.getMethod("setImpact", impactClass);
            setImpact.invoke(builder, lowImpact);
        } catch (Throwable ignored) {
            // Impact label is optional
        }

        // Build the option
        Method buildOption = builderClass.getMethod("build");
        Object texcullOption = buildOption.invoke(builder);

        // --- Build OptionGroup ---
        // OptionGroup.createBuilder()
        Method createGroupBuilder = optionGroupClass.getMethod("createBuilder");
        Object groupBuilder = createGroupBuilder.invoke(null);
        Class<?> groupBuilderClass = groupBuilder.getClass();

        // groupBuilder.add(Option option)
        Method addOption = groupBuilderClass.getMethod("add", optionClass);
        addOption.invoke(groupBuilder, texcullOption);

        // groupBuilder.build() -> OptionGroup
        Method buildGroup = groupBuilderClass.getMethod("build");
        Object optionGroup = buildGroup.invoke(groupBuilder);

        // --- Build OptionPage ---
        // OptionPage(Text name, ImmutableList<OptionGroup> groups)
        Class<?> immutableListClass = cl.loadClass("com.google.common.collect.ImmutableList");
        Method immutableOf = immutableListClass.getMethod("of", Object.class);
        Object groupsList = immutableOf.invoke(null, optionGroup);

        // Build the page name
        Object pageName = literalTextCtor.newInstance("TexCull");

        Constructor<?> pageConstructor = optionPageClass.getConstructor(textClass, immutableListClass);
        Object texcullPage = pageConstructor.newInstance(pageName, groupsList);

        // --- Inject into pages list ---
        // Find the 'pages' field on SodiumOptionsGUI
        Field pagesField = null;
        Class<?> guiClass = this.getClass();

        // Walk up the class hierarchy to find 'pages'
        while (guiClass != null) {
            try {
                pagesField = guiClass.getDeclaredField("pages");
                break;
            } catch (NoSuchFieldException e) {
                guiClass = guiClass.getSuperclass();
            }
        }

        if (pagesField == null) {
            TexCull.LOGGER.warn("[TexCull] Could not find 'pages' field in SodiumOptionsGUI");
            return;
        }

        pagesField.setAccessible(true);
        Object pagesObj = pagesField.get(this);

        if (pagesObj instanceof List) {
            ((List<Object>) pagesObj).add(texcullPage);
            TexCull.LOGGER.info("[TexCull] Successfully added TexCull page to Sodium options sidebar!");
        } else {
            TexCull.LOGGER.warn("[TexCull] 'pages' field is not a List: {}", pagesObj.getClass().getName());
        }
    }
}
