package com.chicken.randomthings.mixin.client;

import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SingleQuadParticle.class)
public interface EmitterQuadAccessor
{

    @Accessor("quadSize")
    float emitter$getQuadSize();

    @Accessor("quadSize")
    void emitter$setQuadSize(float value);
}
