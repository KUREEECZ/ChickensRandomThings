package com.chicken.randomthings.client.window;

import com.chicken.randomthings.block.WindowBlock;
import com.chicken.randomthings.block.WindowBlockEntity;
import com.chicken.randomthings.registry.ModBlockEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;

public class WindowBlockRenderer implements BlockEntityRenderer<WindowBlockEntity>
{

    public static void register(EntityRenderersEvent.RegisterRenderers event)
    {
        event.registerBlockEntityRenderer(ModBlockEntities.WINDOW_BLOCK_ENTITY.get(),
                context -> new WindowBlockRenderer());
    }

    @Override
    public int getViewDistance()
    {
        return Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 + 16;
    }

    @Override
    public void render(WindowBlockEntity entity, float partialTick, PoseStack poses, MultiBufferSource buffers,
            int packedLight, int packedOverlay)
    {
        if (!ShaderPackWindowRenderer.defer(entity))
        {
            renderWindow(entity, poses, buffers);
        }
    }

    static void renderWindow(WindowBlockEntity entity, PoseStack poses, MultiBufferSource buffers)
    {
        BlockState state = entity.getBlockState();
        if (!(state.getBlock() instanceof WindowBlock block) || !block.isWindow(state) || entity.getLevel() == null)
        {
            return;
        }
        RenderType type = RenderType.endPortal();
        if (block.effect() == WindowBlock.Effect.SKY)
        {
            SkyCapture.request();
            if (!SkyCapture.isReady())
            {
                return;
            }
            type = WindowRenderTypes.SKY;
        }
        else if (block.effect() == WindowBlock.Effect.OCEAN)
        {
            type = WindowRenderTypes.OCEAN;
        }
        else if (block.effect() == WindowBlock.Effect.COLOR)
        {
            ColorCubeCapture.request();
            type = WindowRenderTypes.COLOR;
        }
        int tint = block.effect() == WindowBlock.Effect.COLOR ? entity.color().getTextureDiffuseColor() : 0;
        VertexConsumer vertices = buffers.getBuffer(type);
        Matrix4f pose = poses.last().pose();
        // Full cube faces, wound outwards. Only color windows add a per-vertex tint;
        // different dyes can share one buffer without a per-block shader uniform.
        for (Direction face : Direction.values())
        {
            BlockPos neighbor = entity.getBlockPos().relative(face);
            if (!Block.shouldRenderFace(state, entity.getLevel(), entity.getBlockPos(), face, neighbor))
            {
                continue;
            }
            switch (face)
            {
                case SOUTH -> quad(vertices, pose, tint, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1);
                case NORTH -> quad(vertices, pose, tint, 1, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0);
                case EAST -> quad(vertices, pose, tint, 1, 0, 1, 1, 0, 0, 1, 1, 0, 1, 1, 1);
                case WEST -> quad(vertices, pose, tint, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0);
                case DOWN -> quad(vertices, pose, tint, 0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1);
                case UP -> quad(vertices, pose, tint, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 1, 0);
            }
        }
    }

    private static void quad(VertexConsumer vertices, Matrix4f pose, int tint, float ax, float ay, float az, float bx,
            float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz)
    {
        vertex(vertices, pose, tint, ax, ay, az);
        vertex(vertices, pose, tint, bx, by, bz);
        vertex(vertices, pose, tint, cx, cy, cz);
        vertex(vertices, pose, tint, dx, dy, dz);
    }

    private static void vertex(VertexConsumer vertices, Matrix4f pose, int tint, float x, float y, float z)
    {
        vertices.addVertex(pose, x, y, z);
        if (tint != 0)
        {
            vertices.setColor(tint);
        }
    }
}
