package com.chicken.randomthings;

import com.chicken.randomthings.client.compat.ShaderPackCompatibility;
import com.chicken.randomthings.client.window.ColorCubeCapture;
import com.chicken.randomthings.registry.ModBlocks;
import com.mojang.blaze3d.platform.GlStateManager;
import java.nio.file.Files;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

/**
 * Four window effects, real Iris toggles, solid occlusion and a resource
 * reload.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class ShaderPackClientSmoke
{
    private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
    private static int ticks;
    private static CompletableFuture<Void> reload;
    private static int reverseViewAt;
    private static final DepthSample[] DEPTH = new DepthSample[5];

    private record DepthSample(float actual, float expected)
    {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void view(RenderLevelStageEvent event)
    {
        if (Boolean.getBoolean("chickensrandomthings.shaderPackSmoke")
                && event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL)
        {
            VIEW_PROJECTION.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
            // Read while this frame's world depth is still present. The next client
            // tick may run after Minecraft has cleared depth for the following frame.
            var client = Minecraft.getInstance();
            for (int panel = 0; panel < 4; panel++)
            {
                DEPTH[panel] = readDepth(client, -6.5 + panel * 5, 101.5, 4);
            }
            DEPTH[4] = readDepth(client, -1.5, 101.5, 9);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) throws Exception
    {
        if (!Boolean.getBoolean("chickensrandomthings.shaderPackSmoke"))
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
            require(ShaderPackCompatibility.isShaderPackActive(), "Test shader pack did not load");
            client.options.hideGui = true;
            client.options.pauseOnLostFocus = false;
            client.setScreen(null);
            server.execute(() ->
            {
                var level = server.overworld();
                level.setDayTime(6000);
                level.setWeatherParameters(12000, 0, false, false);
                for (int x = -12; x <= 14; x++)
                {
                    for (int z = -12; z <= 22; z++)
                    {
                        level.setBlock(new BlockPos(x, 99, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                        for (int y = 100; y <= 105; y++)
                        {
                            level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
                var windows = new Block[] { ModBlocks.INVERTED_SKY_BLOCK.get(), ModBlocks.INVERTED_VOID_BLOCK.get(),
                        ModBlocks.INVERTED_OCEAN_BLOCK.get(), ModBlocks.INVERTED_COLOR_BLOCK.get() };
                for (int panel = 0; panel < windows.length; panel++)
                {
                    for (int x = -8 + panel * 5; x < -5 + panel * 5; x++)
                    {
                        for (int y = 100; y <= 102; y++)
                        {
                            level.setBlock(new BlockPos(x, y, 4), windows[panel].defaultBlockState(), 3);
                            level.setBlock(new BlockPos(x, y, 6), Blocks.MAGENTA_CONCRETE.defaultBlockState(), 3);
                        }
                    }
                }
                // A dark void window in front of an ocean window. Looking from the
                // other side must reverse which effect is visible, independently of
                // block-entity iteration order and shader-buffer batching.
                for (int x = -3; x <= -1; x++)
                {
                    for (int y = 100; y <= 102; y++)
                    {
                        level.setBlock(new BlockPos(x, y, 6), Blocks.AIR.defaultBlockState(), 3);
                        level.setBlock(new BlockPos(x, y, 8), ModBlocks.INVERTED_OCEAN_BLOCK.get().defaultBlockState(),
                                3);
                    }
                }
                server.getPlayerList().getPlayers().forEach(player ->
                {
                    player.setGameMode(GameType.CREATIVE);
                    player.removeAllEffects();
                    player.teleportTo(level, 1, 100, -10, 0, 0);
                });
            });
        }
        else if (ticks == 180)
        {
            capture(client, "shader-windows-iris.png", false);
        }
        else if (ticks == 200)
        {
            server.execute(() ->
            {
                for (int x = 2; x <= 4; x++)
                {
                    for (int y = 100; y <= 102; y++)
                    {
                        server.overworld().setBlock(new BlockPos(x, y, 2), Blocks.LIME_CONCRETE.defaultBlockState(), 3);
                    }
                }
            });
        }
        else if (ticks == 240)
        {
            capture(client, "shader-windows-occluded.png", true);
        }
        else if (ticks == 260)
        {
            server.execute(() ->
            {
                for (int x = 2; x <= 4; x++)
                {
                    for (int y = 100; y <= 102; y++)
                    {
                        server.overworld().setBlock(new BlockPos(x, y, 2), Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            });
        }
        else if (ticks == 280)
        {
            require(client.level.getBlockState(new BlockPos(3, 101, 2)).isAir(),
                    "Occluder removal did not synchronize");
            shaders(false);
        }
        else if (ticks == 320)
        {
            require(!ShaderPackCompatibility.isShaderPackActive(), "Iris shaders did not disable");
            capture(client, "shader-windows-vanilla.png", false);
            shaders(true);
        }
        else if (ticks == 400)
        {
            require(ShaderPackCompatibility.isShaderPackActive(), "Iris shaders did not re-enable");
            capture(client, "shader-windows-reenabled.png", false);
            reload = client.reloadResourcePacks();
        }
        else if (ticks > 440 && reload != null && reload.isDone() && client.getOverlay() == null)
        {
            reload.join();
            if (reverseViewAt == 0)
            {
                capture(client, "shader-windows-reloaded.png", false);
                reverseViewAt = ticks + 40;
                server.execute(() -> server.getPlayerList().getPlayers()
                        .forEach(player -> player.teleportTo(server.overworld(), 1, 100, 20, 180, 0)));
            }
            else if (ticks >= reverseViewAt)
            {
                try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget()))
                {
                    image.writeToFile(
                            client.gameDirectory.toPath().resolve("screenshots/shader-windows-stacked-reverse.png"));
                    verifyDepth(4);
                }
                System.out.println("Iris shader-window connected-client smoke passed");
                client.stop();
            }
        }
    }

    private static void shaders(boolean enabled) throws Exception
    {
        Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
        Object config = api.getMethod("getConfig").invoke(api.getMethod("getInstance").invoke(null));
        Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig").getMethod("setShadersEnabledAndApply", boolean.class)
                .invoke(config, enabled);
    }

    private static void capture(Minecraft client, String filename, boolean occluded) throws Exception
    {
        try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget()))
        {
            var path = client.gameDirectory.toPath().resolve("screenshots").resolve(filename);
            Files.createDirectories(path.getParent());
            image.writeToFile(path);
            var camera = client.gameRenderer.getMainCamera().getPosition();
            for (int panel = 0; panel < 4; panel++)
            {
                var clip = VIEW_PROJECTION.transform(new Vector4f((float) (-6.5 + panel * 5 - camera.x),
                        (float) (101.5 - camera.y), (float) (4.5 - camera.z), 1));
                int px = Math.round((clip.x / clip.w * .5F + .5F) * image.getWidth());
                int py = Math.round((.5F - clip.y / clip.w * .5F) * image.getHeight());
                double red = 0;
                double green = 0;
                double blue = 0;
                for (int x = px - 8; x <= px + 8; x++)
                {
                    for (int y = py - 8; y <= py + 8; y++)
                    {
                        int color = image.getPixelRGBA(x, y);
                        red += color & 255;
                        green += color >> 8 & 255;
                        blue += color >> 16 & 255;
                    }
                }
                System.out.printf("%s panel %d: RGB %.1f %.1f %.1f%n", filename, panel, red / 289, green / 289,
                        blue / 289);
                require(green > red * .7 && red + green + blue > 1000,
                        "Window is missing/black: " + panel + " in " + filename);
                if (occluded && panel == 2)
                {
                    require(green > (red + blue) * .7, "Ocean window rendered through an opaque block");
                }
                else if (panel == 2)
                {
                    require(blue > green, "Ocean did not return after removing the occluder");
                }
                if (panel == 1)
                {
                    require(red + green + blue < 255 * 289, "Ocean rendered through the nearer void window");
                }
                if (!occluded || panel != 2)
                {
                    verifyDepth(panel);
                }
            }
        }
        verifyCubes();
    }

    private static void verifyCubes()
    {
        require(ColorCubeCapture.isReady(), "Color cubes were not captured");
        int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GlStateManager._bindTexture(ColorCubeCapture.textureId());
        int width = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int height = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        var pixels = MemoryUtil.memAllocFloat(width * height * 4);
        try
        {
            GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_FLOAT, pixels);
            int visible = 0;
            for (int i = 3; i < pixels.capacity(); i += 4)
            {
                if (pixels.get(i) > .005F)
                {
                    visible++;
                }
            }
            require(visible > 100, "Iris suppressed the color-cube offscreen shader");
        }
        finally
        {
            MemoryUtil.memFree(pixels);
            GlStateManager._bindTexture(previous);
        }
    }

    private static void verifyDepth(int index)
    {
        var sample = DEPTH[index];
        require(sample != null, "Window depth sample is outside the viewport");
        require(Math.abs(sample.actual - sample.expected) < .00001F,
                "Window did not occlude objects behind it: expected depth " + sample.expected + ", got "
                        + sample.actual);
    }

    private static DepthSample readDepth(Minecraft client, double x, double y, double z)
    {
        var target = client.getMainRenderTarget();
        var camera = client.gameRenderer.getMainCamera().getPosition();
        var clip = VIEW_PROJECTION
                .transform(new Vector4f((float) (x - camera.x), (float) (y - camera.y), (float) (z - camera.z), 1));
        int px = Math.round((clip.x / clip.w * .5F + .5F) * target.viewWidth);
        int py = Math.round((clip.y / clip.w * .5F + .5F) * target.viewHeight);
        if (clip.w <= 0 || px < 0 || py < 0 || px >= target.viewWidth || py >= target.viewHeight)
        {
            return null;
        }
        float expected = clip.z / clip.w * .5F + .5F;
        int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        var depth = MemoryUtil.memAllocFloat(1);
        try
        {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target.frameBufferId);
            GL11.glReadPixels(px, py, 1, 1, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, depth);
            return new DepthSample(depth.get(0), expected);
        }
        finally
        {
            MemoryUtil.memFree(depth);
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
        }
    }

    private static void require(boolean valid, String message)
    {
        if (!valid)
        {
            throw new IllegalStateException(message);
        }
    }
}
