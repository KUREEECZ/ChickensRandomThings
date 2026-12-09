package com.chicken.randomthings.config;

import com.chicken.randomthings.enchantment.ModEnchantments;
import java.util.EnumMap;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class FeatureConfig
{

    public static final String FILE_NAME = "chickensrandomthings-server.toml";
    private static final EnumMap<Feature, ModConfigSpec.BooleanValue> VALUES = new EnumMap<>(Feature.class);
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue EMITTER_PARTICLES;
    public static final ModConfigSpec.IntValue EMITTER_TOTAL;
    public static final ModConfigSpec.IntValue EMITTER_PER_TICK;
    public static final ModConfigSpec.IntValue EMITTER_DISTANCE;
    public static final ModConfigSpec.IntValue GATE_MAX_BLOCKS;

    static
    {
        var builder = new ModConfigSpec.Builder();
        builder.comment("Enable or disable individual features for a modpack.",
                "Restart the world/server after changing these settings.",
                "Server settings are synchronized to clients.",
                "Disabled features are hidden and unavailable through normal acquisition.",
                "Existing blocks/items remain registered so saves can still load; their feature behavior is inactive.")
                .push("features");
        for (Feature feature : Feature.values())
        {
            VALUES.put(feature, builder.comment(feature.description()).worldRestart().define(feature.id(), true));
        }
        builder.pop();
        builder.push("particle_limits");
        EMITTER_PARTICLES = builder.comment("Maximum live particles per emitter, on each client.").worldRestart()
                .defineInRange("per_emitter", 512, 16, 4096);
        EMITTER_TOTAL = builder.comment("Maximum live particles from all emitters on each client.").worldRestart()
                .defineInRange("total", 4096, 32, 16384);
        EMITTER_PER_TICK = builder.comment("Maximum new emitter particles per client tick, including child particles.")
                .worldRestart().defineInRange("spawn_per_tick", 256, 1, 1024);
        EMITTER_DISTANCE = builder.comment("Maximum distance in blocks at which emitters spawn particles.")
                .worldRestart().defineInRange("distance", 64, 16, 128);
        builder.pop();
        builder.push("gate_limits");
        GATE_MAX_BLOCKS = builder
                .comment("Maximum connected sections operated as one gate. Oversized gates are left unchanged.")
                .worldRestart().defineInRange("max_blocks", 4096, 1, 65536);
        builder.pop();
        SPEC = builder.build();
    }

    private FeatureConfig()
    {
    }

    public static boolean isEnabled(Feature feature)
    {
        // Server config is not loaded in the title screen/data generation. Do not query
        // unloaded specs, and do not retain another world's settings after
        // disconnecting.
        return !SPEC.isLoaded() || VALUES.get(feature).get();
    }

    public static boolean isEnchantmentEnabled(Holder<Enchantment> enchantment)
    {
        if (enchantment.is(ModEnchantments.SOULBOUND))
        {
            return Feature.SOULBOUND.isEnabled();
        }
        if (enchantment.is(ModEnchantments.UNUSING))
        {
            return Feature.UNUSING.isEnabled();
        }
        return true;
    }
}
