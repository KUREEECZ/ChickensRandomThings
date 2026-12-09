package com.chicken.randomthings.client.sign;

import com.chicken.randomthings.sign.SignStyle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.Vec3;

public final class StyledSignRenderer extends SignRenderer implements SignTextDepth
{

    private final SignStyle style;
    private boolean frontFacingCamera;

    public StyledSignRenderer(BlockEntityRendererProvider.Context context, SignStyle style)
    {
        super(context);
        this.style = style;
    }

    @Override
    public Vec3 surfaceTextOffset(Vec3 original)
    {
        return original.add(0, 0, StyledSignModels.extraDepth(style.material()) * getSignModelRenderScale() / 16);
    }

    @Override
    public void render(SignBlockEntity entity, float partialTick, PoseStack poses, MultiBufferSource buffers, int light,
            int overlay)
    {
        if (style == SignStyle.HOLOGRAM)
        {
            var state = entity.getBlockState();
            var block = (SignBlock) state.getBlock();
            var center = block.getSignHitboxCenterPosition(state).add(Vec3.atLowerCornerOf(entity.getBlockPos()));
            var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(center);
            double angle = Math.toRadians(block.getYRotationDegrees(state));
            frontFacingCamera = camera.x * -Math.sin(angle) + camera.z * Math.cos(angle) >= 0;
        }
        super.render(entity, partialTick, poses, buffers,
                style == SignStyle.HOLOGRAM ? LightTexture.FULL_BRIGHT : light, overlay);
        if (style == SignStyle.HOLOGRAM)
        {
            var state = entity.getBlockState();
            var block = (SignBlock) state.getBlock();
            poses.pushPose();
            float scale = getSignModelRenderScale();
            poses.translate(.5F, .75F * scale, .5F);
            poses.mulPose(Axis.YP.rotationDegrees(-block.getYRotationDegrees(state)));
            if (!(block instanceof StandingSignBlock))
            {
                poses.translate(0, -.3125F, -.4375F);
            }
            poses.scale(scale, -scale, -scale);
            HologramSignModel.renderScan(poses, buffers);
            poses.popPose();
        }
    }

    public boolean faceVisible(boolean front)
    {
        return style != SignStyle.HOLOGRAM || front == frontFacingCamera;
    }
}
