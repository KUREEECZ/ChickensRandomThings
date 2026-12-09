package com.chicken.randomthings;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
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
 * Development-only, paired GPU timestamp benchmark. Never runs or ships in
 * normal play.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class OceanNoiseBenchmark
{

    private static final int WARMUP_PAIRS = 64;
    private static final int SAMPLE_PAIRS = 128;
    private static int ticks;
    private static boolean ran;

    private OceanNoiseBenchmark()
    {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.oceanNoiseBenchmark") || ran)
        {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null || ++ticks < 60)
        {
            return;
        }
        ran = true;
        try
        {
            run(client);
        }
        catch (Exception exception)
        {
            throw new IllegalStateException("Ocean noise benchmark failed", exception);
        }
        finally
        {
            client.stop();
        }
    }

    private static ResourceLocation id(String path)
    {
        return ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, path);
    }

    private static ShaderInstance variant(Minecraft client, String name) throws Exception
    {
        return new ShaderInstance(client.getResourceManager(), id(name), DefaultVertexFormat.POSITION);
    }

    private static void run(Minecraft client) throws Exception
    {
        if (!GL.getCapabilities().OpenGL33 && !GL.getCapabilities().GL_ARB_timer_query)
        {
            throw new IllegalStateException("GPU timestamp queries are unavailable");
        }
        Path output = Path.of(System.getProperty("chickensrandomthings.benchmarkOutput"));
        Files.createDirectories(output);
        var report = new LinkedHashMap<String, Object>();
        report.put("gpu", GL11.glGetString(GL11.GL_RENDERER));
        report.put("driver", GL11.glGetString(GL11.GL_VERSION));
        report.put("method",
                "Paired GPU timestamps around identical full ocean draws; fixed time, observer, camera and viewport; alternating AB/BA order");
        report.put("warmup_pairs_per_case", WARMUP_PAIRS);
        report.put("sample_pairs_per_case", SAMPLE_PAIRS);
        var results = new ArrayList<Map<String, Object>>();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.colorMask(true, true, true, true);
        try (ShaderInstance value = variant(client, "ocean_window");
                ShaderInstance simplex = variant(client, "ocean_window_fancy");
                VertexBuffer quad = new VertexBuffer(VertexBuffer.Usage.STATIC))
        {
            var vertices = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            vertices.addVertex(-1, -1, 0);
            vertices.addVertex(1, -1, 0);
            vertices.addVertex(1, 1, 0);
            vertices.addVertex(-1, 1, 0);
            quad.bind();
            quad.upload(vertices.buildOrThrow());
            for (Scene scene : List.of(new Scene("720p_horizon", 1280, 720, 5, false),
                    new Scene("1080p_horizon", 1920, 1080, 5, false),
                    new Scene("1080p_reflections", 1920, 1080, 35, false),
                    new Scene("1080p_down", 1920, 1080, 85, false), new Scene("1440p_down", 2560, 1440, 85, false),
                    new Scene("256px_window", 1920, 1080, 35, true)))
            {
                results.add(measure(client, output, quad, value, simplex, scene));
            }
            checkFlatSurface(client, quad);
            report.put("flat_surface_intersection_check", "passed: 262144 rays, height error <= 0.000005 metres");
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
        report.put("cases", results);
        Files.writeString(output.resolve("results.json"),
                new GsonBuilder().setPrettyPrinting().create().toJson(report) + "\n");
        System.out.println("Ocean noise GPU benchmark saved to " + output.resolve("results.json"));
    }

    private record Scene(String name, int width, int height, int pitch, boolean smallWindow)
    {
    }

    private static void checkFlatSurface(Minecraft client, VertexBuffer quad) throws Exception
    {
        // Compile the actual shipping intersection function with a flat-height fixture.
        // Its
        // analytic hit is independent of the search algorithm, so this catches
        // clamped-probe
        // jumps even when a normal ocean screenshot happens to hide them in the
        // reflections.
        var resources = client.getResourceManager();
        String scene;
        try (var stream = resources.open(id("shaders/include/ocean_scene.glsl")))
        {
            scene = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        String solve = scene.substring(scene.indexOf("float surfaceError("), scene.indexOf("vec3 ocean("));
        String fragment = """
                #version 150
                out vec4 fragColor;
                const float SURFACE_HEIGHT_BOUND = 0.26;
                float testHeight() {
                    return (gl_FragCoord.y / 256.0 * 2.0 - 1.0) * 0.24;
                }
                vec3 waves(vec2 p, float time, float pixelSpan, int octaveCount) {
                    return vec3(testHeight(), 0.0, 0.0);
                }
                """ + solve + """
                void main() {
                    float down = mix(0.15, 1.0, gl_FragCoord.x / 1024.0);
                    vec3 origin = vec3(0.0, 1.15, 0.0);
                    vec3 ray = vec3(0.0, -down, sqrt(max(1.0 - down * down, 0.0)));
                    float hit = surfaceDistance(origin, ray, origin.y / down, 0.0);
                    float error = abs(origin.y - hit * down - testHeight());
                    fragColor = vec4(error > 0.000005 ? 1.0 : 0.0, 0.0, 0.0, 1.0);
                }
                """;
        var location = id("ocean_surface_regression");
        var jsonLocation = id("shaders/core/ocean_surface_regression.json");
        var fragmentLocation = id("shaders/core/ocean_surface_regression.fsh");
        JsonObject definition;
        try (var reader = resources.openAsReader(id("shaders/core/ocean_window.json")))
        {
            definition = JsonParser.parseReader(reader).getAsJsonObject();
        }
        definition.addProperty("fragment", location.toString());
        var uniforms = new JsonArray();
        for (var uniform : definition.getAsJsonArray("uniforms"))
        {
            String name = uniform.getAsJsonObject().get("name").getAsString();
            if (name.equals("ModelViewMat") || name.equals("ProjMat"))
            {
                uniforms.add(uniform);
            }
        }
        definition.add("uniforms", uniforms);
        Map<ResourceLocation, byte[]> replacements = Map.of(jsonLocation,
                definition.toString().getBytes(StandardCharsets.UTF_8), fragmentLocation,
                fragment.getBytes(StandardCharsets.UTF_8));
        Resource exemplar = resources.getResourceOrThrow(id("shaders/core/ocean_window.json"));
        ResourceProvider provider = path ->
        {
            byte[] replacement = replacements.get(path);
            return replacement == null ? resources.getResource(path)
                    : Optional.of(new Resource(exemplar.source(), () -> new ByteArrayInputStream(replacement)));
        };
        var target = new TextureTarget(1024, 256, false, Minecraft.ON_OSX);
        try (var shader = new ShaderInstance(provider, location, DefaultVertexFormat.POSITION))
        {
            target.bindWrite(true);
            shader.setDefaultUniforms(VertexFormat.Mode.QUADS, new Matrix4f(), new Matrix4f(), client.getWindow());
            draw(quad, shader);
            try (var pixels = Screenshot.takeScreenshot(target))
            {
                int failures = 0;
                for (int y = 0; y < pixels.getHeight(); y++)
                {
                    for (int x = 0; x < pixels.getWidth(); x++)
                    {
                        if ((pixels.getPixelRGBA(x, y) & 255) != 0)
                        {
                            failures++;
                        }
                    }
                }
                if (failures != 0)
                {
                    throw new IllegalStateException("Ocean flat-surface intersection error on " + failures + " rays");
                }
            }
            System.out.println("Ocean flat-surface regression passed: 262144 rays within 0.000005 metres");
        }
        finally
        {
            target.destroyBuffers();
            client.getMainRenderTarget().bindWrite(true);
        }
    }

    private static Map<String, Object> measure(Minecraft client, Path output, VertexBuffer quad, ShaderInstance value,
            ShaderInstance simplex, Scene scene) throws Exception
    {
        TextureTarget target = new TextureTarget(scene.width, scene.height, false, Minecraft.ON_OSX);
        try
        {
            target.bindWrite(true);
            var identity = new Matrix4f();
            float pitch = (float) Math.toRadians(scene.pitch);
            Matrix4f inverseViewProjection = new Matrix4f()
                    .perspective((float) Math.toRadians(70), (float) scene.width / scene.height, 0.05F, 1024.0F)
                    .mul(new Matrix4f().lookAt(new Vector3f(),
                            new Vector3f(0, -(float) Math.sin(pitch), (float) Math.cos(pitch)), new Vector3f(0, 1, 0)))
                    .invert();
            for (ShaderInstance shader : List.of(value, simplex))
            {
                shader.setDefaultUniforms(VertexFormat.Mode.QUADS, identity, identity, client.getWindow());
                shader.safeGetUniform("GameTime").set(0.125F);
                shader.safeGetUniform("OceanInverseViewProjection").set(inverseViewProjection);
                shader.safeGetUniform("OceanViewportSize").set((float) scene.width, (float) scene.height);
                shader.safeGetUniform("OceanObserverXZ").set(0.0F, 0.0F);
                shader.safeGetUniform("OceanCameraOffset").set(0.0F, 0.0F, 0.0F);
            }
            if (scene.smallWindow)
            {
                RenderSystem.enableScissor(scene.width / 2 - 128, scene.height / 4 - 128, 256, 256);
            }
            for (int i = 0; i < WARMUP_PAIRS; i++)
            {
                draw(quad, value);
                draw(quad, simplex);
            }
            GL11.glFinish();
            int[][] queries = new int[SAMPLE_PAIRS * 2][2];
            int[] variant = new int[queries.length];
            for (int i = 0; i < queries.length; i++)
            {
                queries[i][0] = GL15.glGenQueries();
                queries[i][1] = GL15.glGenQueries();
                // AB, BA pairs balance program order and slow changes in GPU clocks.
                variant[i] = (i / 2 + i % 2) % 2;
                ShaderInstance shader = variant[i] == 0 ? value : simplex;
                shader.apply();
                GL33.glQueryCounter(queries[i][0], GL33.GL_TIMESTAMP);
                quad.draw();
                GL33.glQueryCounter(queries[i][1], GL33.GL_TIMESTAMP);
                shader.clear();
            }
            double[][] samples = new double[2][SAMPLE_PAIRS];
            int[] counts = new int[2];
            for (int i = 0; i < queries.length; i++)
            {
                long begin = GL33.glGetQueryObjectui64(queries[i][0], GL15.GL_QUERY_RESULT);
                long end = GL33.glGetQueryObjectui64(queries[i][1], GL15.GL_QUERY_RESULT);
                samples[variant[i]][counts[variant[i]]++] = (end - begin) / 1_000_000.0;
                GL15.glDeleteQueries(queries[i][0]);
                GL15.glDeleteQueries(queries[i][1]);
            }
            var result = new LinkedHashMap<String, Object>();
            result.put("scene", scene.name);
            result.put("width", scene.width);
            result.put("height", scene.height);
            result.put("drawn_pixels", scene.smallWindow ? 256 * 256 : scene.width * scene.height);
            for (int i = 0; i < 2; i++)
            {
                Arrays.sort(samples[i]);
                result.put(i == 0 ? "value_median_ms" : "simplex_median_ms", samples[i][SAMPLE_PAIRS / 2]);
                result.put(i == 0 ? "value_p95_ms" : "simplex_p95_ms", samples[i][(int) (SAMPLE_PAIRS * 0.95)]);
            }
            result.put("median_delta_ms", samples[1][SAMPLE_PAIRS / 2] - samples[0][SAMPLE_PAIRS / 2]);
            System.out.println("Ocean noise benchmark " + result);
            RenderSystem.disableScissor();
            if (!scene.smallWindow && (scene.name.equals("720p_horizon") || scene.name.equals("1080p_reflections")))
            {
                for (int i = 0; i < 2; i++)
                {
                    draw(quad, i == 0 ? value : simplex);
                    try (var screenshot = Screenshot.takeScreenshot(target))
                    {
                        screenshot.writeToFile(output.resolve(scene.name + (i == 0 ? "_value.png" : "_simplex.png")));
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

    private static void draw(VertexBuffer quad, ShaderInstance shader)
    {
        shader.apply();
        quad.draw();
        shader.clear();
    }
}
