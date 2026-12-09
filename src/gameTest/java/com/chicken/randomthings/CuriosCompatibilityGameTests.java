package com.chicken.randomthings;

import com.chicken.randomthings.config.FeatureConfig;
import com.chicken.randomthings.enchantment.ModEnchantments;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.DropRulesEvent;
import top.theillusivec4.curios.api.type.capability.ICurio.DropRule;

/**
 * Run with -PcuriosSmoke; Curios is absent from normal runs and the release
 * jar.
 */
@GameTestHolder("chickensrandomthings_curios")
@PrefixGameTestTemplate(false)
public final class CuriosCompatibilityGameTests
{
    @GameTest(template = "empty")
    public static void equippedAndCosmeticItemsSurviveGravesSaveAndRespawn(GameTestHelper helper)
    {
        ServerPlayer original = equippedPlayer(helper);
        ItemStack equipped = slots(original, false).getStackInSlot(0).copy();
        ItemStack cosmetic = slots(original, true).getStackInSlot(0).copy();
        die(helper, original);
        helper.assertTrue(
                ItemStack.matches(slots(original, false).getStackInSlot(0), equipped)
                        && ItemStack.matches(slots(original, true).getStackInSlot(0), cosmetic),
                "Soulbound accessories did not remain in their original equipped/cosmetic slots");
        helper.assertTrue(
                slots(original, false).getStackInSlot(1).isEmpty() && slots(original, true).getStackInSlot(1).isEmpty(),
                "Ordinary accessories were incorrectly retained");
        helper.runAfterDelay(3, () ->
        {
            try
            {
                List<ItemStack> collected = deathItems(helper, original);
                helper.assertTrue(count(collected, Items.EMERALD) == 13 && count(collected, Items.LAPIS_LAZULI) == 7,
                        "Ordinary functional/cosmetic accessories did not reach drops or the actual grave");
                helper.assertTrue(
                        collected.stream().noneMatch(stack -> ModEnchantments.has(stack, ModEnchantments.SOULBOUND)),
                        "Grave/drop storage contains a Soulbound accessory copy");
                CompoundTag save = original.saveWithoutId(new CompoundTag());
                ServerPlayer reloaded = EnchantmentGameTests.player(helper, original.getGameProfile());
                reloaded.load(save);
                ServerPlayer respawned = respawn(helper, reloaded);
                helper.assertTrue(
                        ItemStack.matches(slots(respawned, false).getStackInSlot(0), equipped)
                                && ItemStack.matches(slots(respawned, true).getStackInSlot(0), cosmetic),
                        "Curios relog/respawn changed slots, durability or container contents");
                helper.assertTrue(soulboundCount(reloaded) == 0 && soulboundCount(respawned) == 2,
                        "Curios respawn left a second copy in the old player");
                ServerPlayer second = respawn(helper, reloaded);
                helper.assertTrue(soulboundCount(second) == 0 && soulboundCount(respawned) == 2,
                        "A second respawn restored another copy of the accessories");
                helper.succeed();
            }
            catch (ReflectiveOperationException exception)
            {
                throw new IllegalStateException("Could not inspect grave contents", exception);
            }
        });
    }

