package com.chicken.randomthings.client.emitter;

import com.chicken.randomthings.emitter.EmitterSettings;
import com.chicken.randomthings.mixin.client.EmitterQuadAccessor;
import net.minecraft.client.particle.Particle;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Applies controls after native animation, so custom tick overrides cannot skip
 * them.
 */
public final class ManagedParticle
{

    public final EmitterSettings settings;
    final EmitterParticles.Budget owner;
    final long born;
    public final int lifetime;
    private int age;
    private final float sizeRandom;
    private float nativeSize;
    private double x;
    private double y;
    private double z;
    private double vx;
    private double vy;
    private double vz;
    boolean released;

    public ManagedParticle(Particle particle, EmitterSettings settings, EmitterParticles.Budget owner, long tick,
            RandomSource random)
    {
        this.settings = settings;
        this.owner = owner;
        born = tick;
        lifetime = settings.flag("lifetime")
                ? settings.integer("lifeMin")
                        + random.nextInt(settings.integer("lifeMax") - settings.integer("lifeMin") + 1)
                : Mth.clamp(particle.getLifetime(), 1, 1200);
        sizeRandom = (float) (1 + (random.nextDouble() * 2 - 1) * settings.number("sizeRandom"));
        ParticleAccess access = (ParticleAccess) particle;
        vx = access.emitter$getxd();
        vy = access.emitter$getyd();
        vz = access.emitter$getzd();
        if (particle instanceof EmitterQuadAccessor quad)
        {
            nativeSize = quad.emitter$getQuadSize();
        }
        if (settings.flag("lifetime"))
        {
            particle.setLifetime(lifetime);
        }
        appearance(particle);
    }

    public void before(Particle particle)
    {
        if (particle instanceof EmitterQuadAccessor quad)
        {
            quad.emitter$setQuadSize(nativeSize);
        }
        ParticleAccess p = (ParticleAccess) particle;
        x = p.emitter$getx();
        y = p.emitter$gety();
        z = p.emitter$getz();
        if (settings.flag("motion"))
        {
            particle.setParticleSpeed(0, 0, 0);
            p.emitter$setgravity(0);
            p.emitter$setfriction(1);
            p.emitter$sethasPhysics(false);
        }
        if (settings.flag("lifetime"))
        {
            particle.setLifetime(lifetime);
        }
    }

    public void after(Particle particle)
    {
        age++;
        ParticleAccess p = (ParticleAccess) particle;
        if (settings.flag("motion"))
        {
            // Native animation still ticks; replace only its displacement with controlled
            // physics.
            particle.setPos(x, y, z);
            p.emitter$setxo(x);
            p.emitter$setyo(y);
            p.emitter$setzo(z);
            p.emitter$sethasPhysics(settings.flag("particleCollision"));
            p.emitter$setstoppedByCollision(false);
            vy -= .04 * settings.number("gravity");
            vx = Mth.clamp(vx, -4, 4);
            vy = Mth.clamp(vy, -4, 4);
            vz = Mth.clamp(vz, -4, 4);
            particle.move(vx, vy, vz);
            if (settings.flag("particleCollision"))
            {
                if (Math.abs(p.emitter$getx() - x - vx) > .00001)
                {
                    vx = 0;
                }
                if (Math.abs(p.emitter$gety() - y - vy) > .00001)
                {
                    vy = 0;
                }
                if (Math.abs(p.emitter$getz() - z - vz) > .00001)
                {
                    vz = 0;
                }
            }
            double drag = settings.number("drag");
            vx *= drag;
            vy *= drag;
            vz *= drag;
            particle.setParticleSpeed(vx, vy, vz);
        }
        if (particle instanceof EmitterQuadAccessor quad)
        {
            nativeSize = quad.emitter$getQuadSize();
        }
        appearance(particle);
        if (age >= lifetime)
        {
            particle.remove();
        }
    }

    private void appearance(Particle particle)
    {
        float progress = Mth.clamp((float) age / lifetime, 0, 1);
        if (particle instanceof EmitterQuadAccessor quad)
        {
            quad.emitter$setQuadSize(nativeSize * sizeRandom
                    * (float) Mth.lerp(progress, settings.number("sizeStart"), settings.number("sizeEnd")));
        }
        if (settings.flag("tint"))
        {
            int a = settings.color("colorStart");
            int b = settings.color("colorEnd");
            particle.setColor(Mth.lerp(progress, (a >> 16 & 255) / 255F, (b >> 16 & 255) / 255F),
                    Mth.lerp(progress, (a >> 8 & 255) / 255F, (b >> 8 & 255) / 255F),
                    Mth.lerp(progress, (a & 255) / 255F, (b & 255) / 255F));
        }
        if (settings.flag("opacity"))
        {
            ((ParticleAccess) particle).emitter$setalpha(
                    (float) Mth.lerp(progress, settings.number("alphaStart"), settings.number("alphaEnd")));
        }
    }
}
