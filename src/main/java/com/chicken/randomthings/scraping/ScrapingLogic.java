package com.chicken.randomthings.scraping;

import com.chicken.randomthings.config.FeatureConfig;
import java.util.Comparator;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Uses saved enchantments, never computed equipment effects that would reappear
 * after extraction.
 */
public final class ScrapingLogic
{

    public record Result(ItemStack book, ItemStack item, int levels)
    {
    }

    private ScrapingLogic()
    {
    }

    public static boolean enchanted(ItemStack item)
    {
        return EnchantmentHelper.getEnchantmentsForCrafting(item).entrySet().stream()
                .anyMatch(entry -> entry.getIntValue() > 0);
    }

    public static boolean plainBook(ItemStack item)
    {
        return item.is(Items.BOOK) && !EnchantmentHelper.hasAnyEnchantments(item);
    }

    public static boolean canScrape(ItemStack item)
    {
        // Splitting a multi-enchantment book is useful; copying a single enchantment is
        // not.
        int required = item.is(Items.ENCHANTED_BOOK) ? 2 : 1;
        return EnchantmentHelper.getEnchantmentsForCrafting(item).entrySet().stream()
                .filter(entry -> entry.getIntValue() > 0).limit(required).count() == required;
    }

    public static Holder<Enchantment> first(ItemEnchantments enchantments, HolderLookup.Provider registries)
    {
        var order = registries.lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.TOOLTIP_ORDER);
        if (order.isPresent())
        {
            for (var holder : order.get())
            {
                if (enchantments.getLevel(holder) > 0)
                {
                    return holder;
                }
            }
        }
        return enchantments.keySet().stream().filter(holder -> enchantments.getLevel(holder) > 0)
                .min(Comparator.comparing(holder -> holder.unwrapKey().map(key -> key.location().toString())
                        .orElse(holder.getRegisteredName())))
                .orElse(null);
    }

    public static Result create(ItemStack source, ItemStack blank, HolderLookup.Provider registries)
    {
        if (source.isEmpty() || source.getCount() != 1 || !canScrape(source) || !plainBook(blank))
        {
            return null;
        }
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(source);
        var first = first(enchantments, registries);
        if (first == null || !FeatureConfig.isEnchantmentEnabled(first))
        {
            return null;
        }
        int level = enchantments.getLevel(first);
        var remaining = new ItemEnchantments.Mutable(enchantments);
        remaining.set(first, 0);
        ItemStack item = source.copyWithCount(1);
        EnchantmentHelper.setEnchantments(item, remaining.toImmutable());
        ItemStack book = blank.transmuteCopy(Items.ENCHANTED_BOOK, 1);
        var extracted = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        extracted.set(first, level);
        book.set(DataComponents.STORED_ENCHANTMENTS, extracted.toImmutable());
        // Vanilla anvil book applications halve the enchantment's normal multiplier.
        long cost = (long) Math.max(1, first.value().getAnvilCost() / 2) * level;
        return new Result(book, item, (int) Math.max(1, Math.min(Integer.MAX_VALUE, cost)));
    }
}
