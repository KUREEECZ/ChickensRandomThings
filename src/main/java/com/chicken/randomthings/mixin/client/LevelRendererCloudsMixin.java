package com.chicken.randomthings.mixin.client;

import com.chicken.randomthings.client.window.SkyCapture;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererCloudsMixin
{

    @Inject(method = "renderClouds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;setupRenderState()V", shift = At.Shift.AFTER))
    private void chickensrandomthings$useWindowCaptureTarget(CallbackInfo callback)
    {
        // The extra cloud pass goes into the window capture. Normal cloud rendering
        // keeps its usual target.
        SkyCapture.bindCloudCaptureTarget();
    }
}
