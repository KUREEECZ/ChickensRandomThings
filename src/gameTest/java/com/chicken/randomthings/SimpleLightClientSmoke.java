package com.chicken.randomthings;

import com.chicken.randomthings.registry.ModBlocks;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Native block/item tinting and real night-time illumination, including reload
 * and light removal.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class SimpleLightClientSmoke
{

    private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
    private static final BlockPos ISOLATED = new BlockPos(0, 100, -12);
    private static Vec3 camera;
    private static int ticks;
    private static boolean reloaded;

    private static BlockPos panel(DyeColor color)
    {
        return new BlockPos(-8 + color.getId() % 8 * 2, 102 - color.getId() / 8 * 2, 8);
    }

    @SubscribeEvent
    public static void view(RenderLevelStageEvent event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.lightSmoke")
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
        if (!Boolean.getBoolean("chickensrandomthings.lightSmoke"))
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
            server.execute(() ->
            {
                var level = server.overworld();
                level.setDayTime(18000);
                level.setWeatherParameters(6000, 0, false, false);
                level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                for (int x = -12; x <= 12; x++)
                {
                    for (int z = -16; z <= 10; z++)
                    {
                        level.setBlock(new BlockPos(x, 99, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                        for (int y = 100; y <= 107; y++)
                        {
                            level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
                for (DyeColor color : DyeColor.values())
                {
                    for (int x = 0; x < 2; x++)
                    {
                        for (int y = 0; y < 2; y++)
                        {
                            level.setBlock(panel(color).offset(x, y, 0),
                                    ModBlocks.SIMPLE_LIGHTS.get(color).get().defaultBlockState(), 3);
                        }
                    }
                }
                server.getPlayerList().getPlayers().forEach(player ->
                {
                    player.setGameMode(GameType.SURVIVAL);
                    player.getInventory().clearContent();
                    for (DyeColor color : DyeColor.values())
                    {
                        player.getInventory().setItem(color.getId(),
                                new ItemStack(ModBlocks.SIMPLE_LIGHTS.get(color).get()));
                    }
                    player.teleportTo(level, 0, 100, -.5, 0, -4);
                });
            });
        }
        else if (ticks == 100)
        {
            verify(client);
            capture(client, "lights-palette.png", true);
            client.options.hideGui = false;
            client.setScreen(new InventoryScreen(client.player));
        }
        else if (ticks == 115)
        {
            capture(client, "lights-inventory.png", false);
            client.setScreen(null);
            client.options.hideGui = true;
            client.reloadResourcePacks().thenRun(() -> reloaded = true);
        }
        else if (ticks == 190)
        {
            require(reloaded, "Light resource reload did not finish");
            verify(client);
            capture(client, "lights-reloaded.png", true);
            server.execute(() ->
            {
                server.overworld().setBlock(ISOLATED,
                        ModBlocks.SIMPLE_LIGHTS.get(DyeColor.BLACK).get().defaultBlockState(), 3);
                server.getPlayerList().getPlayers()
                        .forEach(player -> player.teleportTo(player.serverLevel(), .5, 100, -15.5, 0, 12));
            });
        }
        else if (ticks == 240)
        {
            require(client.level.getBrightness(LightLayer.BLOCK, ISOLATED.north()) == 14,
                    "Black light did not illuminate adjacent air");
            capture(client, "lights-illuminated.png", false);
            server.execute(() -> server.overworld().setBlock(ISOLATED, Blocks.AIR.defaultBlockState(), 3));
        }
        else if (ticks == 280)
        {
            require(client.level.getBrightness(LightLayer.BLOCK, ISOLATED.north()) == 0,
                    "Removed light left stale client lighting");
            capture(client, "lights-removed.png", false);
            System.out.println("Simple lights connected-client smoke passed");
            client.stop();
        }
    }

    private static void verify(Minecraft client)
    {
        for (DyeColor color : DyeColor.values())
        {
            var block = ModBlocks.SIMPLE_LIGHTS.get(color).get();
            var state = client.level.getBlockState(panel(color));
            int expected = color.getTextureDiffuseColor();
            require(state.is(block) && state.getLightEmission(client.level, panel(color)) == 15,
                    "Light variant or emission mismatch: " + color);
            require(client.getBlockColors().getColor(state, client.level, panel(color), 0) == expected,
                    "Block tint missing: " + color);
            require(client.getItemColors().getColor(new ItemStack(block), 0) == expected,
                    "Item tint missing: " + color);
            var model = client.getBlockRenderer().getBlockModel(state);
            var faces = model.getQuads(state, Direction.NORTH, RandomSource.create());
            require(!faces.isEmpty() && faces.getFirst().isTinted() && faces.getFirst().getTintIndex() == 0,
                    "Light model is not tinted: " + color);
            require(model.getParticleIcon().contents().name().getPath().equals("block/light_block"),
                    "Supplied light texture was not baked");
            require(client.level.getBrightness(LightLayer.BLOCK, panel(color).north()) == 14,
                    "Palette light did not propagate");
        }
    }

    private static int pixel(NativeImage image, Vec3 point)
    {
        require(camera != null, "Missing light-view projection");
        Vec3 relative = point.subtract(camera);
        var clip = VIEW_PROJECTION
                .transform(new Vector4f((float) relative.x, (float) relative.y, (float) relative.z, 1));
        int x = Math.round((clip.x / clip.w * .5F + .5F) * image.getWidth());
        int y = Math.round((.5F - clip.y / clip.w * .5F) * image.getHeight());
        require(clip.w > 0 && x > 0 && x < image.getWidth() && y > 0 && y < image.getHeight(),
                "Light sample outside image");
        return image.getPixelRGBA(x, y);
    }

    private static void capture(Minecraft client, String filename, boolean palette)
    {
        try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget()))
        {
            var path = client.gameDirectory.toPath().resolve("screenshots").resolve(filename);
            Files.createDirectories(path.getParent());
            image.writeToFile(path);
            if (palette)
            {
                for (DyeColor color : DyeColor.values())
                {
                    var pos = panel(color);
                    int actual = pixel(image, new Vec3(pos.getX() + 1, pos.getY() + 1, pos.getZ()));
                    int expected = color.getTextureDiffuseColor();
                    for (int channel = 0; channel < 3; channel++)
                    {
                        int got = actual >> (channel * 8) & 255;
                        int wanted = expected >> ((2 - channel) * 8) & 255;
                        require(Math.abs(got - wanted) < 22, "Wrong night-time rendered light color: " + color
                                + " actual=" + Integer.toHexString(actual));
                    }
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
