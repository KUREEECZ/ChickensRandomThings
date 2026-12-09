package com.chicken.randomthings;

import com.chicken.randomthings.enchantment.ModEnchantments;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SoulboundDeathGameTests
{
    @GameTest(template = "empty")
    public static void inventoryCollectorsCannotTakeSoulboundEvenAtHighestPriority(GameTestHelper helper)
    {
        ServerPlayer player = EnchantmentGameTests.player(helper);
        ItemStack retained = new ItemStack(Items.DIRT, 37);
        retained.enchant(EnchantmentGameTests.enchantment(helper, ModEnchantments.SOULBOUND), 1);
        player.getInventory().setItem(7, retained);
        player.getInventory().setItem(8, new ItemStack(Items.EMERALD, 13));
        List<ItemStack> collected = new ArrayList<>();
        Consumer<LivingDeathEvent> collector = event ->
        {
            if (event.getEntity() == player)
            {
                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++)
                {
                    collected.add(player.getInventory().removeItemNoUpdate(slot));
                }
            }
        };
        var rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean previous = rule.get();
        rule.set(false, helper.getLevel().getServer());
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, collector);
        try
        {
            player.setHealth(0);
            player.die(player.damageSources().generic());
            helper.assertTrue(
                    collected.stream().noneMatch(stack -> ModEnchantments.has(stack, ModEnchantments.SOULBOUND)),
                    "Early inventory collector captured Soulbound");
            helper.assertTrue(collected.stream().filter(stack -> stack.is(Items.EMERALD)).mapToInt(ItemStack::getCount)
                    .sum() == 13, "Ordinary items must remain available to inventory collectors");
            helper.assertTrue(player.getInventory().getItem(7) == retained,
                    "Original stack must return to the dead inventory after collection");
            ServerPlayer respawned = EnchantmentGameTests.player(helper);
            respawned.restoreFrom(player, false);
            helper.assertTrue(ItemStack.matches(respawned.getInventory().getItem(7), retained),
                    "Collected death lost the retained stack on respawn");
        }
        finally
        {
            NeoForge.EVENT_BUS.unregister(collector);
            rule.set(previous, helper.getLevel().getServer());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cancelledDeathReturnsSoulboundAndKeepsItemsGrantedByOtherMods(GameTestHelper helper)
    {
        verifyCancelledDeath(helper);
        helper.succeed();
    }

    static void verifyCancelledDeath(GameTestHelper helper)
    {
        ServerPlayer player = EnchantmentGameTests.player(helper);
        ItemStack retained = new ItemStack(Items.DIRT, 37);
        retained.enchant(EnchantmentGameTests.enchantment(helper, ModEnchantments.SOULBOUND), 1);
        player.getInventory().setItem(0, retained);
        player.getInventory().setItem(8, new ItemStack(Items.EMERALD, 13));
        Consumer<LivingDeathEvent> cancel = event ->
        {
            if (event.getEntity() == player)
            {
                event.setCanceled(true);
                player.setHealth(10);
                player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
            }
        };
        var rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean previous = rule.get();
        rule.set(false, helper.getLevel().getServer());
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, cancel);
        try
        {
            player.setHealth(0);
            player.die(player.damageSources().generic());
            helper.assertTrue(player.isAlive() && player.getInventory().getItem(0) == retained,
                    "Cancelled death must immediately return the original stack and slot");
            int diamonds = player.getInventory().items.stream().filter(stack -> stack.is(Items.DIAMOND))
                    .mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(diamonds == 3 && player.getInventory().getItem(8).getCount() == 13,
                    "Restoring Soulbound lost ordinary or newly granted items");
        }
        finally
        {
            NeoForge.EVENT_BUS.unregister(cancel);
            rule.set(previous, helper.getLevel().getServer());
        }
    }
}
