package com.chicken.randomthings;

import com.chicken.randomthings.block.WindowBlock;
import com.chicken.randomthings.client.window.SkyCapture;
import com.chicken.randomthings.client.window.WindowRenderTypes;
import com.chicken.randomthings.registry.ModBlocks;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.Arrays;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Opt-in graphical smoke scene: gradlew runClient -PwindowSmoke. Never active
 * in normal dev runs.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class WindowClientSmoke
{

    private static int ticks;
    private static boolean started;
    private static int[] oceanPixels;
    private static Vector2f[] expectedHorizon;
    private static boolean oceanBobWasActive;

    @SubscribeEvent
    public static void recordOceanHorizon(RenderLevelStageEvent event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.oceanSmoke")
                || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL)
        {
            return;
        }
        var target = Minecraft.getInstance().getMainRenderTarget();
        Matrix4f viewProjection = new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
        Vector3f heading = new Vector3f(event.getCamera().getLookVector());
        heading.y = 0;
        heading.normalize();
        expectedHorizon = new Vector2f[3];
        for (int i = 0; i < expectedHorizon.length; i++)
        {
            Vector3f direction = new Vector3f(heading).rotateY((i - 1) * (float) Math.toRadians(15));
            // Project a direction at infinity; translation must not change the ocean's
            // horizon.
            Vector4f clip = viewProjection.transform(new Vector4f(direction, 0));
            expectedHorizon[i] = new Vector2f((clip.x / clip.w * 0.5F + 0.5F) * target.viewWidth,
                    (0.5F - clip.y / clip.w * 0.5F) * target.viewHeight);
        }
    }

    private WindowClientSmoke()
    {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.windowSmoke"))
        {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        MinecraftServer server = client.getSingleplayerServer();
        if (client.level == null || client.player == null || server == null)
        {
            return;
        }
        if (!started)
        {
            started = true;
            client.options.hideGui = true;
            client.options.pauseOnLostFocus = false;
            if (Boolean.getBoolean("chickensrandomthings.oceanSmoke"))
            {
                client.options.graphicsMode().set(GraphicsStatus.FAST);
                client.levelRenderer.allChanged();
            }
            if (Boolean.getBoolean("chickensrandomthings.cloudSmoke"))
            {
                client.options.graphicsMode().set(GraphicsStatus.FANCY);
                client.levelRenderer.allChanged();
                client.options.cloudStatus().set(CloudStatus.FANCY);
                client.options.renderDistance().set(12);
            }
            server.execute(() ->
            {
                if (Boolean.getBoolean("chickensrandomthings.oceanSmoke"))
                {
                    setUpOceanScene(server);
                }
                else
                {
                    setUpScene(server);
                }
            });
        }
        ticks++;
        if (Boolean.getBoolean("chickensrandomthings.oceanSmoke"))
        {
            tickOcean(client, server);
            return;
        }
        if (Boolean.getBoolean("chickensrandomthings.cloudSmoke"))
        {
            tickClouds(client);
            return;
        }
        if (ticks == 160)
        {
            capture(client, "windows-day.png");
            server.execute(() ->
            {
                server.overworld().setDayTime(18000);
                setPower(server.overworld(), false);
            });
        }
        else if (ticks == 240)
        {
            capture(client, "windows-night-switched.png");
            client.reloadResourcePacks();
        }
        else if (ticks == 360)
        {
            capture(client, "windows-reloaded.png");
        }
        else if (ticks == 400)
        {
            client.stop();
        }
    }

    private static void tickOcean(Minecraft client, MinecraftServer server)
    {
        if (ticks >= 820 && ticks <= 900 && client.player.bob > 0.01F)
        {
            oceanBobWasActive = true;
        }
        if (ticks == 160)
        {
            capture(client, "ocean-panorama.png");
        }
        else if (ticks == 220)
        {
            capture(client, "ocean-moving.png");
        }
        else if (ticks == 240)
        {
            server.execute(() -> positionOceanCamera(server, 0.5));
        }
        else if (ticks == 320)
        {
            capture(client, "ocean-wall.png");
            server.execute(() -> setOceanPower(server.overworld(), false));
        }
        else if (ticks == 400)
        {
            capture(client, "ocean-casings.png");
            server.execute(() -> setOceanPower(server.overworld(), true));
            client.options.graphicsMode().set(GraphicsStatus.FANCY);
            client.levelRenderer.allChanged();
            client.reloadResourcePacks();
        }
        else if (ticks == 520)
        {
            capture(client, "ocean-reloaded.png");
            client.options.graphicsMode().set(GraphicsStatus.FABULOUS);
            client.levelRenderer.allChanged();
        }
        else if (ticks == 640)
        {
            if (!Minecraft.useShaderTransparency())
            {
                throw new IllegalStateException("Ocean smoke test failed to enable Fabulous graphics");
            }
            capture(client, "ocean-fabulous.png");
        }
        else if (ticks == 660)
        {
            server.execute(() -> positionOceanCamera(server, -8.0, 102.2, 4.0, -45));
        }
        else if (ticks == 720)
        {
            capture(client, "ocean-oblique-left.png");
            server.execute(() -> positionOceanCamera(server, 8.0, 102.2, 4.0, 45));
        }
        else if (ticks == 800)
        {
            capture(client, "ocean-oblique-right.png");
            client.options.bobView().set(true);
            server.execute(() ->
            {
                positionOceanCamera(server, -2.0, 100.0, 8.0, 0);
                for (ServerPlayer player : server.getPlayerList().getPlayers())
                {
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                }
            });
        }
        else if (ticks == 820)
        {
            client.options.keyRight.setDown(true);
        }
        else if (ticks == 840)
        {
            capture(client, "ocean-bob-right.png");
            client.options.keyRight.setDown(false);
            client.options.keyLeft.setDown(true);
        }
        else if (ticks == 860)
        {
            capture(client, "ocean-bob-left-a.png");
        }
        else if (ticks == 880)
        {
            capture(client, "ocean-bob-left-b.png");
            client.options.keyLeft.setDown(false);
            client.options.keyRight.setDown(true);
        }
        else if (ticks == 900)
        {
            capture(client, "ocean-bob-return.png");
            client.options.keyRight.setDown(false);
        }
        else if (ticks == 940)
        {
            capture(client, "ocean-standing.png");
            if (!oceanBobWasActive)
            {
                throw new IllegalStateException("Ocean movement test did not exercise walking with head bob");
            }
        }
        else if (ticks == 960)
        {
            server.execute(() ->
            {
                setUpOceanFloor(server.overworld());
                positionOceanCamera(server, 0.0, 100.0, 6.0, 0, 65);
            });
        }
        else if (ticks == 1040)
        {
            capture(client, "ocean-top-standing.png");
        }
        else if (ticks == 1060)
        {
            server.execute(() -> positionOceanCamera(server, 0.35, 100.0, 6.0, 0, 65));
        }
        else if (ticks == 1100)
        {
            capture(client, "ocean-top-shifted.png");
        }
        else if (ticks == 1120)
        {
            server.execute(() -> positionOceanCamera(server, 0.35, 100.0, 6.0, 0, 85));
        }
        else if (ticks == 1180)
        {
            capture(client, "ocean-top-down.png");
        }
        else if (ticks == 1200)
        {
            client.options.graphicsMode().set(GraphicsStatus.FAST);
            client.levelRenderer.allChanged();
            server.execute(() -> positionOceanCamera(server, 0.5));
        }
        else if (ticks == 1280)
        {
            capture(client, "ocean-fast-return.png");
            client.options.graphicsMode().set(GraphicsStatus.FANCY);
            client.levelRenderer.allChanged();
        }
        else if (ticks == 1360)
        {
            capture(client, "ocean-fancy-return.png");
            client.options.graphicsMode().set(GraphicsStatus.FAST);
            client.levelRenderer.allChanged();
            client.reloadResourcePacks();
        }
        else if (ticks == 1480)
        {
            capture(client, "ocean-fast-reloaded.png");
        }
        else if (ticks == 1500)
        {
            client.stop();
        }
    }

    private static void setUpOceanScene(MinecraftServer server)
    {
        ServerLevel level = server.overworld();
        level.setDayTime(6000);
        level.setWeatherParameters(6000, 0, false, false);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        for (int x = -10; x <= 10; x++)
        {
            for (int y = 99; y <= 107; y++)
            {
                level.setBlock(new BlockPos(x, y, 12), Blocks.WHITE_CONCRETE.defaultBlockState(), 3);
            }
            for (int z = -2; z <= 13; z++)
            {
                level.setBlock(new BlockPos(x, 99, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
            }
        }
        for (int x = -9; x <= 9; x++)
        {
            for (int y = 100; y <= 106; y++)
            {
                WindowBlock block = x < 0 ? ModBlocks.OCEAN_BLOCK.get() : ModBlocks.INVERTED_OCEAN_BLOCK.get();
                level.setBlock(new BlockPos(x, y, 12), block.defaultBlockState(), 3);
            }
        }
        setOceanPower(level, true);
        positionOceanCamera(server, 9.0);
    }

    private static void setOceanPower(ServerLevel level, boolean active)
    {
        for (int x = -9; x <= 9; x++)
        {
            for (int y = 100; y <= 106; y++)
            {
                boolean powered = (x < 0) == active;
                level.setBlock(new BlockPos(x, y, 13),
                        (powered ? Blocks.REDSTONE_BLOCK : Blocks.STONE).defaultBlockState(), 3);
            }
        }
    }

    private static void setUpOceanFloor(ServerLevel level)
    {
        for (int x = -8; x <= 8; x++)
        {
            for (int z = -1; z <= 11; z++)
            {
                level.setBlock(new BlockPos(x, 99, z), ModBlocks.OCEAN_BLOCK.get().defaultBlockState(), 3);
                level.setBlock(new BlockPos(x, 98, z), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
            }
        }
    }

    private static void positionOceanCamera(MinecraftServer server, double z)
    {
        positionOceanCamera(server, 0.0, 102.2, z, 0);
    }

    private static void positionOceanCamera(MinecraftServer server, double x, double y, double z, float yaw)
    {
        positionOceanCamera(server, x, y, z, yaw, 5);
    }

    private static void positionOceanCamera(MinecraftServer server, double x, double y, double z, float yaw,
            float pitch)
    {
        for (ServerPlayer player : server.getPlayerList().getPlayers())
        {
            player.setGameMode(GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(server.overworld(), x, y, z, yaw, pitch);
        }
    }

    private static void tickClouds(Minecraft client)
    {
        if (ticks == 160)
        {
            capture(client, "clouds-fancy.png");
            client.options.cloudStatus().set(CloudStatus.OFF);
        }
        else if (ticks == 240)
        {
            capture(client, "clouds-off.png");
            client.options.cloudStatus().set(CloudStatus.FAST);
        }
        else if (ticks == 320)
        {
            capture(client, "clouds-fast.png");
            client.options.graphicsMode().set(GraphicsStatus.FABULOUS);
            client.levelRenderer.allChanged();
            client.options.cloudStatus().set(CloudStatus.FANCY);
        }
        else if (ticks == 400)
        {
            if (!Minecraft.useShaderTransparency())
            {
                throw new IllegalStateException("Cloud smoke test failed to enable Fabulous graphics");
            }
            capture(client, "clouds-fabulous.png");
            client.reloadResourcePacks();
        }
        else if (ticks == 520)
        {
            capture(client, "clouds-reloaded.png");
        }
        else if (ticks == 560)
        {
            client.stop();
        }
    }

    private static int sceneY()
    {
        // Put cloud tests just below the cloud layer so clouds cross the vertical
        // windows.
        return Boolean.getBoolean("chickensrandomthings.cloudSmoke") ? 180 : 100;
    }

    private static void setUpScene(MinecraftServer server)
    {
        ServerLevel level = server.overworld();
        level.setDayTime(6000);
        level.setWeatherParameters(6000, 0, false, false);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        // A wall hides terrain. Sky windows must still show the sky through this solid
        // structure.
        for (int x = -9; x <= 9; x++)
        {
            for (int y = sceneY() - 1; y <= sceneY() + 5; y++)
            {
                level.setBlock(new BlockPos(x, y, 12), Blocks.WHITE_CONCRETE.defaultBlockState(), 3);
            }
            for (int z = -2; z <= 13; z++)
            {
                level.setBlock(new BlockPos(x, sceneY() - 1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
            }
        }
        WindowBlock[] variants = { ModBlocks.SKY_BLOCK.get(), ModBlocks.INVERTED_SKY_BLOCK.get(),
                ModBlocks.VOID_BLOCK.get(), ModBlocks.INVERTED_VOID_BLOCK.get() };
        if (Boolean.getBoolean("chickensrandomthings.cloudSmoke"))
        {
            Arrays.fill(variants, ModBlocks.SKY_BLOCK.get());
        }
        for (int panel = 0; panel < variants.length; panel++)
        {
            for (int x = -8 + panel * 4; x < -5 + panel * 4; x++)
            {
                for (int y = sceneY(); y <= sceneY() + 3; y++)
                {
                    level.setBlock(new BlockPos(x, y, 12), variants[panel].defaultBlockState(), 3);
                }
            }
        }
        setPower(level, true);
        for (ServerPlayer player : server.getPlayerList().getPlayers())
        {
            player.setGameMode(GameType.CREATIVE);
            player.teleportTo(level, 0.0, sceneY(), 0.5, 0, -4);
        }
    }

    private static void setPower(ServerLevel level, boolean powered)
    {
        for (int x = -8; x <= 6; x++)
        {
            for (int y = sceneY(); y <= sceneY() + 3; y++)
            {
                level.setBlock(new BlockPos(x, y, 13),
                        (powered ? Blocks.REDSTONE_BLOCK : Blocks.STONE).defaultBlockState(), 3);
            }
        }
    }

    private static void capture(Minecraft client, String filename)
    {
        if (!Boolean.getBoolean("chickensrandomthings.oceanSmoke") && !SkyCapture.isReady())
        {
            throw new IllegalStateException("Visible sky windows failed to capture the sky");
        }
        try
        {
            var path = client.gameDirectory.toPath().resolve("screenshots").resolve(filename);
            Files.createDirectories(path.getParent());
            try (var screenshot = Screenshot.takeScreenshot(client.getMainRenderTarget()))
            {
                screenshot.writeToFile(path);
                if (Boolean.getBoolean("chickensrandomthings.oceanSmoke"))
                {
                    verifyOceanShader(client);
                }
                if (Boolean.getBoolean("chickensrandomthings.oceanSmoke") && !filename.equals("ocean-casings.png")
                        && !filename.startsWith("ocean-top-"))
                {
                    verifyOceanHorizon(screenshot, filename);
                }
                if (filename.equals("ocean-panorama.png") || filename.equals("ocean-moving.png"))
                {
                    int[] samples = new int[128];
                    for (int i = 0; i < samples.length; i++)
                    {
                        int x = screenshot.getWidth() * (2 + i % 16) / 20;
                        int y = screenshot.getHeight() * (12 + i / 16) / 22;
                        samples[i] = screenshot.getPixelRGBA(x, y);
                    }
                    if (filename.equals("ocean-panorama.png"))
                    {
                        oceanPixels = samples;
                    }
                    else
                    {
                        int changed = 0;
                        for (int i = 0; i < samples.length; i++)
                        {
                            if (samples[i] != oceanPixels[i])
                            {
                                changed++;
                            }
                        }
                        if (changed < samples.length / 4)
                        {
                            throw new IllegalStateException("Ocean wave animation did not change the rendered water");
                        }
                    }
                }
            }
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    private static void verifyOceanShader(Minecraft client)
    {
        // Inspect the shader bound by the real render type, including after live option
        // changes
        // and resource reloads. This also catches a registered variant that is never
        // selected.
        WindowRenderTypes.OCEAN.setupRenderState();
        try
        {
            String expected = ChickensRandomThings.MOD_ID + ":ocean_window"
                    + (client.options.graphicsMode().get() == GraphicsStatus.FAST ? "" : "_fancy");
            var shader = RenderSystem.getShader();
            if (shader == null || !expected.equals(shader.getName()))
            {
                throw new IllegalStateException("Wrong ocean shader for " + client.options.graphicsMode().get()
                        + ": expected " + expected + ", got " + (shader == null ? "null" : shader.getName()));
            }
        }
        finally
        {
            WindowRenderTypes.OCEAN.clearRenderState();
        }
    }

    private static void verifyOceanHorizon(NativeImage image, String filename)
    {
        if (expectedHorizon == null)
        {
            throw new IllegalStateException("No camera projection was recorded for " + filename);
        }
        for (Vector2f expected : expectedHorizon)
        {
            int x = Math.round(expected.x);
            int expectedY = Math.round(expected.y);
            if (x < 2 || x >= image.getWidth() - 2 || expectedY < 16 || expectedY >= image.getHeight() - 16)
            {
                throw new IllegalStateException("Ocean horizon test point is outside the viewport: " + filename);
            }
            int bestY = expectedY;
            int strongestEdge = 0;
            for (int y = expectedY - 12; y <= expectedY + 12; y++)
            {
                int above = image.getPixelRGBA(x, y - 1);
                int below = image.getPixelRGBA(x, y + 1);
                int edge = Math.abs((above & 255) - (below & 255)) + Math.abs((above >> 8 & 255) - (below >> 8 & 255))
                        + Math.abs((above >> 16 & 255) - (below >> 16 & 255));
                // The horizon is the first strong edge below the smooth sky. A nearby crest can
                // have more contrast than the horizon, so do not select the strongest water
                // edge.
                if (edge >= 50)
                {
                    strongestEdge = edge;
                    bestY = y;
                    break;
                }
            }
            if (strongestEdge < 50 || Math.abs(bestY - expected.y) > 3.0F)
            {
                throw new IllegalStateException("Ocean horizon does not match the camera in " + filename + " at x=" + x
                        + ": expected y=" + expected.y + ", rendered y=" + bestY + ", edge strength=" + strongestEdge);
            }
        }
    }
}
