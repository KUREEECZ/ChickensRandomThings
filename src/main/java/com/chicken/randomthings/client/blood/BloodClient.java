package com.chicken.randomthings.client.blood;

import com.chicken.randomthings.blood.BloodInteractions;
import com.chicken.randomthings.blood.BloodLogic;
import com.chicken.randomthings.registry.ModFluids;
import com.chicken.randomthings.registry.ModMobEffects;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Vector3f;

public final class BloodClient
{

    private static ResourceLocation id(String path)
    {
        return ResourceLocation.fromNamespaceAndPath("chickensrandomthings", path);
    }

    public static void extensions(RegisterClientExtensionsEvent event)
    {
        event.registerFluidType(extension(false), ModFluids.BLOOD_TYPE);
        event.registerFluidType(extension(true), ModFluids.GOLDEN_TYPE);
    }

    private static IClientFluidTypeExtensions extension(boolean golden)
    {
        String base = golden ? "golden_blood" : "blood";
        return new IClientFluidTypeExtensions()
        {

            @Override
            public ResourceLocation getStillTexture()
            {
                return id("block/" + base + "_still");
            }

            @Override
            public ResourceLocation getFlowingTexture()
            {
                return id("block/" + base + "_flow");
            }

            @Override
            public Vector3f modifyFogColor(Camera camera, float partial, ClientLevel level, int distance, float darken,
                    Vector3f old)
            {
                return golden ? new Vector3f(.55F, .32F, .045F) : new Vector3f(.28F, .008F, .02F);
            }

            @Override
            public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float distance, float partial,
                    float near, float far, FogShape shape)
            {
                RenderSystem.setShaderFogStart(-1);
                RenderSystem.setShaderFogEnd(golden ? 5 : 3);
                RenderSystem.setShaderFogShape(FogShape.SPHERE);
            }
        };
    }

    public static void setup(FMLClientSetupEvent event)
    {
        event.enqueueWork(() ->
        {
            for (var fluid : List.of(ModFluids.BLOOD, ModFluids.FLOWING_BLOOD, ModFluids.GOLDEN,
                    ModFluids.FLOWING_GOLDEN))
            {
                ItemBlockRenderTypes.setRenderLayer(fluid.get(), RenderType.translucent());
            }
        });
    }

    public static void overlay(RenderGuiLayerEvent.Post event)
    {
        var client = Minecraft.getInstance();
        if (!event.getName().equals(VanillaGuiLayers.CAMERA_OVERLAYS) || client.player == null
                || !client.options.getCameraType().isFirstPerson() || !BloodInteractions.enabled(true))
        {
            return;
        }
        var effect = client.player.getEffect(ModMobEffects.ADDICTION);
        if (effect == null)
        {
            return;
        }
        float fade = Math.min(1, effect.getDuration() / 40F);
        float strength = BloodLogic.inGolden(client.player) ? .28F : .72F;
        var g = event.getGuiGraphics();
        g.flush();
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1, 1, 1, fade * strength);
        g.blit(id("textures/misc/holy_addiction_overlay.png"), 0, 0, g.guiWidth(), g.guiHeight(), 0, 0, 128, 128, 128,
                128);
        g.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }

    private BloodClient()
    {
    }
}
