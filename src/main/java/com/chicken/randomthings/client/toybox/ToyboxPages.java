package com.chicken.randomthings.client.toybox;

import com.chicken.randomthings.config.Feature;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Page grouping is separate from prose so more cards can be added without
 * resetting toys.
 */
public final class ToyboxPages
{

    public record Page(Feature feature, String recipe, List<String> items)
    {

        public List<ItemStack> icons()
        {
            return items.stream()
                    .map(id -> new ItemStack(BuiltInRegistries.ITEM
                            .get(ResourceLocation.parse(id.contains(":") ? id : "chickensrandomthings:" + id))))
                    .toList();
        }
    }

    private static Page p(Feature feature, String recipe, String... items)
    {
        return new Page(feature, recipe, List.of(items));
    }

    public static final Map<String, Page> ALL = Map.ofEntries(
            Map.entry("blood", p(Feature.BLOOD, "blood_bucket", "blood_bucket", "coagulated_blood")),
            Map.entry("golden_blood",
                    p(Feature.GOLDEN_BLOOD, "golden_blood_bucket", "golden_blood_bucket", "coagulated_golden_blood")),
            Map.entry("holy_addiction", p(Feature.GOLDEN_BLOOD, null, "golden_blood_bucket", "minecraft:milk_bucket")),
            Map.entry("windows", p(null, null, "sky_block", "void_block", "ocean_block", "color_block")),
            Map.entry("sky", p(Feature.SKY_BLOCKS, "sky_block", "sky_block", "inverted_sky_block")),
            Map.entry("void", p(Feature.VOID_BLOCKS, "void_block", "void_block", "inverted_void_block")),
            Map.entry("ocean", p(Feature.OCEAN_BLOCKS, "ocean_block", "ocean_block", "inverted_ocean_block")),
            Map.entry("color", p(Feature.COLOR_BLOCKS, "color_block", "color_block", "inverted_color_block")),
            Map.entry("gate_building", p(Feature.MODULAR_GATES, "iron_gate", "iron_gate", "wooden_gate")),
            Map.entry("wooden_gate", p(Feature.MODULAR_GATES, "wooden_gate", "wooden_gate", "iron_gate")),
            Map.entry("gate_tool", p(Feature.MODULAR_GATES, "gate_tool", "gate_tool", "iron_gate")),
            Map.entry("gate_redstone",
                    p(Feature.MODULAR_GATES, null, "minecraft:lever", "minecraft:redstone", "wooden_gate")),
            Map.entry("metal_signs", p(Feature.METAL_SIGNS, "metal_sign", "metal_sign")),
            Map.entry("future_signs", p(Feature.FUTURISTIC_SIGNS, "futuristic_sign", "futuristic_sign")),
            Map.entry("hologram_signs", p(Feature.HOLOGRAM_SIGNS, "hologram_sign", "hologram_sign")),
            Map.entry("lights",
                    p(Feature.SIMPLE_LIGHTS, "yellow_light", "yellow_light", "red_light", "blue_light", "green_light")),
            Map.entry("recoloring",
                    p(Feature.SIMPLE_LIGHTS, "white_light_from_recoloring", "white_light", "minecraft:white_dye")),
            Map.entry("scraping", p(Feature.SCRAPING_TABLE, "scraping_table", "scraping_table", "minecraft:book")),
            Map.entry("scraping_cost",
                    p(Feature.SCRAPING_TABLE, null, "minecraft:enchanted_book", "minecraft:diamond_pickaxe")),
            Map.entry("emitter", p(Feature.PARTICLE_EMITTER, "particle_emitter", "particle_emitter")),
            Map.entry("emitter_motion", p(Feature.PARTICLE_EMITTER, null, "particle_emitter")),
            Map.entry("emitter_look",
                    p(Feature.PARTICLE_EMITTER, null, "particle_emitter", "minecraft:red_dye",
                            "minecraft:glowstone_dust")),
            Map.entry("enchantments", p(null, null, "minecraft:enchanted_book", "minecraft:anvil")),
            Map.entry("soulbound", p(Feature.SOULBOUND, null, "minecraft:enchanted_book", "minecraft:dirt")),
            Map.entry("unusing",
                    p(Feature.UNUSING, null, "minecraft:diamond_pickaxe", "minecraft:shield", "minecraft:elytra")));

    private ToyboxPages()
    {
    }
}
