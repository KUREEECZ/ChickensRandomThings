package com.chicken.randomthings;

import com.chicken.randomthings.registry.ModBlocks;
import com.chicken.randomthings.registry.ModItems;
import com.chicken.randomthings.sign.MetalSignBlock;
import com.chicken.randomthings.sign.MetalSignBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Real sign placement/edit packets, both faces, applicators, reload and vanilla
 * editor/model integration.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class MetalSignClientSmoke
{

    private static final BlockPos POS = new BlockPos(0, 100, 2);
    private static int ticks;
    private static int reloadWait;
    private static int waxWait;
    private static volatile boolean reloaded;
    private static volatile String waxStatus = "pending server status";

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.metalSignSmoke"))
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
                for (int x = -5; x <= 5; x++)
                {
                    for (int z = -3; z <= 8; z++)
                    {
                        level.setBlock(new BlockPos(x, 99, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                        for (int y = 100; y <= 104; y++)
                        {
                            level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
                for (int x : new int[] { -2, 2 })
                {
                    var pos = new BlockPos(x, 100, 3);
                    level.setBlock(pos, ModBlocks.METAL_SIGN.get().defaultBlockState()
                            .setValue(StandingSignBlock.ROTATION, x < 0 ? 6 : 10), 3);
                    var sign = (MetalSignBlockEntity) level.getBlockEntity(pos);
                    sign.setText(sign.getFrontText().setMessage(1, Component.literal("Metal Sign")), true);
                }
                var wall = new BlockPos(0, 101, 6);
                level.setBlock(wall.south(), Blocks.STONE.defaultBlockState(), 3);
                level.setBlock(wall, ModBlocks.METAL_WALL_SIGN.get().defaultBlockState().setValue(WallSignBlock.FACING,
                        Direction.NORTH), 3);
                var sign = (MetalSignBlockEntity) level.getBlockEntity(wall);
                sign.setText(sign.getFrontText().setMessage(1, Component.literal("Wall mount")), true);
                server.getPlayerList().getPlayers().forEach(player ->
                {
                    player.setGameMode(GameType.SURVIVAL);
                    player.getInventory().clearContent();
                    player.getInventory().selected = 0;
                    player.teleportTo(level, .5, 100, -.5, 0, 15);
                    player.getInventory().setItem(0, new ItemStack(ModItems.METAL_SIGN_ITEM.get(), 2));
                    player.getInventory().setItem(1, new ItemStack(Items.BLUE_DYE));
                    player.getInventory().setItem(2, new ItemStack(Items.GLOW_INK_SAC));
                    player.getInventory().setItem(3, new ItemStack(Items.HONEYCOMB));
                });
            });
        }
        else if (ticks == 80)
        {
            var support = POS.below();
            client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(support).add(0, .5, 0), Direction.UP, support, false));
        }
        else if (ticks == 100)
        {
            require(client.screen instanceof SignEditScreen
                    && client.level.getBlockEntity(POS) instanceof MetalSignBlockEntity,
                    "Placement did not open the native editor for our registered sign entity");
            checkModels(client);
            type(client, "Welcome", "Metal Sign", "Two legs", "Front");
        }
        else if (ticks == 120)
        {
            assertEditorTextVisible(client);
            capture(client, "metal-sign-editor.png");
            client.screen.onClose();
        }
        else if (ticks == 145)
        {
            require(sign(client).getFrontText().getMessage(0, false).getString().equals("Welcome"),
                    "Front text did not synchronize");
            client.player.getInventory().selected = 8;
        }
        else if (ticks == 170)
        {
            capture(client, "metal-sign-front.png");
        }
        else if (ticks == 180)
        {
            use(client, 1, Direction.NORTH);
        }
        else if (ticks == 200)
        {
            require(sign(client).getFrontText().getColor() == DyeColor.BLUE, "Real dye click did not color the front");
            use(client, 2, Direction.NORTH);
        }
        else if (ticks == 220)
        {
            require(sign(client).getFrontText().hasGlowingText(), "Real glow-ink click did not apply");
            client.player.getInventory().selected = 8;
        }
        else if (ticks == 230)
        {
            capture(client, "metal-sign-glowing.png");
            server.execute(() -> server.getPlayerList().getPlayers()
                    .forEach(player -> player.teleportTo(server.overworld(), .5, 100, 4.5, 180, 15)));
        }
        else if (ticks == 260)
        {
            use(client, 8, Direction.SOUTH);
        }
        else if (ticks == 280)
        {
            require(client.screen instanceof SignEditScreen, "Back-face interaction did not open vanilla editing");
            type(client, "Back side", "Separate text", "Two legs", "Back");
        }
        else if (ticks == 300)
        {
            assertEditorTextVisible(client);
            capture(client, "metal-sign-back-editor.png");
            client.screen.onClose();
        }
        else if (ticks == 325)
        {
            require(sign(client).getBackText().getMessage(0, false).getString().equals("Back side")
                    && sign(client).getFrontText().getMessage(0, false).getString().equals("Welcome"),
                    "Back editing changed the wrong face");
            capture(client, "metal-sign-back.png");
            server.execute(() -> server.getPlayerList().getPlayers()
                    .forEach(player -> player.teleportTo(server.overworld(), .5, 100, -.5, 0, 15)));
            client.reloadResourcePacks().thenRun(() -> reloaded = true);
        }
        else if (ticks == 360)
        {
            if (!reloaded || client.player.getZ() > 0)
            {
                require(++reloadWait < 160, "Resource reload or return teleport did not finish");
                ticks--;
                return;
            }
            checkModels(client);
            use(client, 3, Direction.NORTH);
        }
        else if (ticks == 380)
        {
            if (!sign(client).isWaxed())
            {
                server.execute(() ->
                {
                    var serverSign = (MetalSignBlockEntity) server.overworld().getBlockEntity(POS);
                    var actor = server.getPlayerList().getPlayers().getFirst();
                    waxStatus = "server wax=" + (serverSign != null && serverSign.isWaxed()) + " hand="
                            + actor.getMainHandItem() + " selected=" + actor.getInventory().selected + " editor="
                            + (serverSign == null ? "missing sign" : serverSign.getPlayerWhoMayEdit()) + " pos="
                            + actor.position();
                });
                require(++waxWait < 160,
                        "Wax did not synchronize: " + waxStatus + " client hand=" + client.player.getMainHandItem());
                ticks--;
                return;
            }
            require(sign(client).isWaxed() && sign(client).getFrontText().hasGlowingText()
                    && sign(client).getFrontText().getColor() == DyeColor.BLUE, "Waxing/reload lost sign properties");
            use(client, 8, Direction.NORTH);
        }
        else if (ticks == 400)
        {
            require(client.screen == null, "Waxed sign still opened editing");
            capture(client, "metal-sign-finished.png");
            client.setScreen(new InventoryScreen(client.player));
        }
        else if (ticks == 415)
        {
            capture(client, "metal-sign-inventory.png");
        }
        else if (ticks == 430)
        {
            System.out.println("Metal Sign connected-client smoke passed");
            client.stop();
        }
    }

    private static void checkModels(Minecraft client)
    {
        var model = SignRenderer.createSignModel(client.getEntityModels(), MetalSignBlock.MATERIAL);
        var legs = new ArrayList<ModelPart.Cube>();
        model.stick.visit(new PoseStack(), (pose, path, index, cube) -> legs.add(cube));
        require(legs.size() == 2 && legs.get(0).minX == -10 && legs.get(1).minX == 8,
                "Metal model does not have two separated posts");
        var original = new ArrayList<ModelPart.Cube>();
        SignRenderer.createSignModel(client.getEntityModels(), WoodType.OAK).stick.visit(new PoseStack(),
                (pose, path, index, cube) -> original.add(cube));
        require(original.size() == 1, "Vanilla sign model was changed");
        require(Sheets.getSignMaterial(MetalSignBlock.MATERIAL).sprite().contents().name()
                .equals(ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, "entity/signs/metal")),
                "Sign texture was not stitched");
        var item = client.getItemRenderer().getModel(new ItemStack(ModItems.METAL_SIGN_ITEM.get()), client.level,
                client.player, 0);
        var quads = item.getQuads(null, null, RandomSource.create(0));
        require(quads.size() == 18 && quads.stream()
                .allMatch(quad -> quad.getSprite().contents().name().equals(
                        ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, "entity/signs/metal"))),
                "Inventory model did not bake all three textured cuboids");
    }

    private static MetalSignBlockEntity sign(Minecraft client)
    {
        return (MetalSignBlockEntity) client.level.getBlockEntity(POS);
    }

    private static void assertEditorTextVisible(Minecraft client)
    {
        // Check the actual framebuffer: saved strings alone cannot catch text hidden
        // behind the board.
        double scale = client.getWindow().getGuiScale();
        double textScale = SignEditScreen.MAGIC_TEXT_SCALE;
        int left = (int) ((client.screen.width / 2.0 - 43) * scale);
        int right = (int) ((client.screen.width / 2.0 + 43) * scale);
        try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget()))
        {
            for (int line = 0; line < 4; line++)
            {
                double top = (90 + (line * 10 - 20) * textScale) * scale;
                int blackPixels = 0;
                for (int y = (int) top; y < (int) (top + 9 * textScale * scale); y++)
                {
                    for (int x = left; x < right; x++)
                    {
                        if ((image.getPixelRGBA(x, y) & 0xFFFFFF) == 0)
                        {
                            blackPixels++;
                        }
                    }
                }
                require(blackPixels > 24 * scale * scale, "Editor line " + (line + 1)
                        + " is hidden by the preview board: " + blackPixels + " text pixels");
            }
        }
    }

    private static void type(Minecraft client, String... lines)
    {
        for (String line : lines)
        {
            for (char c : line.toCharArray())
            {
                client.screen.charTyped(c, 0);
            }
            client.screen.keyPressed(257, 0, 0);
        }
    }

    private static void use(Minecraft client, int slot, Direction side)
    {
        client.player.getInventory().selected = slot;
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(POS), side, POS, false));
    }

    private static void capture(Minecraft client, String name)
    {
        try
        {
            var path = client.gameDirectory.toPath().resolve("screenshots").resolve(name);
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
