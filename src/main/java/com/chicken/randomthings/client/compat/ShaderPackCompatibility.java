package com.chicken.randomthings.client.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.neoforged.fml.ModList;

/**
 * Optional access to Iris's public API; Iris is not a required mod dependency.
 */
public final class ShaderPackCompatibility
{
    private static final IrisAccess IRIS = findIris();

    private ShaderPackCompatibility()
    {
    }

    public static boolean isShaderPackActive()
    {
        return IRIS != null && IRIS.query(IRIS.packActive);
    }

    public static boolean isShadowPass()
    {
        return IRIS != null && IRIS.query(IRIS.shadowPass);
    }

    private static IrisAccess findIris()
    {
        if (!ModList.get().isLoaded("iris"))
        {
            return null;
        }
        try
        {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            var lookup = MethodHandles.publicLookup();
            var signature = MethodType.methodType(boolean.class);
            return new IrisAccess(lookup.findVirtual(api, "isShaderPackInUse", signature).bindTo(instance),
                    lookup.findVirtual(api, "isRenderingShadowPass", signature).bindTo(instance));
        }
        catch (ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Could not initialize Iris window compatibility", exception);
        }
    }

    private record IrisAccess(MethodHandle packActive, MethodHandle shadowPass)
    {
        boolean query(MethodHandle method)
        {
            try
            {
                return (boolean) method.invokeExact();
            }
            catch (Throwable exception)
            {
                throw new IllegalStateException("Could not query Iris rendering state", exception);
            }
        }
    }
}
