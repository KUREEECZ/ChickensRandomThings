package com.chicken.randomthings.registry;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.enchantment.ModEnchantments;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Deferred registration of the mod's creative mode tabs.
 */
public final class ModCreativeTabs
{

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister
            .create(Registries.CREATIVE_MODE_TAB, ChickensRandomThings.MOD_ID);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = CREATIVE_TABS.register("main",
            () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.chickensrandomthings"))
                    .icon(() -> ModItems.TOYBOX.get().getDefaultInstance()).displayItems((parameters, output) ->
                    {
                        output.accept(ModItems.TOYBOX.get());
                        output.accept(ModItems.BLOOD_BUCKET.get());
                        output.accept(ModItems.GOLDEN_BUCKET.get());
                        output.accept(ModBlocks.COAGULATED_BLOOD.get());
                        output.accept(ModBlocks.COAGULATED_GOLDEN_BLOOD.get());
                        output.accept(ModBlocks.SKY_BLOCK.get());
                        output.accept(ModBlocks.INVERTED_SKY_BLOCK.get());
                        output.accept(ModBlocks.VOID_BLOCK.get());
                        output.accept(ModBlocks.INVERTED_VOID_BLOCK.get());
                        output.accept(ModBlocks.OCEAN_BLOCK.get());
                        output.accept(ModBlocks.INVERTED_OCEAN_BLOCK.get());
                        output.accept(ModBlocks.COLOR_BLOCK.get());
                        output.accept(ModBlocks.INVERTED_COLOR_BLOCK.get());
                        ModBlocks.SIMPLE_LIGHTS.values().forEach(block -> output.accept(block.get()));
                        output.accept(ModBlocks.SCRAPING_TABLE.get());
                        output.accept(ModBlocks.IRON_GATE.get());
                        output.accept(ModBlocks.WOODEN_GATE.get());
                        output.accept(ModItems.GATE_TOOL.get());
                        output.accept(ModItems.METAL_SIGN_ITEM.get());
                        output.accept(ModItems.FUTURISTIC_SIGN_ITEM.get());
                        output.accept(ModItems.HOLOGRAM_SIGN_ITEM.get());
                        output.accept(ModBlocks.PARTICLE_EMITTER.get());
                        var enchantments = parameters.holders().lookupOrThrow(Registries.ENCHANTMENT);
                        output.accept(EnchantedBookItem.createForEnchantment(
                                new EnchantmentInstance(enchantments.getOrThrow(ModEnchantments.SOULBOUND), 1)));
                        output.accept(EnchantedBookItem.createForEnchantment(
                                new EnchantmentInstance(enchantments.getOrThrow(ModEnchantments.UNUSING), 1)));
                    }).build());

    private ModCreativeTabs()
    {
    }
}
