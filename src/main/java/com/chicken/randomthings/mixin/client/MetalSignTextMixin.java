package com.chicken.randomthings.mixin.client;

import com.chicken.randomthings.client.MetalSignRenderer;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SignRenderer.class)
public abstract class MetalSignTextMixin {
    @Inject(method = "getTextOffset", at = @At("RETURN"), cancellable = true)
    private void offsetMetalText(CallbackInfoReturnable<Vec3> result) {
        if ((Object) this instanceof MetalSignRenderer metal) result.setReturnValue(metal.surfaceTextOffset(result.getReturnValue()));
    }
}
