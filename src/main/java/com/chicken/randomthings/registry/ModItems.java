package com.chicken.randomthings.registry;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.blood.BloodBucketItem;
import com.chicken.randomthings.gate.GateToolItem;
import com.chicken.randomthings.toybox.ToyboxItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SignItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Deferred registration of the mod's items.
 */
public final class ModItems
{

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ChickensRandomThings.MOD_ID);
    public static final DeferredItem<ToyboxItem> TOYBOX = ITEMS.register("toybox",
            () -> new ToyboxItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<GateToolItem> GATE_TOOL = ITEMS.register("gate_tool",
            () -> new GateToolItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SignItem> METAL_SIGN_ITEM = ITEMS.register("metal_sign",
            () -> new SignItem(new Item.Properties().stacksTo(16), ModBlocks.METAL_SIGN.get(),
                    ModBlocks.METAL_WALL_SIGN.get()));
    public static final DeferredItem<SignItem> FUTURISTIC_SIGN_ITEM = ITEMS.register("futuristic_sign",
            () -> new SignItem(new Item.Properties().stacksTo(16), ModBlocks.FUTURISTIC_SIGN.get(),
                    ModBlocks.FUTURISTIC_WALL_SIGN.get()));
    public static final DeferredItem<SignItem> HOLOGRAM_SIGN_ITEM = ITEMS.register("hologram_sign",
            () -> new SignItem(new Item.Properties().stacksTo(16), ModBlocks.HOLOGRAM_SIGN.get(),
                    ModBlocks.HOLOGRAM_WALL_SIGN.get()));
    public static final DeferredItem<BloodBucketItem> BLOOD_BUCKET = ITEMS.register("blood_bucket",
            () -> new BloodBucketItem(false));
    public static final DeferredItem<BloodBucketItem> GOLDEN_BUCKET = ITEMS.register("golden_blood_bucket",
            () -> new BloodBucketItem(true));

    static
    {
        ITEMS.registerSimpleBlockItem("sky_block", ModBlocks.SKY_BLOCK);
        ITEMS.registerSimpleBlockItem("inverted_sky_block", ModBlocks.INVERTED_SKY_BLOCK);
        ITEMS.registerSimpleBlockItem("void_block", ModBlocks.VOID_BLOCK);
        ITEMS.registerSimpleBlockItem("inverted_void_block", ModBlocks.INVERTED_VOID_BLOCK);
        ITEMS.registerSimpleBlockItem("ocean_block", ModBlocks.OCEAN_BLOCK);
        ITEMS.registerSimpleBlockItem("inverted_ocean_block", ModBlocks.INVERTED_OCEAN_BLOCK);
        ITEMS.registerSimpleBlockItem("color_block", ModBlocks.COLOR_BLOCK);
        ITEMS.registerSimpleBlockItem("inverted_color_block", ModBlocks.INVERTED_COLOR_BLOCK);
        ITEMS.registerSimpleBlockItem("scraping_table", ModBlocks.SCRAPING_TABLE);
        ITEMS.registerSimpleBlockItem("iron_gate", ModBlocks.IRON_GATE);
        ITEMS.registerSimpleBlockItem("framed_iron_gate", ModBlocks.FRAMED_IRON_GATE);
        ITEMS.registerSimpleBlockItem("wooden_gate", ModBlocks.WOODEN_GATE);
        ITEMS.registerSimpleBlockItem("particle_emitter", ModBlocks.PARTICLE_EMITTER);
        ITEMS.registerSimpleBlockItem("coagulated_blood", ModBlocks.COAGULATED_BLOOD);
        ITEMS.registerSimpleBlockItem("coagulated_golden_blood", ModBlocks.COAGULATED_GOLDEN_BLOOD);
        ModBlocks.SIMPLE_LIGHTS
                .forEach((color, block) -> ITEMS.registerSimpleBlockItem(color.getName() + "_light", block));
    }

    private ModItems()
    {
    }
}
