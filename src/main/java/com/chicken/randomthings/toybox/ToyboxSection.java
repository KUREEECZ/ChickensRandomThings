package com.chicken.randomthings.toybox;

import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModItems;
import java.util.Arrays;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Stable saved IDs group related features; page text lives in the language
 * resource.
 */
public enum ToyboxSection
{

    DIMENSIONS("dimensions", List.of("windows", "sky", "void", "ocean", "color"), Feature.SKY_BLOCKS,
            Feature.VOID_BLOCKS, Feature.OCEAN_BLOCKS, Feature.COLOR_BLOCKS),
    GATES("gates", List.of("gate_building", "wooden_gate", "gate_tool", "gate_redstone"), Feature.MODULAR_GATES),
    SIGNS("signs", List.of("metal_signs", "future_signs", "hologram_signs"), Feature.METAL_SIGNS,
            Feature.FUTURISTIC_SIGNS, Feature.HOLOGRAM_SIGNS),
    LIGHTS("lights", List.of("lights", "recoloring"), Feature.SIMPLE_LIGHTS),
    SCRAPING("scraping", List.of("scraping", "scraping_cost"), Feature.SCRAPING_TABLE),
    PARTICLES("particles", List.of("emitter", "emitter_motion", "emitter_look"), Feature.PARTICLE_EMITTER),
    ENCHANTMENTS("enchantments", List.of("enchantments", "soulbound", "unusing"), Feature.SOULBOUND, Feature.UNUSING),
    BLOOD("blood", List.of("blood", "golden_blood", "holy_addiction"), Feature.BLOOD, Feature.GOLDEN_BLOOD);

    private final String id;
    private final List<String> pages;
    private final Feature[] features;

    ToyboxSection(String id, List<String> pages, Feature... features)
    {
        this.id = id;
        this.pages = pages;
        this.features = features;
    }

    public String id()
    {
        return id;
    }

    public List<String> pages()
    {
        return pages;
    }

    public Component title()
    {
        return Component.translatable("toybox.section." + id);
    }

    public int bit()
    {
        return 1 << ordinal();
    }

    public boolean enabled()
    {
        return Arrays.stream(features).anyMatch(Feature::isEnabled);
    }

    public ItemStack icon()
    {
        return switch (this)
        {
            case DIMENSIONS -> new ItemStack(ModBlocks.SKY_BLOCK.get());
            case GATES -> new ItemStack(ModBlocks.IRON_GATE.get());
            case SIGNS -> new ItemStack(ModItems.METAL_SIGN_ITEM.get());
            case LIGHTS -> new ItemStack(ModBlocks.SIMPLE_LIGHTS.get(DyeColor.YELLOW).get());
            case SCRAPING -> new ItemStack(ModBlocks.SCRAPING_TABLE.get());
            case PARTICLES -> new ItemStack(ModBlocks.PARTICLE_EMITTER.get());
            case ENCHANTMENTS -> new ItemStack(Items.ENCHANTED_BOOK);
            case BLOOD -> new ItemStack(ModItems.GOLDEN_BUCKET.get());
        };
    }

    public static ToyboxSection byId(String id)
    {
        for (var section : values())
        {
            if (section.id.equals(id))
            {
                return section;
            }
        }
        return null;
    }

    public static int allMask()
    {
        return (1 << values().length) - 1;
    }
}
