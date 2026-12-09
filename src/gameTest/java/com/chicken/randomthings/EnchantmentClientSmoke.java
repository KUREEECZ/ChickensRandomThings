package com.chicken.randomthings;

import com.chicken.randomthings.enchantment.ModEnchantments;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Connected-client data sync, death/respawn, depleted gear and XP repair
 * regression.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class EnchantmentClientSmoke
{

    private static int ticks;

    private EnchantmentClientSmoke()
    {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.enchantmentSmoke"))
        {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        MinecraftServer server = client.getSingleplayerServer();
        if (client.level == null || client.player == null || server == null)
        {
            return;
        }
        ticks++;
        if (ticks == 40)
        {
            client.options.pauseOnLostFocus = false;
            server.execute(() -> setUp(server));
        }
        else if (ticks == 120)
        {
            require(ModEnchantments.has(client.player.getInventory().getItem(4), ModEnchantments.SOULBOUND),
                    "Soulbound on dirt did not synchronize");
            require(ModEnchantments.isInactive(client.player.getMainHandItem()), "Depleted tool did not synchronize");
            require(client.player.getArmorValue() == 0, "Depleted armor still protects on the client");
            require(client.player.getOffhandItem().use(client.level, client.player, InteractionHand.OFF_HAND)
                    .getResult() == InteractionResult.FAIL, "Depleted shield can still be used on the client");
            client.setScreen(new InventoryScreen(client.player));
        }
        else if (ticks == 140)
        {
            capture(client, "enchantments-before-death.png");
            client.setScreen(null);
        }
        else if (ticks == 160)
        {
            server.execute(() ->
            {
                ServerPlayer player = server.getPlayerList().getPlayer(client.player.getUUID());
                player.setHealth(0);
                player.die(player.damageSources().generic());
                var drops = player.serverLevel().getEntitiesOfClass(ItemEntity.class,
                        player.getBoundingBox().inflate(3));
                require(drops.stream()
                        .noneMatch(drop -> ModEnchantments.has(drop.getItem(), ModEnchantments.SOULBOUND)),
                        "Soulbound spawned as a death drop");
                require(drops.stream().anyMatch(drop -> drop.getItem().is(Items.EMERALD)),
                        "Ordinary death drops missing");
            });
        }
        else if (ticks == 200)
        {
            require(client.player.isDeadOrDying(), "Death did not reach the client");
            client.player.connection
                    .send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
        }
        else if (ticks == 260)
        {
            require(client.player.isAlive(), "Connected-client respawn failed");
            require(client.player.getInventory().getItem(4).is(Items.DIRT)
                    && client.player.getInventory().getItem(4).getCount() == 13,
                    "Dirt stack/slot lost or duplicated on respawn");
            require(ModEnchantments.isInactive(client.player.getItemBySlot(EquipmentSlot.CHEST)),
                    "Soulbound armor was lost or changed");
            require(client.player.getInventory().getItem(5).isEmpty(), "Ordinary item was incorrectly retained");
            client.setScreen(new InventoryScreen(client.player));
        }
        else if (ticks == 280)
        {
            capture(client, "enchantments-after-respawn.png");
            client.setScreen(null);
            server.execute(() ->
            {
                ServerPlayer player = server.getPlayerList().getPlayer(client.player.getUUID());
                player.takeXpDelay = 0;
                var orb = new ExperienceOrb(player.serverLevel(), player.getX(), player.getY(), player.getZ(), 10);
                player.serverLevel().addFreshEntity(orb);
                orb.playerTouch(player);
            });
        }
        else if (ticks == 340)
        {
            require(!ModEnchantments.isInactive(client.player.getItemBySlot(EquipmentSlot.CHEST))
                    && client.player.getArmorValue() == 8, "Mending repair/protection did not synchronize");
            client.setScreen(new InventoryScreen(client.player));
        }
        else if (ticks == 360)
        {
            capture(client, "enchantments-after-mending.png");
            System.out.println("Enchantment connected-client smoke passed");
            client.stop();
        }
    }

    private static void setUp(MinecraftServer server)
    {
        for (ServerPlayer player : server.getPlayerList().getPlayers())
        {
            var level = player.serverLevel();
            level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(false, server);
            for (int x = -4; x <= 4; x++)
            {
                for (int z = -4; z <= 4; z++)
                {
                    level.setBlock(new BlockPos(x, 99, z), Blocks.STONE.defaultBlockState(), 3);
                }
            }
            player.setRespawnPosition(level.dimension(), new BlockPos(0, 100, 0), 0, true, false);
            player.teleportTo(level, 0.5, 100, 0.5, 0, 0);
            player.setGameMode(GameType.SURVIVAL);
            player.setHealth(player.getMaxHealth());
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(5);
            player.experienceLevel = 0;
            player.totalExperience = 0;
            player.experienceProgress = 0;
            // Previous smoke scenes can leave drops and XP at the respawn location.
            // Keep them from repairing the depleted armor before its assertion.
            for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, player.getBoundingBox().inflate(16)))
            {
                orb.discard();
            }
            for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(16)))
            {
                drop.discard();
            }
            player.getInventory().clearContent();
            player.getInventory().selected = 0;
            player.connection.send(new ClientboundSetCarriedItemPacket(0));
            var lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            var soulbound = lookup.getOrThrow(ModEnchantments.SOULBOUND);
            var unusing = lookup.getOrThrow(ModEnchantments.UNUSING);
            var tool = new ItemStack(Items.DIAMOND_PICKAXE);
            tool.enchant(soulbound, 1);
            tool.enchant(unusing, 1);
            tool.setDamageValue(tool.getMaxDamage() - 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, tool);
            var shield = new ItemStack(Items.SHIELD);
            shield.enchant(soulbound, 1);
            shield.enchant(unusing, 1);
            shield.setDamageValue(shield.getMaxDamage() - 1);
            player.setItemInHand(InteractionHand.OFF_HAND, shield);
            var armor = new ItemStack(Items.DIAMOND_CHESTPLATE);
            armor.enchant(soulbound, 1);
            armor.enchant(unusing, 1);
            armor.enchant(lookup.getOrThrow(Enchantments.MENDING), 1);
            armor.setDamageValue(armor.getMaxDamage() - 1);
            player.setItemSlot(EquipmentSlot.CHEST, armor);
            player.getInventory().setItem(2,
                    EnchantedBookItem.createForEnchantment(new EnchantmentInstance(soulbound, 1)));
            player.getInventory().setItem(3,
                    EnchantedBookItem.createForEnchantment(new EnchantmentInstance(unusing, 1)));
            var dirt = new ItemStack(Items.DIRT, 13);
            dirt.enchant(soulbound, 1);
            player.getInventory().setItem(4, dirt);
            player.getInventory().setItem(5, new ItemStack(Items.EMERALD, 9));
        }
    }

    private static void require(boolean condition, String message)
    {
        if (!condition)
        {
            throw new IllegalStateException(message);
        }
    }

    private static void capture(Minecraft client, String filename)
    {
        try
        {
            var path = client.gameDirectory.toPath().resolve("screenshots").resolve(filename);
            Files.createDirectories(path.getParent());
            try (var screenshot = Screenshot.takeScreenshot(client.getMainRenderTarget()))
            {
                screenshot.writeToFile(path);
            }
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }
}
