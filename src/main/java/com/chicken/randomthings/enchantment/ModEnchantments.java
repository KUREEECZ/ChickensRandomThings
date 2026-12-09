package com.chicken.randomthings.enchantment;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.config.Feature;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantment;

public final class ModEnchantments
{

    public static final ResourceKey<Enchantment> SOULBOUND = key("soulbound");
    public static final ResourceKey<Enchantment> UNUSING = key("unusing");
    public static final int UNUSING_RESERVE = 5;

    private ModEnchantments()
    {
    }

    private static ResourceKey<Enchantment> key(String name)
    {
        return ResourceKey.create(Registries.ENCHANTMENT,
                ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, name));
    }

    public static boolean has(ItemStack stack, ResourceKey<Enchantment> key)
    {
        if (stack.isEmpty())
        {
            return false;
        }
        for (var entry : stack.getTagEnchantments().entrySet())
        {
            if (entry.getIntValue() > 0 && entry.getKey().is(key))
            {
                return true;
            }
        }
        return false;
    }

    public static boolean isInactive(ItemStack stack)
    {
        if (!Feature.UNUSING.isEnabled() || !stack.isDamageableItem())
        {
            return false;
        }
        // Very short-lived gear still gets safe uses before its last durability point.
        int reserve = Math.min(UNUSING_RESERVE, Math.max(1, stack.getMaxDamage() / 10));
        if (stack.getItem() instanceof CrossbowItem)
        {
            int volleyCost = 0;
            for (ItemStack projectile : stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
                    .getItems())
            {
                volleyCost += projectile.is(Items.FIREWORK_ROCKET) ? 3 : 1;
            }
            reserve = Math.max(reserve, volleyCost);
        }
        return stack.getMaxDamage() - stack.getDamageValue() <= reserve && has(stack, UNUSING);
    }

    public static int limitDamage(ItemStack stack, int damage)
    {
        if (!Feature.UNUSING.isEnabled() || damage <= 0 || !stack.isDamageableItem() || !has(stack, UNUSING))
        {
            return damage;
        }
        // A safe action can spend durability in several steps (for example a crossbow
        // volley). Account for every step, preserving the final point if a cost is
        // larger
        // than anticipated. The interaction hooks prevent starting another unsafe
        // action.
        return Math.min(damage, Math.max(0, stack.getMaxDamage() - stack.getDamageValue() - 1));
    }
}
