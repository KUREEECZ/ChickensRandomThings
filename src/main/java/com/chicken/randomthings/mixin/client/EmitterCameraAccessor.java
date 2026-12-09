package com.chicken.randomthings.mixin.client;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface EmitterCameraAccessor
{

    @Invoker("setPosition")
    void emitter$position(double x, double y, double z);

    @Invoker("setRotation")
    void emitter$rotation(float yaw, float pitch);
}
