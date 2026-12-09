package com.chicken.randomthings.client.sign;

import com.chicken.randomthings.registry.ModBlockEntities;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class MetalSignModel
{

    public static final float EXTRA_DEPTH = .5F;

    private MetalSignModel()
    {
    }

    public static void register(EntityRenderersEvent.RegisterRenderers event)
    {
        event.registerBlockEntityRenderer(ModBlockEntities.METAL_SIGN_BLOCK_ENTITY.get(), MetalSignRenderer::new);
    }

    public static LayerDefinition createLayer()
    {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        // Grow geometry only: the existing 64x32 painting keeps exactly the same UV
        // layout.
        root.addOrReplaceChild("sign", CubeListBuilder.create().texOffs(0, 0).addBox(-12, -14, -1, 24, 12, 2,
                new CubeDeformation(0, 0, EXTRA_DEPTH)), PartPose.ZERO);
        // Vanilla toggles the entire "stick" part for standing/wall signs and editor
        // previews.
        root.addOrReplaceChild("stick", CubeListBuilder.create().texOffs(0, 14).addBox(-10, -2, -1, 2, 14, 2)
                .texOffs(8, 14).addBox(8, -2, -1, 2, 14, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }
}
