package dev.hwaan.texcull.compat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import dev.hwaan.texcull.TexCull;
import dev.hwaan.texcull.config.TexCullConfig;

/**
 * Dynamic integration for Argentum and Celeritas video options.
 *
 * Uses reflection and dynamic proxies so TexCull has zero compile-time
 * dependencies on Argentum or Celeritas, while natively adding a TexCull
 * tab to the sidebar menu alongside Argentum, Sarcio, and Cera.
 *
 * IMPORTANT: Every proxy InvocationHandler MUST handle hashCode/equals/toString
 * because Celeritas's applyChanges() puts Option objects into HashSet, which
 * calls hashCode() — returning null from an int-returning method causes NPE.
 */
public class ArgentumCompat {

    /** Cached page — built once on first open, reused for every subsequent pause. */
    private static Object cachedPage = null;
    private static boolean buildAttempted = false;

    /**
     * Returns a default Object method result for proxy handlers that don't
     * need custom behavior for hashCode/equals/toString.
     * Returns the sentinel UNHANDLED object when the method is not an Object method.
     */
    private static final Object UNHANDLED = new Object();

    private static Object handleObjectMethod(Object proxy, Method method, Object[] args) {
        switch (method.getName()) {
            case "hashCode":   return System.identityHashCode(proxy);
            case "equals":     return (proxy == (args != null && args.length > 0 ? args[0] : null));
            case "toString":   return "TexCullProxy(" + proxy.getClass().getSimpleName() + "@"
                                      + Integer.toHexString(System.identityHashCode(proxy)) + ")";
            default:           return UNHANDLED;
        }
    }

