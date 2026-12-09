package com.chicken.randomthings.emitter;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.Mth;

/**
 * Validated immutable settings, shared by saved data, networking and the
 * editor.
 */
public final class EmitterSettings
{

    public record Field(String key, String label, double initial, double min, double max, boolean integer, int tab)
    {

        public String help()
        {
            return switch (key)
            {
                case "count" ->
                    "Number of particles spawned per burst, before client particle settings and server limits.";
                case "interval" ->
                    "Time between bursts, in ticks. 20 ticks = 1 second. Pulse mode emits once per rising redstone edge.";
                case "lifeMin", "lifeMax" ->
                    "Lifetime is chosen between min and max, in ticks. 20 ticks = 1 second. Enable Life override to apply; native rules may end some particles early.";
                case "offsetX", "offsetY", "offsetZ" ->
                    "Spawn offset from the block center, in blocks. X = east/west, Y = up/down, Z = south/north.";
                case "extentX", "extentY", "extentZ" ->
                    "Spawn volume half-size along this axis, in blocks. Point ignores radii; Ring ignores its Y radius.";
                case "velocityX", "velocityY", "velocityZ" ->
                    "Initial velocity along this axis, in blocks per tick. Positive X = east, Y = up, Z = south. Requires Custom motion.";
                case "randomX", "randomY", "randomZ" ->
                    "Adds a random velocity between minus and plus this value, in blocks per tick. Requires Custom motion.";
                case "gravity" ->
                    "Subtracts 0.04 times this value from vertical velocity each tick. Negative values make particles rise. Requires Custom motion.";
                case "drag" ->
                    "Fraction of velocity kept each tick: 1 keeps speed, 0 stops it. Requires Custom motion.";
                case "sizeStart", "sizeEnd" ->
                    "Multiplier of the particle's native size at the start or end of its lifetime. 1 = native size. Some custom renderers ignore size.";
                case "sizeRandom" ->
                    "Random size variation: 0 = identical sizes; 0.5 = between 50% and 150% of the configured size.";
                case "alphaStart", "alphaEnd" ->
                    "Opacity at the start or end of the particle's lifetime: 0 = invisible, 1 = opaque. Enable Opacity to apply.";
                default -> "";
            };
        }
    }

    public static final List<Field> FIELDS = List.of(new Field("count", "Particles per burst", 3, 1, 128, true, 0),
            new Field("interval", "Burst interval (ticks)", 5, 1, 1200, true, 0),
            new Field("lifeMin", "Lifetime min (ticks)", 40, 1, 1200, true, 0),
            new Field("lifeMax", "Lifetime max (ticks)", 80, 1, 1200, true, 0),
            new Field("offsetX", "Offset X (blocks)", 0, -16, 16, false, 0),
            new Field("extentX", "Shape radius X", .25, 0, 16, false, 0),
            new Field("offsetY", "Offset Y (blocks)", .2, -16, 16, false, 0),
            new Field("extentY", "Shape radius Y", .25, 0, 16, false, 0),
            new Field("offsetZ", "Offset Z (blocks)", 0, -16, 16, false, 0),
            new Field("extentZ", "Shape radius Z", .25, 0, 16, false, 0),
            new Field("velocityX", "Velocity X", 0, -4, 4, false, 1),
            new Field("randomX", "Random velocity X", .01, 0, 4, false, 1),
            new Field("velocityY", "Velocity Y", .04, -4, 4, false, 1),
            new Field("randomY", "Random velocity Y", .01, 0, 4, false, 1),
            new Field("velocityZ", "Velocity Z", 0, -4, 4, false, 1),
            new Field("randomZ", "Random velocity Z", .01, 0, 4, false, 1),
            new Field("gravity", "Gravity (negative = rise)", 0, -4, 4, false, 1),
            new Field("drag", "Velocity retained per tick", .98, 0, 1, false, 1),
            new Field("sizeStart", "Start size multiplier", 1, .01, 16, false, 2),
            new Field("sizeEnd", "End size multiplier", 1, 0, 16, false, 2),
            new Field("sizeRandom", "Random size fraction", 0, 0, 1, false, 2),
            new Field("alphaStart", "Start opacity", 1, 0, 1, false, 2),
            new Field("alphaEnd", "End opacity", 0, 0, 1, false, 2));
    public static final EmitterSettings DEFAULT = new EmitterSettings(new CompoundTag());
    private final CompoundTag data;

    public EmitterSettings(CompoundTag source)
    {
        data = new CompoundTag();
        for (Field field : FIELDS)
        {
            double value = source.contains(field.key(), 99) ? source.getDouble(field.key()) : field.initial();
            if (!Double.isFinite(value))
            {
                value = field.initial();
            }
            value = Mth.clamp(value, field.min(), field.max());
            data.putDouble(field.key(), field.integer() ? Math.round(value) : value);
        }
        if (number("lifeMin") > number("lifeMax"))
        {
            data.putDouble("lifeMax", number("lifeMin"));
        }
        for (String key : List.of("enabled", "visible", "solid", "motion"))
        {
            data.putBoolean(key, !source.contains(key) || source.getBoolean(key));
        }
        for (String key : List.of("tint", "opacity", "lifetime", "particleCollision"))
        {
            data.putBoolean(key, source.getBoolean(key));
        }
        data.putString("shape", choice(source.getString("shape"), Set.of("POINT", "BOX", "SPHERE", "RING"), "POINT"));
        data.putString("redstone",
                choice(source.getString("redstone"), Set.of("ALWAYS", "POWERED", "UNPOWERED", "PULSE"), "ALWAYS"));
        for (String key : List.of("colorStart", "colorEnd"))
        {
            String value = source.getString(key).replace("#", "");
            data.putString(key, value.matches("[0-9a-fA-F]{6}") ? value.toUpperCase(Locale.ROOT) : "FFFFFF");
        }
        String options = source.contains("particle") ? source.getString("particle") : "{\"type\":\"minecraft:flame\"}";
        data.putString("particle", options.length() <= 4096 ? options : DEFAULT_PARTICLE);
    }

    private static final String DEFAULT_PARTICLE = "{\"type\":\"minecraft:flame\"}";

    private static String choice(String value, Set<String> choices, String fallback)
    {
        return choices.contains(value) ? value : fallback;
    }

    public double number(String key)
    {
        return data.getDouble(key);
    }

    public int integer(String key)
    {
        return (int) number(key);
    }

    public boolean flag(String key)
    {
        return data.getBoolean(key);
    }

    public String text(String key)
    {
        return data.getString(key);
    }

    public int color(String key)
    {
        return Integer.parseInt(text(key), 16);
    }

    public CompoundTag save()
    {
        return data.copy();
    }

    public ParticleOptions particle(HolderLookup.Provider registries)
    {
        return ParticleTypes.CODEC
                .parse(RegistryOps.create(JsonOps.INSTANCE, registries), JsonParser.parseString(text("particle")))
                .getOrThrow();
    }

    public boolean runs(boolean powered, boolean risingEdge)
    {
        if (!flag("enabled"))
        {
            return false;
        }
        return switch (text("redstone"))
        {
            case "POWERED" -> powered;
            case "UNPOWERED" -> !powered;
            case "PULSE" -> risingEdge;
            default -> true;
        };
    }
}
