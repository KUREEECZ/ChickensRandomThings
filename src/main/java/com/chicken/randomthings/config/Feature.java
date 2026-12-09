package com.chicken.randomthings.config;

import com.chicken.randomthings.block.WindowBlock;

/**
 * One entry per pack-facing feature; block families include both redstone
 * variants.
 */
public enum Feature
{

    TOYBOX("toybox", "Interactive toybox guide with per-player saved sorting progress."),
    BLOOD("blood", "Harmless thick blood fluid and its bucket, with normal drowning."),
    GOLDEN_BLOOD("golden_blood", "Golden blood, Holy Regen and Holy Addiction."),
    SKY_BLOCKS("sky_blocks", "Sky Block and Inverted Sky Block."),
    VOID_BLOCKS("void_blocks", "Void Block and Inverted Void Block."),
    OCEAN_BLOCKS("ocean_blocks", "Ocean Block and Inverted Ocean Block."),
    COLOR_BLOCKS("color_blocks", "Dimensions of Color: Color Block and Inverted Color Block."),
    SIMPLE_LIGHTS("simple_lights", "Solid, always-on light blocks in all 16 vanilla dye colors."),
    SCRAPING_TABLE("scraping_table", "Extract the first enchantment into a book at the Scraping Table."),
    MODULAR_GATES("modular_gates", "Connected modular iron gates with shared opening and top-row retraction."),
    METAL_SIGNS("metal_signs", "Two-legged metal signs, including wall placement."),
    FUTURISTIC_SIGNS("futuristic_signs", "Futuristic signs with an animated blue scan line on a box support."),
    HOLOGRAM_SIGNS("hologram_signs", "Translucent hologram signs above a small projector base."),
    SOULBOUND("soulbound", "Soulbound enchantment on all items."),
    UNUSING("unusing", "Unusing enchantment, including armor, shields and elytra."),
    PARTICLE_EMITTER("particle_emitter", "Configurable particle emitter block.");

    private final String id;
    private final String description;

    Feature(String id, String description)
    {
        this.id = id;
        this.description = description;
    }

    public String id()
    {
        return id;
    }

    public String description()
    {
        return description;
    }

    public boolean isEnabled()
    {
        return FeatureConfig.isEnabled(this);
    }

    public static Feature forEffect(WindowBlock.Effect effect)
    {
        return switch (effect)
        {
            case SKY -> SKY_BLOCKS;
            case VOID -> VOID_BLOCKS;
            case OCEAN -> OCEAN_BLOCKS;
            case COLOR -> COLOR_BLOCKS;
        };
    }
}
