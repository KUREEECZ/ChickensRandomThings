package com.chicken.randomthings.client.sign;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.server.packs.resources.ResourceManager;

public final class FuturisticSignModel
{

    private static final AuthoredSignMesh MESH = new AuthoredSignMesh("futuristic_sign");

    private FuturisticSignModel()
    {
    }

    public static void reload(ResourceManager resources)
    {
        MESH.reload(resources);
    }

    public static float extraDepth()
    {
        return MESH.extraDepth();
    }

    public static ModelPart bakeRoot()
    {
        return MESH.bakeRoot();
    }
}
