package com.chicken.randomthings;

import com.chicken.randomthings.enchantment.ModEnchantments;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameRules;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Isolated optional-mod suite; grave mods are never release dependencies. */
@GameTestHolder("chickensrandomthings_graves")
@PrefixGameTestTemplate(false)
public final class GraveCompatibilityGameTests
{
    @GameTest(template = "empty")
    public static void realGraveRetainsOrdinaryItemsWithoutSoulboundCopies(GameTestHelper helper)
    {
        helper.assertTrue(ModList.get().isLoaded("gravestone") || ModList.get().isLoaded("corpse")
                || ModList.get().isLoaded("yigd"), "Run this suite with a real grave mod");
        ServerPlayer player = EnchantmentGameTests.player(helper);
        ItemStack dirt = enchanted(helper, new ItemStack(Items.DIRT, 37));
        ItemStack armor = enchanted(helper, new ItemStack(Items.DIAMOND_CHESTPLATE));
        armor.setDamageValue(123);
        ItemStack container = enchanted(helper, new ItemStack(Items.SHULKER_BOX));
        container.set(DataComponents.CONTAINER,
                ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 11))));
        player.getInventory().setItem(0, dirt);
        player.setItemSlot(EquipmentSlot.CHEST, armor);
        player.setItemInHand(InteractionHand.OFF_HAND, container);
        player.getInventory().setItem(8, new ItemStack(Items.EMERALD, 13));
        var rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean previous = rule.get();
        rule.set(false, helper.getLevel().getServer());
        try
        {
            player.setHealth(0);
            player.die(player.damageSources().generic());
        }
        finally
        {
            rule.set(previous, helper.getLevel().getServer());
        }

        // Some grave mods finish placement at the end of the server tick.
        helper.runAfterDelay(3, () ->
        {
            try
            {
                List<ItemStack> grave = graveItems(helper, player);
                helper.assertTrue(grave.stream().filter(stack -> stack.is(Items.EMERALD)).mapToInt(ItemStack::getCount)
                        .sum() == 13, "Real grave did not store ordinary death items exactly once");
                helper.assertTrue(
                        grave.stream().noneMatch(stack -> ModEnchantments.has(stack, ModEnchantments.SOULBOUND)),
                        "Real grave or its recovery metadata contains a Soulbound copy");
                helper.assertTrue(
                        helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3))
                                .stream()
                                .noneMatch(entity -> ModEnchantments.has(entity.getItem(), ModEnchantments.SOULBOUND)),
                        "Soulbound leaked into death drops");

                CompoundTag save = player.saveWithoutId(new CompoundTag());
                ServerPlayer reloaded = EnchantmentGameTests.player(helper);
                reloaded.load(save);
                ServerPlayer respawned = EnchantmentGameTests.player(helper);
                boolean keepInventory = rule.get();
                rule.set(false, helper.getLevel().getServer());
                try
                {
                    respawned.restoreFrom(reloaded, false);
                    helper.assertTrue(
                            ItemStack.matches(respawned.getInventory().getItem(0), dirt)
                                    && ItemStack.matches(respawned.getItemBySlot(EquipmentSlot.CHEST), armor)
                                    && ItemStack.matches(respawned.getOffhandItem(), container),
                            "Relog and respawn lost Soulbound slots, counts or components");
                    helper.assertTrue(soulboundCount(reloaded) == 0 && soulboundCount(respawned) == 39,
                            "Respawn did not move the retained inventory exactly once");
                    respawned.restoreFrom(reloaded, false);
                    helper.assertTrue(soulboundCount(respawned) == 39, "Repeated clone duplicated Soulbound");
                }
                finally
                {
                    rule.set(keepInventory, helper.getLevel().getServer());
                }
                helper.succeed();
            }
            catch (ReflectiveOperationException exception)
            {
                throw new IllegalStateException("Could not inspect the real grave", exception);
            }
        });
    }

    @GameTest(template = "empty")
    public static void cancelledDeathStillRestoresInventoryWithAGraveMod(GameTestHelper helper)
    {
        SoulboundDeathGameTests.verifyCancelledDeath(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void keepInventoryAndEndReturnStillWorkWithAGraveMod(GameTestHelper helper)
    {
        EnchantmentGameTests.soulboundRespectsKeepInventoryAndEndReturn(helper);
    }

    private static ItemStack enchanted(GameTestHelper helper, ItemStack stack)
    {
        stack.enchant(EnchantmentGameTests.enchantment(helper, ModEnchantments.SOULBOUND), 1);
        return stack;
    }

    private static int soulboundCount(ServerPlayer player)
    {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++)
        {
            ItemStack stack = player.getInventory().getItem(slot);
            if (ModEnchantments.has(stack, ModEnchantments.SOULBOUND))
            {
                count += stack.getCount();
            }
        }
        return count;
    }

    static List<ItemStack> graveItems(GameTestHelper helper, ServerPlayer player) throws ReflectiveOperationException
    {
        List<ItemStack> items = new ArrayList<>();
        if (ModList.get().isLoaded("corpse"))
        {
            for (var entity : helper.getLevel().getAllEntities())
            {
                if (BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace().equals("corpse"))
                {
                    Object death = entity.getClass().getMethod("getDeath").invoke(entity);
                    if (player.getUUID().equals(death.getClass().getMethod("getPlayerUUID").invoke(death)))
                    {
                        addDeathItems(items, death);
                    }
                }
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-3, -1, -3),
                player.blockPosition().offset(3, 5, 3)))
        {
            var entity = helper.getLevel().getBlockEntity(pos);
            if (entity == null)
            {
                continue;
            }
            String namespace = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType()).getNamespace();
            if (namespace.equals("gravestone"))
            {
                Object death = entity.getClass().getMethod("getDeath").invoke(entity);
                if (player.getUUID().equals(death.getClass().getMethod("getPlayerUUID").invoke(death)))
                {
                    addDeathItems(items, death);
                }
            }
            else if (namespace.equals("yigd"))
            {
                Object grave = entity.getClass().getMethod("getComponent").invoke(entity);
                if (grave != null)
                {
                    Object inventory = grave.getClass().getMethod("getInventoryComponent").invoke(grave);
                    for (Object entry : (List<?>) inventory.getClass().getMethod("getItems").invoke(inventory))
                    {
                        items.add((ItemStack) entry.getClass().getField("stack").get(entry));
                    }
                    for (Object stack : (List<?>) inventory.getClass().getMethod("getAllExtraItems", boolean.class)
                            .invoke(inventory, true))
                    {
                        items.add((ItemStack) stack);
                    }
                }
            }
        }
        return items;
    }

    private static void addDeathItems(List<ItemStack> items, Object death) throws ReflectiveOperationException
    {
        for (Object stack : (List<?>) death.getClass().getMethod("getAllItems").invoke(death))
        {
            items.add((ItemStack) stack);
        }
        // The equipment snapshot is also persisted in death history/obituaries.
        for (Object stack : (List<?>) death.getClass().getMethod("getEquipment").invoke(death))
        {
            ItemStack item = (ItemStack) stack;
            if (ModEnchantments.has(item, ModEnchantments.SOULBOUND))
            {
                items.add(item);
            }
        }
    }
}
