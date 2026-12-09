package com.chicken.randomthings.client.window;

import com.chicken.randomthings.block.WindowBlockEntity;
import com.chicken.randomthings.client.compat.ShaderPackCompatibility;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11;

/** Draw custom window shaders after Iris finishes its world shader pipeline. */
public final class ShaderPackWindowRenderer
{
    private static final Map<BlockPos, WindowBlockEntity> VISIBLE = new LinkedHashMap<>();
    private static final ByteBufferBuilder VERTICES = new ByteBufferBuilder(16384);
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(VERTICES);

    private ShaderPackWindowRenderer()
    {
    }

    public static boolean defer(WindowBlockEntity entity)
    {
        if (!ShaderPackCompatibility.isShaderPackActive())
        {
            return false;
        }
        if (!ShaderPackCompatibility.isShadowPass())
        {
            VISIBLE.put(entity.getBlockPos(), entity);
        }
        return true;
    }

    public static void afterLevel(RenderLevelStageEvent event)
    {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || VISIBLE.isEmpty())
        {
            return;
        }
        boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        try
        {
            var client = Minecraft.getInstance();
            client.getMainRenderTarget().bindWrite(true);
            // Iris's full-screen final pass disables depth writes. COLOR_DEPTH_WRITE
            // is Minecraft's default state, so its setup does not re-enable the mask.
            // Write window depth explicitly so nearer windows hide farther windows.
            RenderSystem.depthMask(true);
            var camera = event.getCamera().getPosition();
            var poses = new PoseStack();
            // AFTER_LEVEL has no world PoseStack, and the global model-view has been
            // restored. Reapply the event's view rotation to the camera-relative vertices.
            poses.mulPose(event.getModelViewMatrix());
            for (var entry : VISIBLE.entrySet())
            {
                var entity = entry.getValue();
                if (entity.isRemoved() || entity.getLevel() != client.level)
                {
                    continue;
                }
                var pos = entry.getKey();
                poses.pushPose();
                poses.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
                WindowBlockRenderer.renderWindow(entity, poses, BUFFERS);
                poses.popPose();
            }
            // Do not let these custom-shader vertices reach the following hand/GUI pass.
            BUFFERS.endBatch();
        }
        finally
        {
            RenderSystem.depthMask(depthWrite);
            VISIBLE.clear();
        }
    }

    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event)
    {
        VISIBLE.clear();
    }
}
