package com.chicken.randomthings.client.emitter;

import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.config.FeatureConfig;
import com.chicken.randomthings.emitter.EmitterBlockEntity;
import com.chicken.randomthings.emitter.EmitterSettings;
import com.chicken.randomthings.mixin.client.EmitterEngineAccessor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

public final class EmitterParticles
{

    static final class Budget
    {

        int live;
        long seen;
        boolean powered;
        EmitterSettings cached;
        ParticleOptions options;
    }

    private record Tracked(Particle particle, ManagedParticle state)
    {
    }

    private static final Map<Long, Budget> OWNERS = new HashMap<>();
    private static final ArrayList<Tracked> TRACKED = new ArrayList<>();

    private record Style(ParticleRenderType type, boolean tint, boolean opacity)
    {
    }

    private static final Map<Style, ParticleRenderType> STYLES = new HashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static ClientLevel level;
    private static long tick = Long.MIN_VALUE;
    private static int spawned;
    private static int live;
    private static ManagedParticle current;
    private static int previewDepth;
    private static long epoch;

    private EmitterParticles()
    {
    }

    public static <T> T preview(Supplier<T> operation)
    {
        previewDepth++;
        try
        {
            return operation.get();
        }
        finally
        {
            previewDepth--;
        }
    }

    public static boolean isPreview()
    {
        return previewDepth > 0;
    }

    public static long epoch()
    {
        return epoch;
    }

    public static void engineCleared()
    {
        clear();
    }

    private static void prepare()
    {
        var next = Minecraft.getInstance().level;
        if (next != level)
        {
            clear();
            level = next;
        }
        if (next != null && tick != next.getGameTime())
        {
            tick = next.getGameTime();
            spawned = 0;
        }
    }

    public static void onTick(ClientTickEvent.Post event)
    {
        prepare();
        TRACKED.removeIf(tracked ->
        {
            if (!tracked.particle.isAlive() || tick - tracked.state.born > tracked.state.lifetime + 2
                    || !Feature.PARTICLE_EMITTER.isEnabled())
            {
                tracked.particle.remove();
                release(tracked.state);
                return true;
            }
            return false;
        });
        OWNERS.values().removeIf(owner -> owner.live == 0 && tick - owner.seen > 200);
    }

    public static void logout(ClientPlayerNetworkEvent.LoggingOut event)
    {
        clear();
    }

    private static void clear()
    {
        epoch++;
        for (Tracked tracked : TRACKED)
        {
            tracked.particle.remove();
            tracked.state.released = true;
        }
        OWNERS.values().forEach(owner -> owner.live = 0);
        TRACKED.clear();
        OWNERS.clear();
        STYLES.clear();
        live = 0;
        spawned = 0;
        level = null;
        tick = Long.MIN_VALUE;
    }

    private static boolean room(Budget owner)
    {
        return owner != null && FeatureConfig.SPEC.isLoaded() && live < FeatureConfig.EMITTER_TOTAL.get()
                && owner.live < FeatureConfig.EMITTER_PARTICLES.get() && spawned < FeatureConfig.EMITTER_PER_TICK.get();
    }

    private static void release(ManagedParticle state)
    {
        if (!state.released && state.owner != null)
        {
            state.released = true;
            state.owner.live--;
            live--;
        }
    }

    private static void attach(Particle particle, EmitterSettings settings, Budget owner)
    {
        if (!room(owner))
        {
            particle.remove();
            return;
        }
        ManagedParticle state = new ManagedParticle(particle, settings, owner, tick, RANDOM);
        ((ParticleAccess) particle).emitter$setState(state);
        owner.live++;
        live++;
        spawned++;
        TRACKED.add(new Tracked(particle, state));
    }

    public static boolean suppressChild()
    {
        return previewDepth > 0 || current != null && !room(current.owner);
    }

    public static void attachChild(Particle particle)
    {
        if (particle != null && current != null && previewDepth == 0)
        {
            attach(particle, current.settings, current.owner);
        }
    }

    public static void tickManaged(Particle particle, ManagedParticle state, Runnable nativeTick)
    {
        ManagedParticle previous = current;
        current = state;
        try
        {
            state.before(particle);
            nativeTick.run();
            state.after(particle);
        }
        catch (RuntimeException exception)
        {
            particle.remove();
        }
        finally
        {
            current = previous;
            if (!particle.isAlive())
            {
                release(state);
            }
        }
    }

