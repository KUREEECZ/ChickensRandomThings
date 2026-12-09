package com.chicken.randomthings.mixin.client;

import com.chicken.randomthings.client.sign.SignTextDepth;
import com.chicken.randomthings.client.sign.StyledSignRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SignRenderer.class)
public abstract class MetalSignTextMixin
{

    @Inject(method = "getTextOffset", at = @At("RETURN"), cancellable = true)
    private void offsetMetalText(CallbackInfoReturnable<Vec3> result)
    {
        if ((Object) this instanceof SignTextDepth sign)
        {
            result.setReturnValue(sign.surfaceTextOffset(result.getReturnValue()));
        }
    }

    @Inject(method = "renderSignText", at = @At("HEAD"), cancellable = true)
    private void hologramFacingText(BlockPos pos, SignText text, PoseStack poses, MultiBufferSource buffers, int light,
            int lineHeight, int maxWidth, boolean front, CallbackInfo callback)
    {
        if ((Object) this instanceof StyledSignRenderer sign && !sign.faceVisible(front))
        {
            callback.cancel();
        }
    }
}
