package com.chicken.randomthings;

import com.chicken.randomthings.client.window.ColorCubeCapture;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

/**
 * Includes the actual shared cube capture and compositing pass; excluded from
 * release jars.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class ColorCubeBenchmark
{

    private static final int WARMUP = 32;
    private static final int SAMPLES = 96;
    private static int ticks;
    private static boolean ran;
    private static final Vec3 OBSERVER = new Vec3(0, 100, -.5);

    private ColorCubeBenchmark()
    {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.colorCubeBenchmark")
                || Boolean.getBoolean("chickensrandomthings.colorSmoke") || ran)
        {
            return;
        }
        var client = Minecraft.getInstance();
        if (client.level == null || client.player == null || ++ticks < 60)
        {
            return;
        }
        runAndStop(client);
    }

    static void runAndStop(Minecraft client)
    {
        ran = true;
        try
        {
            run(client);
        }
        catch (Exception exception)
        {
            throw new IllegalStateException("Color cube benchmark failed", exception);
        }
        finally
        {
            client.stop();
        }
    }

    private static ShaderInstance shader(Minecraft client, String name, boolean color) throws Exception
    {
        return new ShaderInstance(client.getResourceManager(),
                ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, name),
                color ? DefaultVertexFormat.POSITION_COLOR : DefaultVertexFormat.POSITION);
    }

    private record Scene(String name, int width, int height, int pitch, boolean small, boolean fast)
    {
    }

    private static void run(Minecraft client) throws Exception
    {
        if (!GL.getCapabilities().OpenGL33 && !GL.getCapabilities().GL_ARB_timer_query)
        {
            throw new IllegalStateException("GPU timestamps unavailable");
        }
        Path output = Path.of(System.getProperty("chickensrandomthings.colorBenchmarkOutput"));
        Files.createDirectories(output);
        var report = new LinkedHashMap<String, Object>();
        report.put("gpu", GL11.glGetString(GL11.GL_RENDERER));
        report.put("driver", GL11.glGetString(GL11.GL_VERSION));
        report.put("method",
                "GPU timestamps, alternating original gradient / stationary cube capture plus composite / spinning cube capture plus composite / Fancy ocean; fixed viewport, observer and rotation phase; isolated passes, not whole-game FPS");
        report.put("warmup_per_variant", WARMUP);
        report.put("samples_per_variant", SAMPLES);
        var cases = new ArrayList<Map<String, Object>>();
        try (var gradient = shader(client, "color_window", true);
                var stationary = shader(client, "color_window", true);
                var cubes = shader(client, "color_window", true);
                var ocean = shader(client, "ocean_window_fancy", false);
                var quad = new VertexBuffer(VertexBuffer.Usage.STATIC))
        {
            var vertices = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            vertices.addVertex(-1, -1, 0).setColor(-1);
            vertices.addVertex(1, -1, 0).setColor(-1);
            vertices.addVertex(1, 1, 0).setColor(-1);
            vertices.addVertex(-1, 1, 0).setColor(-1);
            quad.bind();
            quad.upload(vertices.buildOrThrow());
            for (var scene : List.of(new Scene("1080p_horizon", 1920, 1080, 5, false, false),
                    new Scene("1440p_horizon", 2560, 1440, 5, false, false),
                    new Scene("4k_horizon", 3840, 2160, 5, false, false),
                    new Scene("1080p_down", 1920, 1080, 85, false, false),
                    new Scene("256px_window", 1920, 1080, 5, true, false),
                    new Scene("1080p_fast", 1920, 1080, 5, false, true)))
            {
                cases.add(measure(client, output, scene, quad,
                        new ShaderInstance[] { gradient, stationary, cubes, ocean }));
            }
            checkParallax(client, output, quad, cubes);
        }
        finally
        {
            VertexBuffer.unbind();
            RenderSystem.disableScissor();
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            client.getMainRenderTarget().bindWrite(true);
        }
        report.put("cases", cases);
        report.put("cube_visibility_parallax_rotation_and_loop", "passed");
        Files.writeString(output.resolve("results.json"),
                new GsonBuilder().setPrettyPrinting().create().toJson(report) + "\n");
        System.out.println("Color cube GPU benchmark passed: " + output.resolve("results.json"));
    }

    private static Matrix4f projection(Scene scene)
    {
        return new Matrix4f().perspective((float) Math.toRadians(70), (float) scene.width / scene.height, .05F, 1024);
    }

    private static Matrix4f view(Scene scene)
    {
        float pitch = (float) Math.toRadians(scene.pitch);
        return new Matrix4f().lookAt(new Vector3f(), new Vector3f(0, -(float) Math.sin(pitch), (float) Math.cos(pitch)),
                new Vector3f(0, 1, 0));
    }

    private static void configure(Minecraft client, Scene scene, ShaderInstance[] shaders)
    {
        Matrix4f inverse = projection(scene).mul(view(scene)).invert();
        var identity = new Matrix4f();
        for (int i = 0; i < shaders.length; i++)
        {
            var shader = shaders[i];
            shader.setDefaultUniforms(VertexFormat.Mode.QUADS, identity, identity, client.getWindow());
            shader.safeGetUniform("ColorInverseViewProjection").set(inverse);
            shader.safeGetUniform("ColorViewportSize").set((float) scene.width, (float) scene.height);
            shader.safeGetUniform("ColorCubesReady").set(i == 1 || i == 2 ? 1F : 0F);
            shader.safeGetUniform("OceanInverseViewProjection").set(inverse);
            shader.safeGetUniform("OceanViewportSize").set((float) scene.width, (float) scene.height);
            shader.safeGetUniform("OceanObserverXZ").set(0F, 0F);
            shader.safeGetUniform("OceanCameraOffset").set(0F, 0F, 0F);
            shader.safeGetUniform("GameTime").set(.125F);
        }
    }

    private static void draw(Scene scene, VertexBuffer quad, ShaderInstance shader, int variant, Vec3 observer)
    {
        RenderSystem.disableScissor();
        if (variant == 1 || variant == 2)
        {
            ColorCubeCapture.render(projection(scene), view(scene), observer, scene.width, scene.height, scene.fast,
                    variant == 2 ? 1.2F : 0F);
        }
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        if (scene.small)
        {
            RenderSystem.enableScissor(scene.width / 2 - 128, scene.height / 2 - 128, 256, 256);
        }
        if (variant < 3)
        {
            shader.setSampler("Sampler0", ColorCubeCapture.textureId());
        }
        quad.bind();
        shader.apply();
        quad.draw();
        shader.clear();
        RenderSystem.disableScissor();
    }

    private static Map<String, Object> measure(Minecraft client, Path output, Scene scene, VertexBuffer quad,
            ShaderInstance[] shaders) throws Exception
    {
        var target = new TextureTarget(scene.width, scene.height, false, Minecraft.ON_OSX);
        try
        {
            target.bindWrite(true);
            configure(client, scene, shaders);
            for (int sample = 0; sample < WARMUP; sample++)
            {
                for (int i = 0; i < 4; i++)
                {
                    draw(scene, quad, shaders[i], i, OBSERVER);
                }
            }
            GL11.glFinish();
            int[][] queries = new int[SAMPLES * 4][2];
            int[] variants = new int[queries.length];
            for (int sample = 0; sample < SAMPLES; sample++)
            {
                for (int order = 0; order < 4; order++)
                {
                    int n = sample * 4 + order;
                    int i = sample % 2 == 0 ? order : 3 - order;
                    variants[n] = i;
                    queries[n][0] = GL15.glGenQueries();
                    queries[n][1] = GL15.glGenQueries();
                    GL33.glQueryCounter(queries[n][0], GL33.GL_TIMESTAMP);
                    draw(scene, quad, shaders[i], i, OBSERVER);
                    GL33.glQueryCounter(queries[n][1], GL33.GL_TIMESTAMP);
                }
            }
            double[][] samples = new double[4][SAMPLES];
            int[] count = new int[4];
            for (int n = 0; n < queries.length; n++)
            {
                long begin = GL33.glGetQueryObjectui64(queries[n][0], GL15.GL_QUERY_RESULT);
                long end = GL33.glGetQueryObjectui64(queries[n][1], GL15.GL_QUERY_RESULT);
                samples[variants[n]][count[variants[n]]++] = (end - begin) / 1_000_000.0;
                GL15.glDeleteQueries(queries[n][0]);
                GL15.glDeleteQueries(queries[n][1]);
            }
            var result = new LinkedHashMap<String, Object>();
            result.put("scene", scene.name);
            result.put("width", scene.width);
            result.put("height", scene.height);
            result.put("window_pixels", scene.small ? 65536 : scene.width * scene.height);
            String[] names = { "gradient", "stationary_cubes_total", "spinning_cubes_total", "ocean_fancy" };
            for (int i = 0; i < 4; i++)
            {
                Arrays.sort(samples[i]);
                result.put(names[i] + "_median_ms", samples[i][SAMPLES / 2]);
                result.put(names[i] + "_p95_ms", samples[i][(int) (SAMPLES * .95)]);
            }
            result.put("added_cubes_median_ms", samples[2][SAMPLES / 2] - samples[0][SAMPLES / 2]);
            result.put("rotation_delta_median_ms", samples[2][SAMPLES / 2] - samples[1][SAMPLES / 2]);
            System.out.println("Color cube benchmark: " + result);
            if (scene.name.equals("1080p_horizon"))
            {
                for (int i = 0; i < 3; i++)
                {
                    draw(scene, quad, shaders[i], i, OBSERVER);
                    try (var image = Screenshot.takeScreenshot(target))
                    {
                        image.writeToFile(output
                                .resolve(i == 0 ? "gradient.png" : i == 1 ? "cubes-stationary.png" : "cubes.png"));
                    }
                }
            }
            return result;
        }
        finally
        {
            target.destroyBuffers();
            client.getMainRenderTarget().bindWrite(true);
        }
    }

    private static void checkParallax(Minecraft client, Path output, VertexBuffer quad, ShaderInstance shader)
            throws Exception
    {
        var scene = new Scene("parallax", 640, 360, 0, false, false);
        var target = new TextureTarget(640, 360, false, Minecraft.ON_OSX);
        try
        {
            target.bindWrite(true);
            configure(client, scene, new ShaderInstance[] { shader, shader });
            draw(scene, quad, shader, 1, OBSERVER);
            try (var first = Screenshot.takeScreenshot(target))
            {
                // Explicit gradient baseline, using the same final color shader.
                shader.safeGetUniform("ColorCubesReady").set(0F);
                draw(scene, quad, shader, 0, OBSERVER);
                try (var flat = Screenshot.takeScreenshot(target))
                {
                    int visible = 0;
                    for (int y = 0; y < 360; y++)
                    {
                        for (int x = 0; x < 640; x++)
                        {
                            if (first.getPixelRGBA(x, y) != flat.getPixelRGBA(x, y))
                            {
                                visible++;
                            }
                        }
                    }
                    if (visible < 1000)
                    {
                        throw new IllegalStateException("Cube field is empty or invisible: " + visible);
                    }
                }
                shader.safeGetUniform("ColorCubesReady").set(1F);
                draw(scene, quad, shader, 1, OBSERVER.add(1.25, 0, 0));
                try (var moved = Screenshot.takeScreenshot(target))
                {
                    moved.writeToFile(output.resolve("cubes-moved.png"));
                    int changed = 0;
                    for (int y = 0; y < 360; y++)
                    {
                        for (int x = 0; x < 640; x++)
                        {
                            if (first.getPixelRGBA(x, y) != moved.getPixelRGBA(x, y))
                            {
                                changed++;
                            }
                        }
                    }
                    if (changed < 1000)
                    {
                        throw new IllegalStateException("Cube field did not produce movement parallax: " + changed);
                    }
                }
                draw(scene, quad, shader, 2, OBSERVER);
                try (var rotated = Screenshot.takeScreenshot(target))
                {
                    rotated.writeToFile(output.resolve("cubes-rotating.png"));
                    int changed = 0;
                    for (int y = 0; y < 360; y++)
                    {
                        for (int x = 0; x < 640; x++)
                        {
                            if (first.getPixelRGBA(x, y) != rotated.getPixelRGBA(x, y))
                            {
                                changed++;
                            }
                        }
                    }
                    if (changed < 1000)
                    {
                        throw new IllegalStateException(
                                "Cube rotation did not change the fixed-camera view: " + changed);
                    }
                }
                ColorCubeCapture.render(projection(scene), view(scene), OBSERVER, 640, 360, false,
                        (float) (Math.PI * 2));
                // Composite the full-cycle capture without replacing it.
                draw(scene, quad, shader, 0, OBSERVER);
                try (var looped = Screenshot.takeScreenshot(target))
                {
                    int changed = 0;
                    for (int y = 0; y < 360; y++)
                    {
                        for (int x = 0; x < 640; x++)
                        {
                            int a = first.getPixelRGBA(x, y);
                            int b = looped.getPixelRGBA(x, y);
                            int difference = Math.abs((a & 255) - (b & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255))
                                    + Math.abs((a >> 16 & 255) - (b >> 16 & 255));
                            if (difference > 3)
                            {
                                changed++;
                            }
                        }
                    }
                    if (changed > 500)
                    {
                        throw new IllegalStateException("Cube rotation jumps when its clock wraps: " + changed);
                    }
                }
            }
        }
        finally
        {
            target.destroyBuffers();
            client.getMainRenderTarget().bindWrite(true);
        }
    }
}