    public static void emit(EmitterBlockEntity emitter)
    {
        prepare();
        if (level == null || !FeatureConfig.SPEC.isLoaded() || !Feature.PARTICLE_EMITTER.isEnabled()
                || Minecraft.getInstance().player == null)
        {
            return;
        }
        var pos = emitter.getBlockPos();
        int distance = FeatureConfig.EMITTER_DISTANCE.get();
        if (Minecraft.getInstance().player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > distance
                * distance)
        {
            return;
        }
        Budget owner = OWNERS.computeIfAbsent(pos.asLong(), key -> new Budget());
        owner.seen = tick;
        boolean powered = level.hasNeighborSignal(pos);
        boolean rising = powered && !owner.powered;
        owner.powered = powered;
        EmitterSettings settings = emitter.settings();
        if (!settings.runs(powered, rising) || !settings.text("redstone").equals("PULSE")
                && Math.floorMod(tick + pos.asLong(), settings.integer("interval")) != 0)
        {
            return;
        }
        if (owner.cached != settings)
        {
            owner.cached = settings;
            try
            {
                owner.options = settings.particle(level.registryAccess());
            }
            catch (RuntimeException exception)
            {
                owner.options = null;
            }
        }
        if (owner.options == null)
        {
            return;
        }
        int count = settings.integer("count");
        ParticleStatus quality = Minecraft.getInstance().options.particles().get();
        if (quality == ParticleStatus.DECREASED)
        {
            count = Math.max(1, count / 2);
        }
        if (quality == ParticleStatus.MINIMAL)
        {
            count = Math.max(1, count / 4);
        }
        for (int i = 0; i < count && room(owner); i++)
        {
            Vec3 offset = offset(settings, RANDOM).add(pos.getX() + .5 + settings.number("offsetX"),
                    pos.getY() + .5 + settings.number("offsetY"), pos.getZ() + .5 + settings.number("offsetZ"));
            Vec3 velocity = velocity(settings, RANDOM);
            try
            {
                Particle particle = ((EmitterEngineAccessor) Minecraft.getInstance().particleEngine)
                        .emitter$make(owner.options, offset.x, offset.y, offset.z, velocity.x, velocity.y, velocity.z);
                if (particle == null)
                {
                    continue;
                }
                if (settings.flag("motion"))
                {
                    particle.setParticleSpeed(velocity.x, velocity.y, velocity.z);
                }
                attach(particle, settings, owner);
                Minecraft.getInstance().particleEngine.add(particle);
            }
            catch (RuntimeException exception)
            {
                owner.options = null;
                break;
            }
        }
    }

    public static Vec3 velocity(EmitterSettings s, RandomSource random)
    {
        return new Vec3(s.number("velocityX") + signed(random) * s.number("randomX"),
                s.number("velocityY") + signed(random) * s.number("randomY"),
                s.number("velocityZ") + signed(random) * s.number("randomZ"));
    }

    public static Vec3 offset(EmitterSettings s, RandomSource random)
    {
        double x = 0;
        double y = 0;
        double z = 0;
        switch (s.text("shape"))
        {
            case "BOX" ->
            {
                x = signed(random);
                y = signed(random);
                z = signed(random);
            }
            case "SPHERE" ->
            {
                do
                {
                    x = signed(random);
                    y = signed(random);
                    z = signed(random);
                }
                while (x * x + y * y + z * z > 1);
            }
            case "RING" ->
            {
                double angle = random.nextDouble() * Math.PI * 2;
                x = Math.cos(angle);
                z = Math.sin(angle);
            }
            default ->
                {
                }
        }
        return new Vec3(x * s.number("extentX"), y * s.number("extentY"), z * s.number("extentZ"));
    }

    private static double signed(RandomSource random)
    {
        return random.nextDouble() * 2 - 1;
    }

    public static int liveCount()
    {
        return live;
    }

    public static ParticleRenderType renderType(Particle particle, ParticleRenderType nativeType)
    {
        var state = ((ParticleAccess) particle).emitter$getState();
        if (state == null || !standardRenderer(particle)
                || !state.settings.flag("opacity") && !state.settings.flag("tint"))
        {
            return nativeType;
        }
        return STYLES.computeIfAbsent(
                new Style(nativeType, state.settings.flag("tint"), state.settings.flag("opacity")),
                style -> new ParticleRenderType()
                {

                    @Override
                    public BufferBuilder begin(Tesselator tesselator, TextureManager textures)
                    {
                        var buffer = style.type.begin(tesselator, textures);
                        if (style.tint)
                        {
                            RenderSystem.setShader(EmitterShaders::tint);
                        }
                        if (style.opacity)
                        {
                            RenderSystem.enableBlend();
                            RenderSystem.defaultBlendFunc();
                        }
                        return buffer;
                    }

                    @Override
                    public boolean isTranslucent()
                    {
                        return style.opacity || style.type.isTranslucent();
                    }

                    @Override
                    public String toString()
                    {
                        return "EMITTER_STYLE_" + style;
                    }
                });
    }

    public static boolean standardRenderer(Particle particle)
    {
        if (!(particle instanceof SingleQuadParticle))
        {
            return false;
        }
        var type = particle.getRenderType();
        return type == ParticleRenderType.PARTICLE_SHEET_OPAQUE || type == ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT
                || type == ParticleRenderType.PARTICLE_SHEET_LIT || type == ParticleRenderType.TERRAIN_SHEET;
    }
}
