package com.chicken.randomthings;

import com.chicken.randomthings.client.scraping.ScrapingScreen;
import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.scraping.ScrapingLogic;
import com.chicken.randomthings.scraping.ScrapingMenu;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Real open/menu-click packets, chisel screen, XP, close-with-one-output,
 * repeat extraction and reload.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class ScrapingClientSmoke
{

    private static final BlockPos POS = new BlockPos(0, 100, 3);
    private static int ticks;
    private static boolean reloaded;
    private static volatile int xpTarget = -1;
    private static int xpWait;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.scrapingSmoke"))
        {
            return;
        }
        var client = Minecraft.getInstance();
        var server = client.getSingleplayerServer();
        if (client.level == null || client.player == null || server == null)
        {
            return;
        }
        ticks++;
        if (ticks == 40)
        {
            client.options.hideGui = false;
            client.options.pauseOnLostFocus = false;
            server.execute(() ->
            {
                var level = server.overworld();
                level.setDayTime(6000);
                level.setWeatherParameters(6000, 0, false, false);
                for (int x = -4; x <= 4; x++)
                {
                    for (int z = -3; z <= 6; z++)
                    {
                        level.setBlock(new BlockPos(x, 99, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                        for (int y = 100; y <= 104; y++)
                        {
                            level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
                level.setBlock(POS, ModBlocks.SCRAPING_TABLE.get().defaultBlockState(), 3);
                server.getPlayerList().getPlayers().forEach(player ->
                {
                    player.setGameMode(GameType.SURVIVAL);
                    player.getInventory().clearContent();
                    player.getInventory().selected = 8;
                    player.teleportTo(level, .5, 100, .5, 0, 8);
                    player.experienceLevel = 0;
                    player.giveExperienceLevels(20);
                    var source = new ItemStack(Items.DIAMOND_PICKAXE);
                    source.setDamageValue(123);
                    source.set(DataComponents.CUSTOM_NAME, Component.literal("Test Pick"));
                    source.set(DataComponents.REPAIR_COST, 19);
                    var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                    source.enchant(registry.getOrThrow(Enchantments.MENDING), 1);
                    source.enchant(registry.getOrThrow(Enchantments.UNBREAKING), 3);
                    player.getInventory().setItem(0, source);
                    player.getInventory().setItem(1, new ItemStack(Items.BOOK, 3));
                });
            });
        }
        else if (ticks == 80)
        {
            open(client);
        }
        else if (ticks == 100)
        {
            require(client.screen instanceof ScrapingScreen,
                    "Actual interaction did not open the Scraping Table screen");
            require(client.screen.children().stream().noneMatch(child -> child instanceof EditBox),
                    "Scraping screen has a rename field");
            capture(client, "scraping-empty.png");
        }
        else if (ticks == 110)
        {
            click(client, 31, ClickType.QUICK_MOVE);
        }
        else if (ticks == 116)
        {
            click(client, 32, ClickType.QUICK_MOVE);
        }
        else if (ticks == 136)
        {
            var menu = menu(client);
            require(menu.cost() == 3 && menu.getSlot(2).getItem().is(Items.ENCHANTED_BOOK)
                    && menu.getSlot(3).getItem().is(Items.DIAMOND_PICKAXE) && client.player.experienceLevel == 20,
                    "Result previews/cost did not synchronize");
            capture(client, "scraping-ready.png");
            client.reloadResourcePacks().thenRun(() -> reloaded = true);
        }
        else if (ticks == 160)
        {
            require(reloaded, "Scraping texture reload did not finish");
            server.execute(() ->
            {
                server.getPlayerList().getPlayers()
                        .forEach(player -> player.giveExperienceLevels(2 - player.experienceLevel));
                xpTarget = 2;
            });
        }
        else if (ticks == 180)
        {
            if (xpTarget != 2 || client.player.experienceLevel != 2)
            {
                require(++xpWait < 160, "Low XP did not synchronize: client=" + client.player.experienceLevel
                        + " server=" + server.getPlayerList().getPlayers().getFirst().experienceLevel);
                ticks--;
                return;
            }
            xpWait = 0;
            require(client.player.experienceLevel == 2, "Low XP did not synchronize");
            capture(client, "scraping-insufficient.png");
            click(client, 2, ClickType.PICKUP);
        }
        else if (ticks == 195)
        {
            require(menu(client).getCarried().isEmpty() && menu(client).getSlot(0).hasItem(),
                    "Unaffordable extraction succeeded");
            server.execute(() ->
            {
                server.getPlayerList().getPlayers()
                        .forEach(player -> player.giveExperienceLevels(20 - player.experienceLevel));
                xpTarget = 20;
            });
        }
        else if (ticks == 215)
        {
            if (xpTarget != 20 || client.player.experienceLevel != 20)
            {
                require(++xpWait < 160, "Restored XP did not synchronize");
                ticks--;
                return;
            }
            xpWait = 0;
            click(client, 2, ClickType.PICKUP);
        }
        else if (ticks == 235)
        {
            var menu = menu(client);
            require(menu.paid() && menu.getCarried().is(Items.ENCHANTED_BOOK) && menu.getSlot(0).getItem().isEmpty()
                    && menu.getSlot(1).getItem().getCount() == 2 && menu.getSlot(3).hasItem()
                    && client.player.experienceLevel == 17, "First real output pickup was not atomic or paid once");
            capture(client, "scraping-paid.png");
            client.player.closeContainer();
        }
        else if (ticks == 265)
        {
            require(client.screen == null && count(client, Items.DIAMOND_PICKAXE) == 1
                    && count(client, Items.ENCHANTED_BOOK) == 1 && count(client, Items.BOOK) == 2
                    && client.player.experienceLevel == 17, "Closing lost or duplicated a paid output");
            capture(client, "scraping-table.png");
            open(client);
        }
        else if (ticks == 290)
        {
            var menu = menu(client);
            int tool = -1;
            int book = -1;
            for (int i = 4; i < 40; i++)
            {
                if (menu.getSlot(i).getItem().is(Items.DIAMOND_PICKAXE))
                {
                    tool = i;
                }
                if (menu.getSlot(i).getItem().is(Items.BOOK))
                {
                    book = i;
                }
            }
            require(tool >= 0 && book >= 0, "Returned inputs unavailable for repeated extraction");
            click(client, tool, ClickType.QUICK_MOVE);
            click(client, book, ClickType.QUICK_MOVE);
        }
        else if (ticks == 320)
        {
            require(menu(client).cost() == 2, "Second extraction does not target Mending");
            capture(client, "scraping-second.png");
            click(client, 3, ClickType.QUICK_MOVE);
        }
        else if (ticks == 345)
        {
            require(menu(client).paid() && client.player.experienceLevel == 15,
                    "Item-first shift-click did not pay once");
            click(client, 2, ClickType.QUICK_MOVE);
        }
        else if (ticks == 370)
        {
            require(menu(client).getSlot(2).getItem().isEmpty() && menu(client).getSlot(3).getItem().isEmpty(),
                    "Collected outputs remained claimable");
            client.player.closeContainer();
        }
        else if (ticks == 395)
        {
            require(client.player.experienceLevel == 15 && count(client, Items.DIAMOND_PICKAXE) == 1
                    && count(client, Items.ENCHANTED_BOOK) == 2 && count(client, Items.BOOK) == 1,
                    "Repeated extraction duplicated or lost items");
            var tool = client.player.getInventory().items.stream().filter(stack -> stack.is(Items.DIAMOND_PICKAXE))
                    .findFirst().orElseThrow();
            require(!ScrapingLogic.enchanted(tool) && tool.getDamageValue() == 123
                    && tool.getHoverName().getString().equals("Test Pick")
                    && tool.getOrDefault(DataComponents.REPAIR_COST, 0) == 19,
                    "Item metadata changed across two real extractions");
            System.out.println("Scraping Table connected-client smoke passed");
            client.stop();
        }
    }

    private static ScrapingMenu menu(Minecraft client)
    {
        require(client.player.containerMenu instanceof ScrapingMenu, "Scraping menu not open");
        return (ScrapingMenu) client.player.containerMenu;
    }

    private static void open(Minecraft client)
    {
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(POS), Direction.NORTH, POS, false));
    }

    private static void click(Minecraft client, int slot, ClickType type)
    {
        client.gameMode.handleInventoryMouseClick(menu(client).containerId, slot, 0, type, client.player);
    }

    private static int count(Minecraft client, Item item)
    {
        return client.player.getInventory().items.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount)
                .sum();
    }

    private static void capture(Minecraft client, String filename)
    {
        try
        {
            var path = client.gameDirectory.toPath().resolve("screenshots").resolve(filename);
            Files.createDirectories(path.getParent());
            try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget()))
            {
                image.writeToFile(path);
            }
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    private static void require(boolean passed, String message)
    {
        if (!passed)
        {
            throw new IllegalStateException(message);
        }
    }
}
