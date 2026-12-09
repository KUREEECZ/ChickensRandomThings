package com.chicken.randomthings;

import com.chicken.randomthings.enchantment.ModEnchantments;
import com.chicken.randomthings.registry.ModBlocks;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EnchantmentGameTests
{

    static Holder.Reference<Enchantment> enchantment(GameTestHelper helper, ResourceKey<Enchantment> key)
    {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static ItemStack enchanted(GameTestHelper helper, ItemStack stack, ResourceKey<Enchantment> key)
    {
        stack.enchant(enchantment(helper, key), 1);
        return stack;
    }

    static ServerPlayer player(GameTestHelper helper)
    {
        return player(helper, new GameProfile(UUID.randomUUID(), "enchantment-test"));
    }

    static ServerPlayer player(GameTestHelper helper, GameProfile profile)
    {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), profile,
                ClientInformation.createDefault());
        player.connection = new ServerGamePacketListenerImpl(helper.getLevel().getServer(),
                new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false))
        {

            @Override
            public void send(Packet<?> packet)
            {
            }
        };
        player.setGameMode(GameType.SURVIVAL);
        Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 1, 3)));
        player.setPos(pos.x, pos.y, pos.z);
        return player;
    }

    @GameTest(template = "empty")
    public static void acquisitionMatchesMendingAndEnchantmentsAreCompatible(GameTestHelper helper)
    {
        var mending = enchantment(helper, Enchantments.MENDING);
        for (var key : List.of(ModEnchantments.SOULBOUND, ModEnchantments.UNUSING))
        {
            var enchantment = enchantment(helper, key);
            helper.assertTrue(enchantment.value().getMaxLevel() == 1, "Enchantments must have one level");
            for (var tag : List.of(EnchantmentTags.TREASURE, EnchantmentTags.TRADEABLE, EnchantmentTags.ON_RANDOM_LOOT,
                    EnchantmentTags.IN_ENCHANTING_TABLE, EnchantmentTags.ON_MOB_SPAWN_EQUIPMENT,
                    EnchantmentTags.ON_TRADED_EQUIPMENT, EnchantmentTags.DOUBLE_TRADE_PRICE, EnchantmentTags.CURSE))
            {
                helper.assertTrue(enchantment.is(tag) == mending.is(tag),
                        "Acquisition differs from Mending for " + tag);
            }
            helper.assertTrue(Enchantment.areCompatible(enchantment, mending), "Must support Mending");
            helper.assertTrue(Enchantment.areCompatible(enchantment, enchantment(helper, Enchantments.UNBREAKING)),
                    "Must support Unbreaking");
        }
        helper.assertTrue(Enchantment.areCompatible(enchantment(helper, ModEnchantments.SOULBOUND),
                enchantment(helper, ModEnchantments.UNUSING)), "New enchantments must work together");
        helper.assertTrue(!Enchantment.areCompatible(enchantment(helper, ModEnchantments.SOULBOUND),
                enchantment(helper, Enchantments.VANISHING_CURSE)), "Soulbound must exclude Vanishing");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void soulboundWorksInSurvivalAnvilsOnOrdinaryItems(GameTestHelper helper)
    {
        ServerPlayer player = player(helper);
        player.giveExperienceLevels(100);
        for (var item : List.of(Items.DIRT, Items.COBBLESTONE, Items.APPLE, Items.BUCKET, Items.DIAMOND_PICKAXE,
                Items.SHULKER_BOX, ModBlocks.OCEAN_BLOCK.get().asItem()))
        {
            AnvilMenu menu = new AnvilMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
            menu.getSlot(0).set(new ItemStack(item));
            menu.getSlot(1).set(EnchantedBookItem
                    .createForEnchantment(new EnchantmentInstance(enchantment(helper, ModEnchantments.SOULBOUND), 1)));
            menu.createResult();
            ItemStack result = menu.getSlot(2).getItem();
            helper.assertTrue(result.is(item) && ModEnchantments.has(result, ModEnchantments.SOULBOUND),
                    "Survival anvil must accept Soulbound on " + item);
            helper.assertTrue(menu.getSlot(2).mayPickup(player), "Enchantment must be affordable in survival");
        }
        helper.assertTrue(!new ItemStack(Items.DIRT).supportsEnchantment(enchantment(helper, ModEnchantments.UNUSING)),
                "Unusing only applies to durable items");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void soulboundSurvivesDeathSaveAndRespawnWithoutDuplicates(GameTestHelper helper)
    {
        var rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean previous = rule.get();
        rule.set(false, helper.getLevel().getServer());
        try
        {
            ServerPlayer original = player(helper);
            ItemStack dirt = enchanted(helper, new ItemStack(Items.DIRT, 37), ModEnchantments.SOULBOUND);
            ItemStack armor = enchanted(helper, new ItemStack(Items.DIAMOND_CHESTPLATE), ModEnchantments.SOULBOUND);
            armor.setDamageValue(123);
            ItemStack offhand = enchanted(helper, new ItemStack(Items.SHULKER_BOX), ModEnchantments.SOULBOUND);
            offhand.set(DataComponents.CONTAINER,
                    ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 11))));
            original.getInventory().setItem(7, dirt);
            original.setItemSlot(EquipmentSlot.CHEST, armor);
            original.setItemInHand(InteractionHand.OFF_HAND, offhand);
            original.getInventory().setItem(8, new ItemStack(Items.EMERALD, 13));
            original.setHealth(0);
            original.die(original.damageSources().generic());
            helper.assertTrue(original.getInventory().getItem(7) == dirt,
                    "Soulbound must remain in the dead inventory");
            helper.assertTrue(original.getInventory().getItem(8).isEmpty(), "Ordinary items must still drop");
            var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, original.getBoundingBox().inflate(3));
            helper.assertTrue(
                    drops.stream().anyMatch(
                            entity -> entity.getItem().is(Items.EMERALD) && entity.getItem().getCount() == 13),
                    "Ordinary death drop is missing");
            helper.assertTrue(
                    drops.stream()
                            .noneMatch(entity -> ModEnchantments.has(entity.getItem(), ModEnchantments.SOULBOUND)),
                    "Soulbound items must never spawn as death drops");
            // Recreate a login while still dead, before respawning.
            CompoundTag saved = original.saveWithoutId(new CompoundTag());
            ServerPlayer reloaded = player(helper);
            reloaded.load(saved);
            ServerPlayer respawned = player(helper);
            respawned.restoreFrom(reloaded, false);
            helper.assertTrue(ItemStack.matches(respawned.getInventory().getItem(7), dirt),
                    "Stack and slot must survive respawn");
            helper.assertTrue(ItemStack.matches(respawned.getItemBySlot(EquipmentSlot.CHEST), armor),
                    "Armor damage must survive");
            helper.assertTrue(ItemStack.matches(respawned.getOffhandItem(), offhand), "Offhand must survive");
            helper.assertTrue(reloaded.getInventory().isEmpty(), "Retained items must be moved out of the old player");
            respawned.restoreFrom(reloaded, false);
            helper.assertTrue(respawned.getInventory().getItem(7).getCount() == 37,
                    "Repeated restore must not duplicate stacks");
        }
        finally
        {
            rule.set(previous, helper.getLevel().getServer());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void soulboundRespectsKeepInventoryAndEndReturn(GameTestHelper helper)
    {
        var rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean previous = rule.get();
        rule.set(true, helper.getLevel().getServer());
        try
        {
            ServerPlayer original = player(helper);
            original.getInventory().setItem(4,
                    enchanted(helper, new ItemStack(Items.DIRT, 12), ModEnchantments.SOULBOUND));
            original.getInventory().setItem(5, new ItemStack(Items.DIAMOND, 3));
            original.setHealth(0);
            original.die(original.damageSources().generic());
            ServerPlayer respawned = player(helper);
            respawned.restoreFrom(original, false);
            helper.assertTrue(respawned.getInventory().getItem(4).getCount() == 12,
                    "keepInventory must not double Soulbound");
            helper.assertTrue(respawned.getInventory().getItem(5).getCount() == 3,
                    "keepInventory must keep ordinary items");
            rule.set(false, helper.getLevel().getServer());
            ServerPlayer endReturn = player(helper);
            endReturn.restoreFrom(respawned, true);
            helper.assertTrue(endReturn.getInventory().getItem(4).getCount() == 12,
                    "End return must copy exactly once");
            helper.assertTrue(respawned.getInventory().getItem(4).getCount() == 12,
                    "End return must not move original inventory");
            helper.assertTrue(endReturn.drop(endReturn.getInventory().removeItem(4, 1), false, false) != null,
                    "Soulbound must allow intentional drops");
        }
        finally
        {
            rule.set(previous, helper.getLevel().getServer());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unusingStopsMiningAttackingAndItemUseUntilRepair(GameTestHelper helper)
    {
        ServerPlayer player = player(helper);
        ItemStack pickaxe = enchanted(helper, new ItemStack(Items.DIAMOND_PICKAXE), ModEnchantments.UNUSING);
        pickaxe.setDamageValue(pickaxe.getMaxDamage() - 6);
        player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
        BlockPos first = new BlockPos(2, 1, 2);
        BlockPos second = first.east();
        helper.setBlock(first, Blocks.STONE);
        helper.setBlock(second, Blocks.STONE);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(first)), "Healthy tool must mine");
        helper.assertTrue(pickaxe.getMaxDamage() - pickaxe.getDamageValue() == 5,
                "Last safe use must consume durability");
        helper.assertTrue(!player.gameMode.destroyBlock(helper.absolutePos(second)),
                "Depleted tool must not break blocks");
        helper.assertBlockPresent(Blocks.STONE, second);
        pickaxe.setDamageValue(0);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(second)), "Repair must restore mining");
        ItemStack sword = enchanted(helper, new ItemStack(Items.DIAMOND_SWORD), ModEnchantments.UNUSING);
        sword.setDamageValue(sword.getMaxDamage() - 5);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        var target = helper.spawn(EntityType.PIG, new BlockPos(4, 1, 3));
        float health = target.getHealth();
        player.attack(target);
        helper.assertTrue(target.getHealth() == health, "Depleted weapon must not deal free damage");
        sword.setDamageValue(0);
        player.doTick();
        player.attack(target);
        helper.assertTrue(target.getHealth() < health, "Repaired weapon must deal damage");
        for (var item : List.of(Items.BOW, Items.CROSSBOW, Items.FISHING_ROD, Items.SHIELD, Items.TRIDENT))
        {
            ItemStack stack = enchanted(helper, new ItemStack(item), ModEnchantments.UNUSING);
            stack.setDamageValue(stack.getMaxDamage() - 5);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            helper.assertTrue(stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND)
                    .getResult() == InteractionResult.FAIL, "Depleted item must refuse right click: " + item);
        }
        ItemStack hoe = enchanted(helper, new ItemStack(Items.DIAMOND_HOE), ModEnchantments.UNUSING);
        hoe.setDamageValue(hoe.getMaxDamage() - 5);
        player.setItemInHand(InteractionHand.MAIN_HAND, hoe);
        BlockPos dirt = new BlockPos(2, 1, 3);
        helper.setBlock(dirt, Blocks.DIRT);
        player.gameMode.useItemOn(player, helper.getLevel(), hoe, InteractionHand.MAIN_HAND, new BlockHitResult(
                Vec3.atCenterOf(helper.absolutePos(dirt)), Direction.UP, helper.absolutePos(dirt), false));
        helper.assertBlockPresent(Blocks.DIRT, dirt);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unusingProtectsAgainstLargeHitsAndLeavesOtherItemsAlone(GameTestHelper helper)
    {
        ServerPlayer player = player(helper);
        for (var item : List.of(Items.DIAMOND_PICKAXE, Items.DIAMOND_CHESTPLATE, Items.SHIELD, Items.ELYTRA))
        {
            ItemStack stack = enchanted(helper, new ItemStack(item), ModEnchantments.UNUSING);
            stack.setDamageValue(stack.getMaxDamage() - 6);
            stack.hurtAndBreak(100000, player, EquipmentSlot.MAINHAND);
            helper.assertTrue(!stack.isEmpty() && stack.getDamageValue() == stack.getMaxDamage() - 1,
                    "A large durability hit must preserve the last point: " + item);
            stack.hurtAndBreak(100000, player, EquipmentSlot.MAINHAND);
            helper.assertTrue(!stack.isEmpty(), "Depleted gear must never break");
        }
        ItemStack ordinary = new ItemStack(Items.DIAMOND_PICKAXE);
        ordinary.setDamageValue(ordinary.getMaxDamage() - 1);
        ordinary.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        helper.assertTrue(ordinary.isEmpty(), "Ordinary tools must still break");
        ItemStack unbreakable = enchanted(helper, new ItemStack(Items.DIAMOND_PICKAXE), ModEnchantments.UNUSING);
        unbreakable.setDamageValue(unbreakable.getMaxDamage() - 1);
        unbreakable.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        helper.assertTrue(!ModEnchantments.isInactive(unbreakable), "Unbreakable gear must stay usable");
        ItemStack shortLived = enchanted(helper, new ItemStack(Items.DIAMOND_PICKAXE), ModEnchantments.UNUSING);
        shortLived.set(DataComponents.MAX_DAMAGE, 3);
        helper.assertTrue(!ModEnchantments.isInactive(shortLived), "Short-lived gear must not start inactive");
        shortLived.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        helper.assertTrue(!ModEnchantments.isInactive(shortLived), "A safe use must remain available");
        shortLived.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        helper.assertTrue(ModEnchantments.isInactive(shortLived) && !shortLived.isEmpty(),
                "Last durability must lock short-lived gear");
        ItemStack crossbow = enchanted(helper, new ItemStack(Items.CROSSBOW), ModEnchantments.UNUSING);
        crossbow.setDamageValue(crossbow.getMaxDamage() - 8);
        crossbow.set(DataComponents.CHARGED_PROJECTILES,
                ChargedProjectiles.of(List.of(new ItemStack(Items.FIREWORK_ROCKET),
                        new ItemStack(Items.FIREWORK_ROCKET), new ItemStack(Items.FIREWORK_ROCKET))));
        player.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        helper.assertTrue(
                crossbow.use(helper.getLevel(), player, InteractionHand.MAIN_HAND)
                        .getResult() == InteractionResult.FAIL,
                "A firework volley must be blocked before its combined cost would break the crossbow");
        helper.assertTrue(crossbow.get(DataComponents.CHARGED_PROJECTILES).getItems().size() == 3,
                "Blocked volley must not consume loaded ammunition");
        crossbow.setDamageValue(crossbow.getMaxDamage() - 10);
        crossbow.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!crossbow.isEmpty() && crossbow.getDamageValue() == crossbow.getMaxDamage() - 1,
                "A safe volley must spend all nine durability points and leave the last one");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void depletedArmorAndShieldsStopProtectingAndRepairRestoresThem(GameTestHelper helper)
    {
        ServerPlayer player = player(helper);
        ItemStack armor = enchanted(helper, new ItemStack(Items.DIAMOND_CHESTPLATE), ModEnchantments.UNUSING);
        armor.enchant(enchantment(helper, Enchantments.PROTECTION), 4);
        player.setItemSlot(EquipmentSlot.CHEST, armor);
        player.doTick();
        helper.assertTrue(player.getArmorValue() == 8, "Healthy armor must protect");
        helper.assertTrue(
                EnchantmentHelper.getDamageProtection(helper.getLevel(), player, player.damageSources().generic()) > 0,
                "Healthy armor's protection enchantment must work");
        armor.setDamageValue(armor.getMaxDamage() - 6);
        armor.hurtAndBreak(1, player, EquipmentSlot.CHEST);
        helper.assertTrue(player.getArmorValue() == 0, "Depleted armor must immediately lose armor points");
        helper.assertTrue(
                EnchantmentHelper.getDamageProtection(helper.getLevel(), player, player.damageSources().generic()) == 0,
                "Depleted armor must not keep free Protection");
        player.doTick();
        armor.setDamageValue(0);
        player.doTick();
        helper.assertTrue(player.getArmorValue() == 8, "Repair must restore armor points");
        helper.assertTrue(
                EnchantmentHelper.getDamageProtection(helper.getLevel(), player, player.damageSources().generic()) > 0,
                "Repair must restore Protection");
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.doTick();
        helper.assertTrue(player.getArmorValue() == 0, "Removing repaired armor must leave no stale modifiers");
        ItemStack shield = enchanted(helper, new ItemStack(Items.SHIELD), ModEnchantments.UNUSING);
        player.setItemInHand(InteractionHand.OFF_HAND, shield);
        shield.use(helper.getLevel(), player, InteractionHand.OFF_HAND);
        for (int tick = 0; tick < 7; tick++)
        {
            player.doTick();
        }
        helper.assertTrue(player.isBlocking(), "Healthy shield must block");
        shield.hurtAndBreak(shield.getMaxDamage() - 1, player, EquipmentSlot.OFFHAND);
        helper.assertTrue(!player.isBlocking() && !shield.isEmpty(),
                "Depleted shield must stop blocking without breaking");
        ItemStack elytra = enchanted(helper, new ItemStack(Items.ELYTRA), ModEnchantments.UNUSING);
        elytra.setDamageValue(elytra.getMaxDamage() - 5);
        helper.assertTrue(!elytra.canElytraFly(player), "Depleted elytra must not grant free flight");
        elytra.setDamageValue(0);
        helper.assertTrue(elytra.canElytraFly(player), "Repaired elytra must fly again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mendingCanReactivateDepletedEquipment(GameTestHelper helper)
    {
        ServerPlayer player = player(helper);
        ItemStack armor = enchanted(helper, new ItemStack(Items.DIAMOND_CHESTPLATE), ModEnchantments.UNUSING);
        armor.enchant(enchantment(helper, Enchantments.MENDING), 1);
        armor.setDamageValue(armor.getMaxDamage() - 1);
        player.setItemSlot(EquipmentSlot.CHEST, armor);
        player.doTick();
        helper.assertTrue(player.getArmorValue() == 0, "Depleted armor must start inactive");
        var orb = new ExperienceOrb(helper.getLevel(), player.getX(), player.getY(), player.getZ(), 10);
        helper.getLevel().addFreshEntity(orb);
        player.takeXpDelay = 0;
        orb.playerTouch(player);
        helper.assertTrue(armor.getDamageValue() == armor.getMaxDamage() - 21,
                "Mending must repair inactive gear with real XP");
        player.doTick();
        helper.assertTrue(!ModEnchantments.isInactive(armor) && player.getArmorValue() == 8,
                "Mending must reactivate armor automatically");
        helper.succeed();
    }
}
