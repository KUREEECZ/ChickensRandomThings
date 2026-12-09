package com.chicken.randomthings.mixin.client;

import com.chicken.randomthings.client.emitter.EmitterParticles;
import com.chicken.randomthings.client.emitter.ParticleAccess;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public abstract class EmitterParticleEngineMixin
{

    @Inject(method = "clearParticles", at = @At("TAIL"))
    private void chickensrandomthings$clear(CallbackInfo ci)
    {
        EmitterParticles.engineCleared();
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/Particle;getRenderType()Lnet/minecraft/client/particle/ParticleRenderType;"))
    private ParticleRenderType chickensrandomthings$opacity(Particle particle, Operation<ParticleRenderType> original)
    {
        return EmitterParticles.renderType(particle, original.call(particle));
    }

    @WrapOperation(method = "tickParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/Particle;tick()V"))
    private void chickensrandomthings$tick(Particle particle, Operation<Void> original)
    {
        var state = ((ParticleAccess) particle).emitter$getState();
        if (state == null)
        {
            original.call(particle);
        }
        else
        {
            EmitterParticles.tickManaged(particle, state, () -> original.call(particle));
        }
    }

    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void chickensrandomthings$limitChildren(ParticleOptions options, double x, double y, double z, double vx,
            double vy, double vz, CallbackInfoReturnable<Particle> cir)
    {
        if (EmitterParticles.suppressChild())
        {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "createParticle", at = @At("RETURN"))
    private void chickensrandomthings$inherit(ParticleOptions options, double x, double y, double z, double vx,
            double vy, double vz, CallbackInfoReturnable<Particle> cir)
    {
        EmitterParticles.attachChild(cir.getReturnValue());
    }
}
