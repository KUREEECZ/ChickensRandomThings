package com.chicken.randomthings.client.window;

import com.chicken.randomthings.client.compat.ShaderPackCompatibility;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Captures the current dimension's sky and enabled clouds without terrain,
 * preserving their screen projection.
 */
public final class SkyCapture
{

    private static RenderTarget sky;
    private static boolean requested;
    private static boolean ready;
    private static boolean capturingClouds;

    private SkyCapture()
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
        return sky == null ? 0 : sky.getColorTextureId();
    }

    public static void afterSky(RenderLevelStageEvent event)
    {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY)
        {
            return;
        }
        ready = false;
        // A visible sky block requests the next frame. Worlds with no visible windows
        // do no copies.
        if (!requested)
        {
            return;
        }
        requested = false;
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        try
        {
            if (sky == null)
            {
                sky = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            }
            else if (sky.width != main.width || sky.height != main.height)
            {
                sky.resize(main.width, main.height, Minecraft.ON_OSX);
            }
            // Iris renders its sky into its own G-buffer rather than vanilla's main FBO.
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, draw);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, sky.frameBufferId);
            GlStateManager._glBlitFrameBuffer(viewport[0], viewport[1], viewport[0] + viewport[2],
                    viewport[1] + viewport[3], 0, 0, sky.width, sky.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
            if (!ShaderPackCompatibility.isShaderPackActive())
            {
                renderClouds(event);
            }
            ready = true;
        }
        finally
        {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            RenderSystem.viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        }
    }

    public static void afterLevel(RenderLevelStageEvent event)
    {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL && ready
                && ShaderPackCompatibility.isShaderPackActive())
        {
            var main = Minecraft.getInstance().getMainRenderTarget();
            try
            {
                renderClouds(event);
            }
            finally
            {
                main.bindWrite(false);
            }
        }
    }

    private static void renderClouds(RenderLevelStageEvent event)
    {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.options.getCloudsType() == CloudStatus.OFF)
        {
            return;
        }
        float fogStart = RenderSystem.getShaderFogStart();
        float fogEnd = RenderSystem.getShaderFogEnd();
        float[] fogColor = RenderSystem.getShaderFogColor().clone();
        FogShape fogShape = RenderSystem.getShaderFogShape();
        ShaderInstance shader = RenderSystem.getShader();
        boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        try
        {
            sky.bindWrite(false);
            // Fancy clouds use a depth prepass. Never inherit terrain or last frame's cloud
            // depth.
            RenderSystem.depthMask(true);
            GlStateManager._clearDepth(1.0);
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            var camera = event.getCamera();
            var position = camera.getPosition();
            float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            boolean foggy = client.level.effects().isFoggyAt(Mth.floor(position.x), Mth.floor(position.y))
                    || client.gui.getBossOverlay().shouldCreateWorldFog();
            FogRenderer.setupFog(camera, FogRenderer.FogMode.FOG_TERRAIN,
                    Math.max(client.gameRenderer.getRenderDistance(), 32.0F), foggy, partialTick);
            capturingClouds = true;
            event.getLevelRenderer().renderClouds(new PoseStack(), event.getModelViewMatrix(),
                    event.getProjectionMatrix(), partialTick, position.x, position.y, position.z);
        }
        finally
        {
            capturingClouds = false;
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(fogEnd);
            RenderSystem.setShaderFogColor(fogColor[0], fogColor[1], fogColor[2], fogColor[3]);
            RenderSystem.setShaderFogShape(fogShape);
            RenderSystem.setShader(() -> shader);
            RenderSystem.depthMask(depthWrite);
        }
    }

    /**
     * Called after vanilla's cloud render state binds its output, including the
     * Fabulous cloud target.
     */
    public static void bindCloudCaptureTarget()
    {
        if (capturingClouds && sky != null)
        {
            sky.bindWrite(false);
        }
    }

    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event)
    {
        if (sky != null)
        {
            sky.destroyBuffers();
            sky = null;
        }
        requested = false;
        ready = false;
        capturingClouds = false;
    }
}
