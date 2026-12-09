package com.chicken.randomthings.compat;

import com.chicken.randomthings.enchantment.ModEnchantments;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/**
 * Only referenced after the Curios presence check in
 * {@link SoulboundAccessories}.
 */
final class CuriosSoulbound
{
    private record RetainedSlot(String identifier, boolean cosmetic, int index, ItemStack stack)
    {
    }

    private CuriosSoulbound()
    {
    }

    static void duringDeath(Player player, Runnable death)
    {
        List<RetainedSlot> retained = new ArrayList<>();
        try
        {
            CuriosApi.getCuriosInventory(player).ifPresent(handler -> retain(handler, retained));
            death.run();
        }
        finally
        {
            // The same scope as vanilla Soulbound: invisible to grave collectors,
            // restored even on cancelled deaths, persisted by Curios' own save data.
            restore(player, retained, false);
        }
    }

    static void finishClone(Player original, Player player)
    {
        List<RetainedSlot> retained = new ArrayList<>();
        CuriosApi.getCuriosInventory(original).ifPresent(handler -> retain(handler, retained));
        // Do not check the feature toggle here: already retained dead saves still
        // need to complete their respawn if a pack disabled Soulbound afterward.
        restore(player, retained, true);
    }

    private static void retain(ICuriosItemHandler inventory, List<RetainedSlot> retained)
    {
        inventory.getCurios().forEach((identifier, slots) ->
        {
            retain(identifier, slots.getStacks(), false, retained);
            retain(identifier, slots.getCosmeticStacks(), true, retained);
        });
    }

    private static void retain(String identifier, IDynamicStackHandler slots, boolean cosmetic,
            List<RetainedSlot> retained)
    {
        for (int index = 0; index < slots.getSlots(); index++)
        {
            ItemStack stack = slots.getStackInSlot(index);
            if (ModEnchantments.has(stack, ModEnchantments.SOULBOUND))
            {
                retained.add(new RetainedSlot(identifier, cosmetic, index, stack));
                slots.setStackInSlot(index, ItemStack.EMPTY);
            }
        }
    }

    private static void restore(Player player, List<RetainedSlot> retained, boolean copiedByCurios)
    {
        var inventory = CuriosApi.getCuriosInventory(player);
        for (RetainedSlot slot : retained)
        {
            ICurioStacksHandler group = inventory.flatMap(handler -> handler.getStacksHandler(slot.identifier()))
                    .orElse(null);
            IDynamicStackHandler slots = group == null ? null
                    : slot.cosmetic() ? group.getCosmeticStacks() : group.getStacks();
            if (slots == null || slot.index() >= slots.getSlots())
            {
                // A pack may remove a slot type while a dead player is offline.
                // Return the item to ordinary inventory instead of losing it.
                returnToInventory(player, slot.stack());
                continue;
            }
            ItemStack displaced = slots.getStackInSlot(slot.index());
            slots.setStackInSlot(slot.index(), slot.stack());
            if (!displaced.isEmpty() && !(copiedByCurios && ItemStack.matches(displaced, slot.stack())))
            {
                returnToInventory(player, displaced);
            }
        }
    }

    private static void returnToInventory(Player player, ItemStack stack)
    {
        if (!player.getInventory().add(stack))
        {
            player.drop(stack, false);
        }
    }
}
