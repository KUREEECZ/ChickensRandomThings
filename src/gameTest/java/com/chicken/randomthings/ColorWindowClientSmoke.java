package com.chicken.randomthings;

import com.chicken.randomthings.block.WindowBlock;
import com.chicken.randomthings.block.WindowBlockEntity;
import com.chicken.randomthings.client.window.ColorCubeCapture;
import com.chicken.randomthings.client.window.WindowRenderTypes;
import com.chicken.randomthings.registry.ModBlocks;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.Arrays;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Real client rendering, dye packets, mixed-color batching, casing isolation,
 * graphics modes and reload.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class ColorWindowClientSmoke
{

    private static final BlockPos ROOT = new BlockPos(0, 100, 8);
    private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
    private static Vec3 camera;
    private static int ticks;
    private static boolean reloaded;
    private static int[] casingPixels;

    private static BlockPos panel(int id)
    {
        return new BlockPos(-8 + id % 8 * 2, 102 - id / 8 * 2, 8);
    }

    private static WindowBlockEntity window(Minecraft client, BlockPos pos)
    {
        return (WindowBlockEntity) client.level.getBlockEntity(pos);
    }

    @SubscribeEvent
    public static void view(RenderLevelStageEvent event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.colorSmoke")
                || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL)
        {
            return;
        }
        VIEW_PROJECTION.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
        camera = event.getCamera().getPosition();
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.colorSmoke"))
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
            client.options.hideGui = true;
            client.options.pauseOnLostFocus = false;
            client.options.bobView().set(false);
            client.options.graphicsMode().set(GraphicsStatus.FANCY);
            client.levelRenderer.allChanged();
            server.execute(() ->
            {
                var level = server.overworld();
                level.setDayTime(6000);
                level.setWeatherParameters(6000, 0, false, false);
                level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                clear(level);
                for (DyeColor color : DyeColor.values())
                {
                    BlockPos base = panel(color.getId());
                    for (int x = 0; x < 2; x++)
                    {
                        for (int y = 0; y < 2; y++)
                        {
                            BlockPos pos = base.offset(x, y, 0);
                            level.setBlock(pos, ModBlocks.INVERTED_COLOR_BLOCK.get().defaultBlockState(), 3);
                            ((WindowBlockEntity) level.getBlockEntity(pos)).setColor(color);
                        }
                    }
                }
                server.getPlayerList().getPlayers().forEach(player ->
                {
                    player.setGameMode(GameType.CREATIVE);
                    player.getInventory().clearContent();
                    player.teleportTo(level, .0, 100, -.5, 0, -4);
                });
            });
        }
        else if (ticks == 100)
        {
            require(ColorCubeCapture.isReady(), "Visible windows did not capture their cube field");
            for (DyeColor color : DyeColor.values())
            {
                require(window(client, panel(color.getId())).color() == color,
                        "Palette color failed to synchronize: " + color);
            }
            capture(client, "color-palette.png", true);
            server.execute(() -> server.getPlayerList().getPlayers().forEach(player ->
            {
                player.teleportTo(player.serverLevel(), .5, 100, 4.5, 0, 12);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RED_DYE, 3));
                player.setGameMode(GameType.SURVIVAL);
            }));
        }
        else if (ticks == 130)
        {
            dye(client);
        }
        else if (ticks == 134)
        {
            require(window(client, ROOT).color() == DyeColor.RED
                    && window(client, ROOT.east()).color() == DyeColor.BROWN,
                    "Single dye click changed neighboring windows or failed to synchronize");
            dye(client);
        }
        else if (ticks == 138)
        {
            require(window(client, ROOT.east()).color() == DyeColor.RED
                    && window(client, ROOT.east(2)).color() == DyeColor.GREEN,
                    "Double dye click did not stop at face-sharing neighbors");
            dye(client);
        }
        else if (ticks == 154)
        {
            for (DyeColor color : DyeColor.values())
            {
                require(window(client, panel(color.getId())).color() == DyeColor.RED,
                        "Triple dye click missed a connected panel");
            }
            require(client.player.getMainHandItem().getCount() == 3, "Dye was consumed");
            capture(client, "color-painted.png", false);
            server.execute(() ->
            {
                forEachWindow(server.overworld(), DyeColor.WHITE);
                server.getPlayerList().getPlayers()
                        .forEach(player -> player.teleportTo(player.serverLevel(), 0, 100, -.5, 0, -4));
            });
        }
        else if (ticks == 200)
        {
            capture(client, "color-white.png", false);
            server.execute(() ->
            {
                forEachWindow(server.overworld(), DyeColor.BLUE);
                server.getPlayerList().getPlayers()
                        .forEach(player -> player.teleportTo(player.serverLevel(), .5, 104, 4.5, 0, 50));
            });
        }
        else if (ticks == 240)
        {
            capture(client, "color-top.png", false);
            client.options.graphicsMode().set(GraphicsStatus.FAST);
            client.levelRenderer.allChanged();
        }
        else if (ticks == 270)
        {
            capture(client, "color-fast.png", false);
            client.options.graphicsMode().set(GraphicsStatus.FABULOUS);
            client.levelRenderer.allChanged();
            server.execute(() -> server.getPlayerList().getPlayers()
                    .forEach(player -> player.teleportTo(player.serverLevel(), -3, 100, 1, -24, -10)));
        }
        else if (ticks == 310)
        {
            capture(client, "color-angled-fabulous.png", false);
            client.reloadResourcePacks().thenRun(() -> reloaded = true);
        }
        else if (ticks == 390)
        {
            require(reloaded, "Color shader resource reload did not finish");
            capture(client, "color-reloaded.png", false);
            server.execute(() ->
            {
                var level = server.overworld();
                clear(level);
                for (int side : new int[] { -1, 1 })
                {
                    for (int x = 0; x < 2; x++)
                    {
                        for (int y = 0; y < 2; y++)
                        {
                            BlockPos pos = new BlockPos(side * 5 + x, 101 + y, 6);
                            if (side > 0)
                            {
                                level.setBlock(pos.south(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
                            }
                            var block = side < 0 ? ModBlocks.COLOR_BLOCK.get() : ModBlocks.INVERTED_COLOR_BLOCK.get();
                            level.setBlock(pos, block.defaultBlockState().setValue(WindowBlock.POWERED, side > 0), 3);
                            ((WindowBlockEntity) level.getBlockEntity(pos)).setColor(DyeColor.BLUE);
                        }
                    }
                }
                server.getPlayerList().getPlayers().forEach(player -> player.teleportTo(level, .5, 100, -.5, 0, -4));
            });
        }
        else if (ticks == 430)
        {
            capture(client, "color-casings.png", false);
            server.execute(() -> forEachWindow(server.overworld(), DyeColor.RED));
        }
        else if (ticks == 460)
        {
            require(window(client, new BlockPos(-5, 101, 6)).color() == DyeColor.RED
                    && window(client, new BlockPos(5, 101, 6)).color() == DyeColor.RED,
                    "Inactive colors did not synchronize");
            capture(client, "color-casings-dyed.png", false);
            System.out.println("Dimensions of Color connected-client smoke passed");
            if (Boolean.getBoolean("chickensrandomthings.colorCubeBenchmark"))
            {
                ColorCubeBenchmark.runAndStop(client);
            }
            else
            {
                client.stop();
            }
        }
    }

    private static void clear(ServerLevel level)
    {
        for (int x = -10; x <= 10; x++)
        {
            for (int z = -2; z <= 10; z++)
            {
                level.setBlock(new BlockPos(x, 99, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                for (int y = 100; y <= 107; y++)
                {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static void forEachWindow(ServerLevel level, DyeColor color)
    {
        for (int x = -10; x <= 10; x++)
        {
            for (int y = 100; y <= 107; y++)
            {
                for (int z = 6; z <= 8; z++)
                {
                    if (level.getBlockEntity(new BlockPos(x, y, z)) instanceof WindowBlockEntity entity)
                    {
                        entity.setColor(color);
                    }
                }
            }
        }
    }

    private static void dye(Minecraft client)
    {
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(.5, 100.5, 8), Direction.NORTH, ROOT, false));
    }

    private static int pixel(NativeImage image, Vec3 point)
    {
        require(camera != null, "Missing render projection");
        Vec3 relative = point.subtract(camera);
        var clip = VIEW_PROJECTION
                .transform(new Vector4f((float) relative.x, (float) relative.y, (float) relative.z, 1));
        int x = Math.round((clip.x / clip.w * .5F + .5F) * image.getWidth());
        int y = Math.round((.5F - clip.y / clip.w * .5F) * image.getHeight());
        require(clip.w > 0 && x > 0 && x < image.getWidth() && y > 0 && y < image.getHeight(),
                "Sample point outside image: " + point);
        return image.getPixelRGBA(x, y);
    }

    private static void capture(Minecraft client, String filename, boolean palette)
    {
        WindowRenderTypes.COLOR.setupRenderState();
        require(RenderSystem.getShader() != null
                && RenderSystem.getShader().getName().equals("chickensrandomthings:color_window"),
                "Color render type did not bind its shader");
        WindowRenderTypes.COLOR.clearRenderState();
        try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget()))
        {
            var path = client.gameDirectory.toPath().resolve("screenshots").resolve(filename);
            Files.createDirectories(path.getParent());
            image.writeToFile(path);
            if (palette)
            {
                for (DyeColor color : DyeColor.values())
                {
                    BlockPos base = panel(color.getId());
                    int actual = pixel(image, new Vec3(base.getX() + 1, base.getY() + 1, base.getZ()));
                    int expected = color.getTextureDiffuseColor();
                    for (int channel = 0; channel < 3; channel++)
                    {
                        int got = actual >> (channel * 8) & 255;
                        int wanted = expected >> ((2 - channel) * 8) & 255;
                        require(got >= wanted * .48 - 5 && got <= wanted + 12,
                                "Wrong rendered dye or mixed-color batching: " + color + " actual="
                                        + Integer.toHexString(actual));
                    }
                }
            }
            if (filename.startsWith("color-casings"))
            {
                int[] samples = { pixel(image, new Vec3(-4.5, 101.5, 6)), pixel(image, new Vec3(5.5, 101.5, 6)) };
                for (int x : new int[] { -5, 5 })
                {
                    require(client.level.getBlockState(new BlockPos(x, 101, 6)).getRenderShape() == RenderShape.MODEL,
                            "Casing test left a window active");
                }
                if (casingPixels == null)
                {
                    casingPixels = samples;
                }
                else
                {
                    require(Arrays.equals(samples, casingPixels), "Dyeing changed an inactive casing texture");
                }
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
