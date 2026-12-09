package com.chicken.randomthings.mixin.client;

import com.chicken.randomthings.client.sign.FuturisticSignModel;
import com.chicken.randomthings.client.sign.HologramSignModel;
import com.chicken.randomthings.sign.SignStyle;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityModelSet.class)
public abstract class HologramSignModelMixin
{

    @Inject(method = "onResourceManagerReload", at = @At("HEAD"))
    private void loadHologramModel(ResourceManager resources, CallbackInfo callback)
    {
        HologramSignModel.reload(resources);
        FuturisticSignModel.reload(resources);
    }

    @Inject(method = "bakeLayer", at = @At("HEAD"), cancellable = true)
    private void bakeHologramModel(ModelLayerLocation layer, CallbackInfoReturnable<ModelPart> result)
    {
        if (layer.equals(ModelLayers.createSignModelName(SignStyle.HOLOGRAM.material())))
        {
            result.setReturnValue(HologramSignModel.bakeRoot());
        }
        else if (layer.equals(ModelLayers.createSignModelName(SignStyle.FUTURISTIC.material())))
        {
            result.setReturnValue(FuturisticSignModel.bakeRoot());
        }
    }
}
