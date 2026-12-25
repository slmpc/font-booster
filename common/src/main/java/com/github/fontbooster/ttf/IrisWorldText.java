package com.github.fontbooster.ttf;

import com.mojang.logging.LogUtils;

import java.util.function.BooleanSupplier;

public final class IrisWorldText {
    // World and GUI text share the same FontSet. Limit fallback to the current world batch.
    public static final ScopedValue<Boolean> VANILLA_TTF = ScopedValue.newInstance();
    private static final BooleanSupplier SHADERS_ACTIVE = findIris();

    private IrisWorldText() {}

    public static boolean shadersActive() {
        return SHADERS_ACTIVE.getAsBoolean();
    }

    // Iris is optional on both loaders. Cache the API lookup, not the active shader pack.
    private static BooleanSupplier findIris() {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object iris = api.getMethod("getInstance").invoke(null);
            var inUse = api.getMethod("isShaderPackInUse");
            return new BooleanSupplier() {
                private boolean failed;

                @Override
                public boolean getAsBoolean() {
                    if (failed) return false;
                    try {
                        return (boolean) inUse.invoke(iris);
                    } catch (ReflectiveOperationException e) {
                        failed = true;
                        LogUtils.getLogger().warn("Could not query the active Iris shader pack", e);
                        return false;
                    }
                }
            };
        } catch (ClassNotFoundException ignored) {
            return () -> false;
        } catch (ReflectiveOperationException | LinkageError e) {
            LogUtils.getLogger().warn("Could not initialize Iris font compatibility", e);
            return () -> false;
        }
    }
}
