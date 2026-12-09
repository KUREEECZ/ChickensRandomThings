package com.chicken.randomthings.client.emitter;

import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.emitter.EmitterBlock;
import com.chicken.randomthings.emitter.EmitterBlockEntity;
import com.chicken.randomthings.registry.ModBlockEntities;
import com.chicken.randomthings.registry.ModBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class EmitterRenderer implements BlockEntityRenderer<EmitterBlockEntity>
{

    public static void register(EntityRenderersEvent.RegisterRenderers event)
    {
        event.registerBlockEntityRenderer(ModBlockEntities.EMITTER_BLOCK_ENTITY.get(),
                context -> new EmitterRenderer());
    }

    @Override
    public void render(EmitterBlockEntity emitter, float partialTick, PoseStack poses, MultiBufferSource buffers,
            int light, int overlay)
    {
        var client = Minecraft.getInstance();
        if (!Feature.PARTICLE_EMITTER.isEnabled() || emitter.getBlockState().getValue(EmitterBlock.VISIBLE)
                || client.player == null)
        {
            return;
        }
        if (!client.player.getMainHandItem().is(ModBlocks.PARTICLE_EMITTER.asItem())
                && !client.player.getOffhandItem().is(ModBlocks.PARTICLE_EMITTER.asItem()))
        {
            return;
        }
        client.getBlockRenderer().renderSingleBlock(emitter.getBlockState().setValue(EmitterBlock.VISIBLE, true), poses,
                buffers, light, overlay);
    }
}