    public static Object createPage() {
        // Return the cached page if already built (Argentum calls create() every time the screen opens)
        if (buildAttempted) return cachedPage;
        buildAttempted = true;
        try {
            ClassLoader cl = ArgentumCompat.class.getClassLoader();

            Class<?> idClass = Class.forName("org.taumc.celeritas.api.options.OptionIdentifier", true, cl);
            Class<?> textClass = Class.forName("org.embeddedt.embeddium.impl.gui.framework.TextComponent", true, cl);
            Class<?> storageClass = Class.forName("org.taumc.celeritas.api.options.structure.OptionStorage", true, cl);
            Class<?> bindingClass = Class.forName("org.taumc.celeritas.api.options.binding.OptionBinding", true, cl);
            Class<?> optionClass = Class.forName("org.taumc.celeritas.api.options.structure.Option", true, cl);
            Class<?> optionImplClass = Class.forName("org.taumc.celeritas.api.options.structure.OptionImpl", true, cl);
            Class<?> groupClass = Class.forName("org.taumc.celeritas.api.options.structure.OptionGroup", true, cl);
            Class<?> pageClass = Class.forName("org.taumc.celeritas.api.options.structure.OptionPage", true, cl);
            Class<?> tickBoxClass = Class.forName("org.taumc.celeritas.api.options.control.TickBoxControl", true, cl);
            Class<?> sliderClass = Class.forName("org.taumc.celeritas.api.options.control.SliderControl", true, cl);
            Class<?> formatterClass = Class.forName("org.taumc.celeritas.api.options.control.ControlValueFormatter", true, cl);

            Method createId = idClass.getMethod("create", String.class, String.class);
            Method literal = textClass.getMethod("literal", String.class);

            Object pageId = createId.invoke(null, "texcull", "texcull");
            Object pageTitle = literal.invoke(null, "TexCull");

            // Shared OptionStorage proxy
            Object storage = Proxy.newProxyInstance(cl, new Class<?>[]{storageClass}, (proxy, method, args) -> {
                Object obj = handleObjectMethod(proxy, method, args);
                if (obj != UNHANDLED) return obj;
                String mName = method.getName();
                if ("save".equals(mName)) {
                    TexCullConfig.save();
                } else if ("getData".equals(mName)) {
                    return TexCullConfig.class;
                }
                return null;
            });

            // 1. Toggle option: Enable Animated Texture Culling
            Object toggleBinding = Proxy.newProxyInstance(cl, new Class<?>[]{bindingClass}, (proxy, method, args) -> {
                Object obj = handleObjectMethod(proxy, method, args);
                if (obj != UNHANDLED) return obj;
                String mName = method.getName();
                if ("getValue".equals(mName) || "get".equals(mName)) {
                    return TexCullConfig.enabled;
                } else if ("setValue".equals(mName) || "set".equals(mName)) {
                    boolean val = (Boolean) args[1];
                    TexCullConfig.enabled = val;
                    TexCullConfig.cullAnimatedTextures = val;
                    TexCullConfig.save();
                }
                return null;
            });

            Method createBuilder = optionImplClass.getMethod("createBuilder", Class.class, storageClass);
            Object toggleBuilder = createBuilder.invoke(null, Boolean.class, storage);
            Class<?> optBClass = toggleBuilder.getClass();

            optBClass.getMethod("setId", idClass).invoke(toggleBuilder, createId.invoke(null, "texcull", "enabled"));
            optBClass.getMethod("setName", textClass).invoke(toggleBuilder, literal.invoke(null, "Enable Animated Texture Culling"));
            optBClass.getMethod("setTooltip", textClass).invoke(toggleBuilder, literal.invoke(null, "Culls off-screen animated textures to improve frame rates and reduce GPU load."));

            Constructor<?> tickBoxCtor = tickBoxClass.getConstructor(optionClass);
            Function<?, ?> tickControlFn = opt -> {
                try {
                    return tickBoxCtor.newInstance(opt);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            };
            optBClass.getMethod("setControl", Function.class).invoke(toggleBuilder, tickControlFn);
            optBClass.getMethod("setBinding", bindingClass).invoke(toggleBuilder, toggleBinding);
            Object toggleOption = optBClass.getMethod("build").invoke(toggleBuilder);

            // 2. Slider option: Max Animation Distance (1-16 chunks, 17 = Unlimited)
            Object distanceBinding = Proxy.newProxyInstance(cl, new Class<?>[]{bindingClass}, (proxy, method, args) -> {
                Object obj = handleObjectMethod(proxy, method, args);
                if (obj != UNHANDLED) return obj;
                String mName = method.getName();
                if ("getValue".equals(mName) || "get".equals(mName)) {
                    return TexCullConfig.maxAnimationDistance;
                } else if ("setValue".equals(mName) || "set".equals(mName)) {
                    int val = (Integer) args[1];
                    TexCullConfig.maxAnimationDistance = Math.max(1, Math.min(17, val));
                    TexCullConfig.save();
                }
                return null;
            });

            Object distanceFormatter = Proxy.newProxyInstance(cl, new Class<?>[]{formatterClass}, (proxy, method, args) -> {
                Object obj = handleObjectMethod(proxy, method, args);
                if (obj != UNHANDLED) return obj;
                if ("format".equals(method.getName())) {
                    int val = (Integer) args[0];
                    String label = (val >= 17) ? "Unlimited" : (val + (val == 1 ? " Chunk" : " Chunks"));
                    return literal.invoke(null, label);
                }
                return null;
            });

            Object distBuilder = createBuilder.invoke(null, Integer.class, storage);
            optBClass.getMethod("setId", idClass).invoke(distBuilder, createId.invoke(null, "texcull", "max_animation_distance"));
            optBClass.getMethod("setName", textClass).invoke(distBuilder, literal.invoke(null, "Max Animation Distance"));
            optBClass.getMethod("setTooltip", textClass).invoke(distBuilder, literal.invoke(null,
                    "Maximum distance (in chunks) for animated textures to update. Animations beyond this range are culled unless also visible nearby."));

            Constructor<?> sliderCtor = sliderClass.getConstructor(optionClass, int.class, int.class, int.class, formatterClass);
            Function<?, ?> sliderControlFn = opt -> {
                try {
                    return sliderCtor.newInstance(opt, 1, 17, 1, distanceFormatter);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            };
            optBClass.getMethod("setControl", Function.class).invoke(distBuilder, sliderControlFn);
            optBClass.getMethod("setBinding", bindingClass).invoke(distBuilder, distanceBinding);
            Object distanceOption = optBClass.getMethod("build").invoke(distBuilder);

            // 3. Toggle option: Show F3 Debug Info
            Object f3Binding = Proxy.newProxyInstance(cl, new Class<?>[]{bindingClass}, (proxy, method, args) -> {
                Object obj = handleObjectMethod(proxy, method, args);
                if (obj != UNHANDLED) return obj;
                String mName = method.getName();
                if ("getValue".equals(mName) || "get".equals(mName)) {
                    return TexCullConfig.showF3Debug;
                } else if ("setValue".equals(mName) || "set".equals(mName)) {
                    TexCullConfig.showF3Debug = (Boolean) args[1];
                    TexCullConfig.save();
                }
                return null;
            });

            Object f3Builder = createBuilder.invoke(null, Boolean.class, storage);
            optBClass.getMethod("setId", idClass).invoke(f3Builder, createId.invoke(null, "texcull", "show_f3_debug"));
            optBClass.getMethod("setName", textClass).invoke(f3Builder, literal.invoke(null, "Show F3 Debug Info"));
            optBClass.getMethod("setTooltip", textClass).invoke(f3Builder, literal.invoke(null,
                    "Displays live TexCull culling stats and nearby sprite counts on the F3 debug screen."));
            optBClass.getMethod("setControl", Function.class).invoke(f3Builder, tickControlFn);
            optBClass.getMethod("setBinding", bindingClass).invoke(f3Builder, f3Binding);
            Object f3Option = optBClass.getMethod("build").invoke(f3Builder);

            // Build Group with all options
            Method createGroupBuilder = groupClass.getMethod("createBuilder");
            Object grpBuilder = createGroupBuilder.invoke(null);
            Class<?> grpBClass = grpBuilder.getClass();

            grpBClass.getMethod("setId", idClass).invoke(grpBuilder, createId.invoke(null, "texcull", "general"));
            grpBClass.getMethod("add", optionClass).invoke(grpBuilder, toggleOption);
            grpBClass.getMethod("add", optionClass).invoke(grpBuilder, distanceOption);
            grpBClass.getMethod("add", optionClass).invoke(grpBuilder, f3Option);
            Object group = grpBClass.getMethod("build").invoke(grpBuilder);

            // Build Page
            Constructor<?> pageCtor = pageClass.getConstructor(idClass, textClass, List.class);
            Object page = pageCtor.newInstance(pageId, pageTitle, Collections.singletonList(group));

            cachedPage = page;
            TexCull.LOGGER.info("[TexCull] Successfully built Argentum OptionPage!");
            return page;
        } catch (Throwable t) {
            TexCull.LOGGER.warn("[TexCull] Failed to build Argentum OptionPage: {}", t.getMessage());
            return null;
        }
    }
}
