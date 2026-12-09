package com.chicken.randomthings.client.emitter;

import com.chicken.randomthings.ChickensRandomThings;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import java.io.UncheckedIOException;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

public final class EmitterShaders
{

    private static ShaderInstance tint;

    private EmitterShaders()
    {
    }

    public static ShaderInstance tint()
    {
        return tint;
    }

    public static void register(RegisterShadersEvent event)
    {
        try
        {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, "emitter_tint"),
                    DefaultVertexFormat.PARTICLE), shader -> tint = shader);
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException("Could not load emitter tint shader", exception);
        }
    }
}
