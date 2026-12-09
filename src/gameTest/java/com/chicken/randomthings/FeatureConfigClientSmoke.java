package com.chicken.randomthings;

import com.chicken.randomthings.block.WindowBlock;
import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.config.FeatureAvailability;
import com.chicken.randomthings.config.FeatureConfig;
import com.chicken.randomthings.enchantment.ModEnchantments;
import com.chicken.randomthings.registry.ModBlocks;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Global enabled config + disabled world override: sync, reload, rendering and
 * logout.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class FeatureConfigClientSmoke
{

    private static int ticks;
    private static int logoutTicks;
    private static boolean disconnecting;
    private static volatile boolean reloaded;

    private FeatureConfigClientSmoke()
    {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.featureConfigSmoke"))
        {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (disconnecting)
        {
            if (client.level == null && !FeatureConfig.SPEC.isLoaded())
            {
                for (Feature feature : Feature.values())
                {
                    require(feature.isEnabled(), "Disabled settings leaked past logout");
                }
                System.out.println("Feature configuration connected-client smoke passed");
                client.stop();
            }
            else if (++logoutTicks > 100)
            {
                throw new IllegalStateException("Server configuration did not unload");
            }
            return;
        }
        var server = client.getSingleplayerServer();
        if (client.level == null || client.player == null || server == null)
        {
            return;
        }
        ticks++;
        if (ticks == 40)
        {
            client.options.hideGui = true;
            client.options.pauseOnLostFocus = false;
            server.execute(() ->
            {
                for (var player : server.getPlayerList().getPlayers())
                {
                    var level = player.serverLevel();
                    player.setGameMode(GameType.CREATIVE);
                    player.teleportTo(level, 0, 100, 0.5, 0, -6);
                    player.getInventory().clearContent();
                    for (int x = -10; x <= 10; x++)
                    {
                        for (int z = -2; z <= 9; z++)
                        {
                            level.setBlock(new BlockPos(x, 99, z), Blocks.STONE.defaultBlockState(), 3);
                        }
                    }
                    var blocks = new WindowBlock[] { ModBlocks.SKY_BLOCK.get(), ModBlocks.INVERTED_SKY_BLOCK.get(),
                            ModBlocks.VOID_BLOCK.get(), ModBlocks.INVERTED_VOID_BLOCK.get(),
                            ModBlocks.OCEAN_BLOCK.get(), ModBlocks.INVERTED_OCEAN_BLOCK.get() };
                    for (int panel = 0; panel < blocks.length; panel++)
                    {
                        for (int x = -9 + panel * 3; x < -6 + panel * 3; x++)
                        {
                            for (int y = 100; y <= 103; y++)
                            {
                                level.setBlock(new BlockPos(x, y, 8),
                                        blocks[panel].defaultBlockState().setValue(WindowBlock.POWERED, true), 3);
                            }
                        }
                    }
                    var lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                    var shield = new ItemStack(Items.SHIELD);
                    shield.enchant(lookup.getOrThrow(ModEnchantments.UNUSING), 1);
                    shield.setDamageValue(shield.getMaxDamage() - 1);
                    player.setItemInHand(InteractionHand.OFF_HAND, shield);
                    var armor = new ItemStack(Items.DIAMOND_CHESTPLATE);
                    armor.enchant(lookup.getOrThrow(ModEnchantments.UNUSING), 1);
                    armor.setDamageValue(armor.getMaxDamage() - 1);
                    player.setItemSlot(EquipmentSlot.CHEST, armor);
                    player.setGameMode(GameType.SURVIVAL);
                }
            });
        }
        else if (ticks == 140)
        {
            verify(client);
            capture(client, "features-disabled.png");
        }
        else if (ticks == 160)
        {
            server.execute(() -> server.reloadResources(server.getPackRepository().getSelectedIds())
                    .thenRun(() -> reloaded = true));
        }
        else if (ticks == 240)
        {
            require(reloaded, "Datapack reload did not complete");
            verify(client);
            capture(client, "features-disabled-after-reload.png");
        }
        else if (ticks == 260)
        {
            disconnecting = true;
            client.level.disconnect();
            client.disconnect(new TitleScreen());
        }
    }

    private static void verify(Minecraft client)
    {
        require(FeatureConfig.SPEC.isLoaded(), "Server configuration did not load");
        for (Feature feature : Feature.values())
        {
            require(!feature.isEnabled(), "World/server settings did not reach client: " + feature);
        }
        for (var key : List.of(ModEnchantments.SOULBOUND, ModEnchantments.UNUSING))
        {
            var enchantment = client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
            require(!enchantment.is(EnchantmentTags.TRADEABLE) && !enchantment.is(EnchantmentTags.ON_RANDOM_LOOT),
                    "Disabled acquisition tags reached client");
        }
        require(client.level.getRecipeManager().getRecipes().stream()
                .noneMatch(recipe -> FeatureAvailability
                        .isDisabledContent(recipe.value().getResultItem(client.level.registryAccess()))),
                "Disabled recipes reached client");
        CreativeModeTabs.tryRebuildTabContents(client.level.enabledFeatures(), true, client.level.registryAccess());
        for (var tab : CreativeModeTabs.tabs())
        {
            require(tab.getDisplayItems().stream().noneMatch(FeatureAvailability::isDisabledContent),
                    "Disabled content in creative tab");
            require(tab.getSearchTabDisplayItems().stream().noneMatch(FeatureAvailability::isDisabledContent),
                    "Disabled content in creative search");
        }
        require(client.player.getArmorValue() == 8 && !ModEnchantments.isInactive(client.player.getOffhandItem()),
                "Disabled Unusing still affects client equipment");
        require(client.player.getOffhandItem().use(client.level, client.player, InteractionHand.OFF_HAND)
                .getResult() != InteractionResult.FAIL, "Disabled Unusing still blocks shield use");
        var state = client.level.getBlockState(new BlockPos(-8, 101, 8));
        require(state.getBlock() instanceof WindowBlock block && !block.isWindow(state)
                && state.getRenderShape() == RenderShape.MODEL, "Disabled windows still render effects");
    }

    private static void require(boolean value, String message)
    {
        if (!value)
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