    @GameTest(template = "empty")
    public static void cancelledDeathReturnsAccessoriesAndPreservesGrantedItems(GameTestHelper helper)
    {
        ServerPlayer player = equippedPlayer(helper);
        ItemStack equipped = slots(player, false).getStackInSlot(0);
        ItemStack cosmetic = slots(player, true).getStackInSlot(0);
        Consumer<LivingDeathEvent> cancel = event ->
        {
            if (event.getEntity() == player)
            {
                helper.assertTrue(
                        slots(player, false).getStackInSlot(0).isEmpty()
                                && slots(player, true).getStackInSlot(0).isEmpty(),
                        "Soulbound accessories were visible to early grave collectors");
                slots(player, false).setStackInSlot(0, new ItemStack(Items.DIAMOND, 3));
                player.setHealth(10);
                event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, cancel);
        try
        {
            die(helper, player);
            helper.assertTrue(
                    player.isAlive() && slots(player, false).getStackInSlot(0) == equipped
                            && slots(player, true).getStackInSlot(0) == cosmetic,
                    "Cancelled death lost or copied the original accessories");
            helper.assertTrue(count(player.getInventory().items, Items.DIAMOND) == 3,
                    "Restoring an accessory destroyed the item granted by another death listener");
        }
        finally
        {
            NeoForge.EVENT_BUS.unregister(cancel);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void keepInventoryAndEndReturnPreserveCuriosBehavior(GameTestHelper helper)
    {
        ServerPlayer player = equippedPlayer(helper);
        var rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean previous = rule.get();
        rule.set(true, helper.getLevel().getServer());
        try
        {
            player.setHealth(0);
            player.die(player.damageSources().generic());
            ServerPlayer respawned = EnchantmentGameTests.player(helper, player.getGameProfile());
            respawned.restoreFrom(player, false);
            helper.assertTrue(
                    soulboundCount(respawned) == 2 && slots(respawned, false).getStackInSlot(1).getCount() == 13
                            && slots(respawned, true).getStackInSlot(1).getCount() == 7,
                    "keepInventory changed ordinary or Soulbound accessory contents");
            ServerPlayer endReturn = EnchantmentGameTests.player(helper, player.getGameProfile());
            endReturn.restoreFrom(respawned, true);
            helper.assertTrue(soulboundCount(endReturn) == 2 && soulboundCount(respawned) == 2,
                    "End return must copy Curios data without consuming the original inventory");
        }
        finally
        {
            rule.set(previous, helper.getLevel().getServer());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void curiosDropOverridesCannotDropSoulboundWithKeepInventory(GameTestHelper helper)
    {
        ServerPlayer player = equippedPlayer(helper);
        // Keep the optional event signature off the outer class: NeoForge inspects
        // all GameTest method signatures even when this test namespace is disabled.
        Consumer<DropRulesEvent> override = new Consumer<>()
        {
            @Override
            public void accept(DropRulesEvent event)
            {
                if (event.getEntity() == player)
                {
                    event.addOverride(stack -> true, DropRule.ALWAYS_DROP);
                }
            }
        };
        var rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean previous = rule.get();
        rule.set(true, helper.getLevel().getServer());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, override);
        try
        {
            player.setHealth(0);
            player.die(player.damageSources().generic());
            helper.assertTrue(
                    soulboundCount(player) == 2 && slots(player, false).getStackInSlot(1).isEmpty()
                            && slots(player, true).getStackInSlot(1).isEmpty(),
                    "Soulbound must protect accessories when Curios overrides vanilla keepInventory");
            ServerPlayer respawned = EnchantmentGameTests.player(helper, player.getGameProfile());
            respawned.restoreFrom(player, false);
            helper.assertTrue(soulboundCount(respawned) == 2, "Curios override lost retained accessories on respawn");
        }
        finally
        {
            NeoForge.EVENT_BUS.unregister(override);
            rule.set(previous, helper.getLevel().getServer());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void disabledSoulboundDoesNotRetainNewAccessoryDeaths(GameTestHelper helper)
    {
        ServerPlayer player = equippedPlayer(helper);
        ModConfigSpec.BooleanValue enabled = soulboundToggle();
        boolean previous = enabled.get();
        enabled.set(false);
        enabled.clearCache();
        try
        {
            die(helper, player);
            helper.assertTrue(soulboundCount(player) == 0, "Disabled Soulbound still protects accessory slots");
        }
        finally
        {
            enabled.set(previous);
            enabled.clearCache();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void disablingAfterDeathStillReturnsRetainedAccessories(GameTestHelper helper)
    {
        ServerPlayer original = equippedPlayer(helper);
        die(helper, original);
        ModConfigSpec.BooleanValue enabled = soulboundToggle();
        boolean previous = enabled.get();
        enabled.set(false);
        enabled.clearCache();
        try
        {
            ServerPlayer respawned = respawn(helper, original);
            helper.assertTrue(soulboundCount(respawned) == 2 && soulboundCount(original) == 0,
                    "Disabling Soulbound after death lost or duplicated already retained accessories");
        }
        finally
        {
            enabled.set(previous);
            enabled.clearCache();
        }
        helper.succeed();
    }

    private static ServerPlayer equippedPlayer(GameTestHelper helper)
    {
        ServerPlayer player = EnchantmentGameTests.player(helper);
        ItemStack container = new ItemStack(Items.SHULKER_BOX);
        container.enchant(EnchantmentGameTests.enchantment(helper, ModEnchantments.SOULBOUND), 1);
        container.set(DataComponents.CONTAINER,
                ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 11))));
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        tool.enchant(EnchantmentGameTests.enchantment(helper, ModEnchantments.SOULBOUND), 1);
        tool.setDamageValue(123);
        slots(player, false).setStackInSlot(0, container);
        slots(player, true).setStackInSlot(0, tool);
        slots(player, false).setStackInSlot(1, new ItemStack(Items.EMERALD, 13));
        slots(player, true).setStackInSlot(1, new ItemStack(Items.LAPIS_LAZULI, 7));
        return player;
    }

    private static IItemHandlerModifiable slots(ServerPlayer player, boolean cosmetic)
    {
        var group = CuriosApi.getCuriosInventory(player).orElseThrow().getStacksHandler("soulbound_test").orElseThrow();
        return cosmetic ? group.getCosmeticStacks() : group.getStacks();
    }

    private static int soulboundCount(ServerPlayer player)
    {
        int count = 0;
        for (boolean cosmetic : new boolean[] { false, true })
        {
            var slots = slots(player, cosmetic);
            for (int index = 0; index < slots.getSlots(); index++)
            {
                ItemStack stack = slots.getStackInSlot(index);
                if (ModEnchantments.has(stack, ModEnchantments.SOULBOUND))
                {
                    count += stack.getCount();
                }
            }
        }
        return count;
    }

    private static void die(GameTestHelper helper, ServerPlayer player)
    {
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
    }

    private static ServerPlayer respawn(GameTestHelper helper, ServerPlayer original)
    {
        var rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean previous = rule.get();
        rule.set(false, helper.getLevel().getServer());
        try
        {
            ServerPlayer player = EnchantmentGameTests.player(helper, original.getGameProfile());
            player.restoreFrom(original, false);
            return player;
        }
        finally
        {
            rule.set(previous, helper.getLevel().getServer());
        }
    }

    private static ModConfigSpec.BooleanValue soulboundToggle()
    {
        return FeatureConfig.SPEC.getValues().get(List.of("features", "soulbound"));
    }

    private static int count(List<ItemStack> items, Item item)
    {
        return items.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static List<ItemStack> deathItems(GameTestHelper helper, ServerPlayer player)
            throws ReflectiveOperationException
    {
        if (ModList.get().isLoaded("gravestone") || ModList.get().isLoaded("corpse") || ModList.get().isLoaded("yigd"))
        {
            return GraveCompatibilityGameTests.graveItems(helper, player);
        }
        List<ItemStack> items = new ArrayList<>();
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                player.getBoundingBox().inflate(3)))
        {
            items.add(entity.getItem());
        }
        return items;
    }
}
