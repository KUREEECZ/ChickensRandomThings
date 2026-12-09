package com.chicken.randomthings.client.window;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.client.compat.ShaderPackCompatibility;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.io.UncheckedIOException;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * One bounded, dye-independent cube image shared by every visible color window.
 */
public final class ColorCubeCapture
{

    private static ShaderInstance shader;
    private static TextureTarget target;
    private static VertexBuffer cubes;
    private static boolean requested;
    private static boolean ready;

    private ColorCubeCapture()
    {
    }

    public static void request()
    {
        requested = true;
    }

    public static boolean isReady()
    {
        return ready;
    }

    public static int textureId()
    {
        return target == null ? 0 : target.getColorTextureId();
    }

    public static void registerShaders(RegisterShadersEvent event)
    {
        try
        {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, "color_cubes"),
                    DefaultVertexFormat.POSITION_COLOR_NORMAL), loaded -> shader = loaded);
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException("Could not load color-window cube shader", exception);
        }
    }

    public static void afterSky(RenderLevelStageEvent event)
    {
        var stage = ShaderPackCompatibility.isShaderPackActive() ? RenderLevelStageEvent.Stage.AFTER_LEVEL
                : RenderLevelStageEvent.Stage.AFTER_SKY;
        if (event.getStage() != stage)
        {
            return;
        }
        ready = false;
        if (!requested || !Feature.COLOR_BLOCKS.isEnabled())
        {
            requested = false;
            return;
        }
        requested = false;
        var client = Minecraft.getInstance();
        var main = client.getMainRenderTarget();
        if (client.level == null)
        {
            return;
        }
        boolean fast = client.options.graphicsMode().get() == GraphicsStatus.FAST;
        // Integer turn counts per cube make the ten-minute phase wrap seamless.
        double tick = client.level.getGameTime() % 12000L + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float phase = (float) (tick / 12000.0 * Math.PI * 2.0);
        render(event.getProjectionMatrix(), event.getModelViewMatrix(), event.getCamera().getPosition(), main.viewWidth,
                main.viewHeight, fast, phase);
        ready = true;
    }

    /**
     * Also used by the development benchmark to include the real capture pass in
     * GPU timings.
     */
    public static void render(Matrix4f projection, Matrix4f view, Vec3 observer, int width, int height, boolean fast,
            float rotationPhase)
    {
        if (shader == null)
        {
            return;
        }
        int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean mask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        try
        {
            float scale = Math.min(1, Math.min((fast ? 960F : 1280F) / width, (fast ? 540F : 720F) / height));
            int captureW = Math.max(1, Math.round(width * scale));
            int captureH = Math.max(1, Math.round(height * scale));
            if (target == null)
            {
                target = new TextureTarget(captureW, captureH, true, Minecraft.ON_OSX);
                target.setClearColor(0, 0, 0, 0);
                configureTarget();
            }
            else if (target.width != captureW || target.height != captureH)
            {
                target.resize(captureW, captureH, Minecraft.ON_OSX);
                configureTarget();
            }
            if (cubes == null)
            {
                createCubes();
            }
            RenderSystem.depthMask(true);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            shader.setDefaultUniforms(VertexFormat.Mode.QUADS, view, projection, Minecraft.getInstance().getWindow());
            // Modulo in double precision keeps the field stable far from the world's
            // origin.
            shader.safeGetUniform("CubeObserver").set((float) (observer.x % 108), (float) (observer.y % 108),
                    (float) (observer.z % 108));
            shader.safeGetUniform("CubeRotationPhase").set(rotationPhase);
            shader.apply();
            cubes.bind();
            cubes.draw();
            shader.clear();
        }
        finally
        {
            VertexBuffer.unbind();
            if (depth)
            {
                RenderSystem.enableDepthTest();
            }
            else
            {
                RenderSystem.disableDepthTest();
            }
            if (blend)
            {
                RenderSystem.enableBlend();
            }
            else
            {
                RenderSystem.disableBlend();
            }
            if (cull)
            {
                RenderSystem.enableCull();
            }
            else
            {
                RenderSystem.disableCull();
            }
            RenderSystem.depthMask(mask);
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            RenderSystem.viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        }
    }

    private static void configureTarget()
    {
        // The texture stores material / fog data rather than final display colors.
        // Half floats avoid amplifying 8-bit fog quantization into visible contour
        // bands.
        GlStateManager._bindTexture(target.getColorTextureId());
        GlStateManager._texImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA16F, target.width, target.height, 0, GL11.GL_RGBA,
                GL11.GL_FLOAT, null);
        GlStateManager._bindTexture(0);
        target.setFilterMode(GL11.GL_LINEAR);
    }

    private static void createCubes()
    {
        var vertices = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
                DefaultVertexFormat.POSITION_COLOR_NORMAL);
        var random = RandomSource.create(0x434F4C4F52534CL);
        // All vertices stay inside their 12-unit cells. The vertex shader wraps each
        // whole cell around the observer, with the wrap hidden beyond the fog fade.
        float[][][] faces = { { { -1, -1, 1 }, { 1, -1, 1 }, { 1, 1, 1 }, { -1, 1, 1 } },
                { { 1, -1, -1 }, { -1, -1, -1 }, { -1, 1, -1 }, { 1, 1, -1 } },
                { { 1, -1, 1 }, { 1, -1, -1 }, { 1, 1, -1 }, { 1, 1, 1 } },
                { { -1, -1, -1 }, { -1, -1, 1 }, { -1, 1, 1 }, { -1, 1, -1 } },
                { { -1, -1, -1 }, { 1, -1, -1 }, { 1, -1, 1 }, { -1, -1, 1 } },
                { { -1, 1, 1 }, { 1, 1, 1 }, { 1, 1, -1 }, { -1, 1, -1 } } };
        Vector3f[] normals = { new Vector3f(0, 0, 1), new Vector3f(0, 0, -1), new Vector3f(1, 0, 0),
                new Vector3f(-1, 0, 0), new Vector3f(0, -1, 0), new Vector3f(0, 1, 0) };
        for (int x = 0; x < 9; x++)
        {
            for (int y = 0; y < 9; y++)
            {
                for (int z = 0; z < 9; z++)
                {
                    int jx = Math.round(random.nextFloat() * 255);
                    int jy = Math.round(random.nextFloat() * 255);
                    int jz = Math.round(random.nextFloat() * 255);
                    // RGB stores the cube's center jitter, alpha its color variation. The
                    float cx = x * 12 + 6 + (jx / 255F * 2 - 1);
                    float cy = y * 12 + 6 + (jy / 255F * 2 - 1);
                    float cz = z * 12 + 6 + (jz / 255F * 2 - 1);
                    float radius = .8F + random.nextFloat() * 1.4F;
                    var rotation = new Matrix3f().rotateY((random.nextFloat() - .5F) * 1.1F)
                            .rotateX((random.nextFloat() - .5F) * .5F).rotateZ((random.nextFloat() - .5F) * .3F);
                    int variation = random.nextInt(256);
                    for (int face = 0; face < faces.length; face++)
                    {
                        var normal = rotation.transform(new Vector3f(normals[face]));
                        for (float[] corner : faces[face])
                        {
                            var point = rotation.transform(new Vector3f(corner[0], corner[1], corner[2]).mul(radius));
                            vertices.addVertex(cx + point.x, cy + point.y, cz + point.z).setColor(jx, jy, jz, variation)
                                    .setNormal(normal.x, normal.y, normal.z);
                        }
                    }
                }
            }
        }
        cubes = new VertexBuffer(VertexBuffer.Usage.STATIC);
        cubes.bind();
        cubes.upload(vertices.buildOrThrow());
        VertexBuffer.unbind();
    }

    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event)
    {
        if (target != null)
        {
            target.destroyBuffers();
            target = null;
        }
        if (cubes != null)
        {
            cubes.close();
            cubes = null;
        }
        requested = false;
        ready = false;
    }
}
