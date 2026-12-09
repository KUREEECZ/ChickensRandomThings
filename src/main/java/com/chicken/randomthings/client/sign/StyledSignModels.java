package com.chicken.randomthings.client.sign;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.registry.ModBlockEntities;
import com.chicken.randomthings.sign.SignStyle;
import java.util.function.Function;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterNamedRenderTypesEvent;

public final class StyledSignModels
{

    private StyledSignModels()
    {
    }

    public static void renderTypes(RegisterNamedRenderTypesEvent event)
    {
        event.register(ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, "sign_translucent"),
                RenderType.translucent(), RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
    }

    public static void register(EntityRenderersEvent.RegisterRenderers event)
    {
        event.registerBlockEntityRenderer(ModBlockEntities.FUTURISTIC_SIGN_BLOCK_ENTITY.get(),
                context -> new StyledSignRenderer(context, SignStyle.FUTURISTIC));
        event.registerBlockEntityRenderer(ModBlockEntities.HOLOGRAM_SIGN_BLOCK_ENTITY.get(),
                context -> new StyledSignRenderer(context, SignStyle.HOLOGRAM));
    }

    public static void setup(FMLClientSetupEvent event)
    {
        event.enqueueWork(() ->
        {
            for (var style : SignStyle.values())
            {
                Sheets.SIGN_MATERIALS.put(style.material(), new Material(Sheets.SIGN_SHEET, ResourceLocation
                        .fromNamespaceAndPath(ChickensRandomThings.MOD_ID, "entity/signs/" + style.getSerializedName()))
                {

                    @Override
                    public RenderType renderType(Function<ResourceLocation, RenderType> ignored)
                    {
                        return RenderType.entityTranslucent(atlasLocation());
                    }
                });
            }
        });
    }

    public static float extraDepth(WoodType material)
    {
        if (material == SignStyle.FUTURISTIC.material())
        {
            return FuturisticSignModel.extraDepth();
        }
        if (material == SignStyle.HOLOGRAM.material())
        {
            return HologramSignModel.extraDepth();
        }
        return 0;
    }

    public static LayerDefinition createLayer(SignStyle style)
    {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        // Both styles use authored JSON geometry through the model-set bake hook.
        root.addOrReplaceChild("sign", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("stick", CubeListBuilder.create(), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }
}
