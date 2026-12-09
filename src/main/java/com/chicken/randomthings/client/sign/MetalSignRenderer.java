package com.chicken.randomthings.client.sign;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.world.phys.Vec3;

/**
 * Use native sign text rendering, moving both text planes out to the thicker
 * board's surfaces.
 */
public final class MetalSignRenderer extends SignRenderer implements SignTextDepth
{

    public MetalSignRenderer(BlockEntityRendererProvider.Context context)
    {
        super(context);
    }

    public Vec3 surfaceTextOffset(Vec3 original)
    {
        return original.add(0, 0, MetalSignModel.EXTRA_DEPTH * getSignModelRenderScale() / 16);
    }
}
