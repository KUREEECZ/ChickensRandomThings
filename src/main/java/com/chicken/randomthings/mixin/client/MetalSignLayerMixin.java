package com.chicken.randomthings.mixin.client;

import com.chicken.randomthings.client.sign.MetalSignModel;
import com.chicken.randomthings.client.sign.StyledSignModels;
import com.chicken.randomthings.sign.MetalSignBlock;
import com.chicken.randomthings.sign.SignStyle;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.LayerDefinitions;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replace only our material's default layer, keeping vanilla world and editor
 * rendering in sync.
 */
@Mixin(LayerDefinitions.class)
public abstract class MetalSignLayerMixin
{

    @Inject(method = "createRoots", at = @At("RETURN"), cancellable = true)
    private static void metalSignLayer(CallbackInfoReturnable<Map<ModelLayerLocation, LayerDefinition>> result)
    {
        var layers = new HashMap<>(result.getReturnValue());
        layers.put(ModelLayers.createSignModelName(MetalSignBlock.MATERIAL), MetalSignModel.createLayer());
        for (var style : SignStyle.values())
        {
            layers.put(ModelLayers.createSignModelName(style.material()), StyledSignModels.createLayer(style));
        }
        result.setReturnValue(Map.copyOf(layers));
    }
}
