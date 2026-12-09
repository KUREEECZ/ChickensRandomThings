package com.chicken.randomthings.client.window;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.config.Feature;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.io.UncheckedIOException;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public abstract class WindowRenderTypes extends RenderType
{

    private static ShaderInstance skyShader;
    private static ShaderInstance oceanFastShader;
    private static ShaderInstance oceanFancyShader;
    private static ShaderInstance colorShader;
    private static final Matrix4f WINDOW_INVERSE_VIEW_PROJECTION = new Matrix4f();
    private static final Vector4f OCEAN_CAMERA_OFFSET = new Vector4f();
    private static ClientLevel oceanLevel;
    private static Vec3 previousOceanCamera;
    private static double oceanAnchorX;
    private static double oceanAnchorZ;
    public static final RenderType SKY = create("chickensrandomthings_sky", DefaultVertexFormat.POSITION,
            VertexFormat.Mode.QUADS, 1536, false, false,
            CompositeState.builder().setShaderState(new ShaderStateShard(() -> skyShader)).setTextureState(
                    new EmptyTextureStateShard(() -> RenderSystem.setShaderTexture(0, SkyCapture.textureId()), () ->
                    {
                    })).createCompositeState(false));
    public static final RenderType OCEAN = create("chickensrandomthings_ocean", DefaultVertexFormat.POSITION,
            VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(WindowRenderTypes::oceanShader)).createCompositeState(false));
    public static final RenderType COLOR = create("chickensrandomthings_color", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 1536, false, false,
            CompositeState.builder().setShaderState(new ShaderStateShard(WindowRenderTypes::colorShader))
                    .setTextureState(new EmptyTextureStateShard(
                            () -> RenderSystem.setShaderTexture(0, ColorCubeCapture.textureId()), () ->
                            {
                            }))
                    .createCompositeState(false));

    // Extending RenderType exposes its protected render-state constants.
    private WindowRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling,
            boolean sorted, Runnable setup, Runnable clear)
    {
        super(name, format, mode, size, crumbling, sorted, setup, clear);
    }

    public static void updateWindowView(RenderLevelStageEvent event)
    {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY)
        {
            return;
        }
        ShaderInstance oceanShader = oceanShader();
        boolean oceanEnabled = oceanShader != null && Feature.OCEAN_BLOCKS.isEnabled();
        boolean colorEnabled = colorShader != null && Feature.COLOR_BLOCKS.isEnabled();
        if (!oceanEnabled && !colorEnabled)
        {
            return;
        }
        // Use the actual projection, including view bob, hurt tilt, FOV, and camera
        // rotation.
        // Screen-space rays are independent of the distance and orientation of
        // individual window faces.
        WINDOW_INVERSE_VIEW_PROJECTION.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix()).invert();
        var target = Minecraft.getInstance().getMainRenderTarget();
        if (colorEnabled)
        {
            colorShader.safeGetUniform("ColorInverseViewProjection").set(WINDOW_INVERSE_VIEW_PROJECTION);
            colorShader.safeGetUniform("ColorViewportSize").set((float) target.viewWidth, (float) target.viewHeight);
        }
        if (!oceanEnabled)
        {
            return;
        }
        oceanShader.safeGetUniform("OceanInverseViewProjection").set(WINDOW_INVERSE_VIEW_PROJECTION);
        oceanShader.safeGetUniform("OceanViewportSize").set((float) target.viewWidth, (float) target.viewHeight);
        // Move the virtual observer across the surface, rather than letting the waves
        // follow the screen.
        // Keep a nearby double-precision anchor so ordinary motion is precise far from
        // the world origin.
        var client = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        if (oceanLevel != client.level || previousOceanCamera == null
                || camera.distanceToSqr(previousOceanCamera) > 256.0 * 256.0)
        {
            oceanLevel = client.level;
            oceanAnchorX = camera.x;
            oceanAnchorZ = camera.z;
        }
        previousOceanCamera = camera;
        oceanShader.safeGetUniform("OceanObserverXZ").set((float) (camera.x - oceanAnchorX),
                (float) (camera.z - oceanAnchorZ));
        // The projection's centre carries the small bob translation; keep that separate
        // from the ray direction.
        OCEAN_CAMERA_OFFSET.set(0, 0, -1, 0).mul(WINDOW_INVERSE_VIEW_PROJECTION);
        float inverseW = 1.0F / OCEAN_CAMERA_OFFSET.w;
        oceanShader.safeGetUniform("OceanCameraOffset").set(OCEAN_CAMERA_OFFSET.x * inverseW,
                OCEAN_CAMERA_OFFSET.y * inverseW, OCEAN_CAMERA_OFFSET.z * inverseW);
    }

    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event)
    {
        oceanLevel = null;
        previousOceanCamera = null;
    }

    private static ShaderInstance oceanShader()
    {
        return Minecraft.getInstance().options.graphicsMode().get() == GraphicsStatus.FAST ? oceanFastShader
                : oceanFancyShader;
    }

    private static ShaderInstance colorShader()
    {
        if (colorShader != null)
        {
            colorShader.safeGetUniform("ColorCubesReady").set(ColorCubeCapture.isReady() ? 1F : 0F);
        }
        return colorShader;
    }

    public static void registerShaders(RegisterShadersEvent event)
    {
        try
        {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, "sky_window"),
                    DefaultVertexFormat.POSITION), shader -> skyShader = shader);
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, "ocean_window"),
                    DefaultVertexFormat.POSITION), shader -> oceanFastShader = shader);
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, "ocean_window_fancy"),
                    DefaultVertexFormat.POSITION), shader -> oceanFancyShader = shader);
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, "color_window"),
                    DefaultVertexFormat.POSITION_COLOR), shader -> colorShader = shader);
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException("Could not load a window shader", exception);
        }
    }
}
