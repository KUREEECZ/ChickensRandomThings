package com.chicken.randomthings.mixin.client;

import com.chicken.randomthings.client.emitter.EmitterParticles;
import com.chicken.randomthings.client.emitter.ManagedParticle;
import com.chicken.randomthings.client.emitter.ParticleAccess;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Particle.class)
public abstract class EmitterParticleMixin implements ParticleAccess
{

    @Accessor("rCol")
    public abstract float emitter$getRed();

    @Accessor("bCol")
    public abstract float emitter$getBlue();

    @Inject(method = "getLightColor", at = @At("HEAD"), cancellable = true)
    private void chickensrandomthings$previewLight(float partialTick, CallbackInfoReturnable<Integer> cir)
    {
        if (EmitterParticles.isPreview())
        {
            cir.setReturnValue(0xF000F0);
        }
    }

    @Unique
    private ManagedParticle chickensrandomthings$emitterState;

    public ManagedParticle emitter$getState()
    {
        return chickensrandomthings$emitterState;
    }

    public void emitter$setState(ManagedParticle state)
    {
        chickensrandomthings$emitterState = state;
    }

    @Accessor("x")
    public abstract double emitter$getx();

    @Accessor("x")
    public abstract void emitter$setx(double value);

    @Accessor("y")
    public abstract double emitter$gety();

    @Accessor("y")
    public abstract void emitter$sety(double value);

    @Accessor("z")
    public abstract double emitter$getz();

    @Accessor("z")
    public abstract void emitter$setz(double value);

    @Accessor("xo")
    public abstract double emitter$getxo();

    @Accessor("xo")
    public abstract void emitter$setxo(double value);

    @Accessor("yo")
    public abstract double emitter$getyo();

    @Accessor("yo")
    public abstract void emitter$setyo(double value);

    @Accessor("zo")
    public abstract double emitter$getzo();

    @Accessor("zo")
    public abstract void emitter$setzo(double value);

    @Accessor("xd")
    public abstract double emitter$getxd();

    @Accessor("xd")
    public abstract void emitter$setxd(double value);

    @Accessor("yd")
    public abstract double emitter$getyd();

    @Accessor("yd")
    public abstract void emitter$setyd(double value);

    @Accessor("zd")
    public abstract double emitter$getzd();

    @Accessor("zd")
    public abstract void emitter$setzd(double value);

    @Accessor("gravity")
    public abstract float emitter$getgravity();

    @Accessor("gravity")
    public abstract void emitter$setgravity(float value);

    @Accessor("friction")
    public abstract float emitter$getfriction();

    @Accessor("friction")
    public abstract void emitter$setfriction(float value);

    @Accessor("alpha")
    public abstract float emitter$getalpha();

    @Accessor("alpha")
    public abstract void emitter$setalpha(float value);

    @Accessor("hasPhysics")
    public abstract boolean emitter$gethasPhysics();

    @Accessor("hasPhysics")
    public abstract void emitter$sethasPhysics(boolean value);

    @Accessor("stoppedByCollision")
    public abstract boolean emitter$getstoppedByCollision();

    @Accessor("stoppedByCollision")
    public abstract void emitter$setstoppedByCollision(boolean value);
}
