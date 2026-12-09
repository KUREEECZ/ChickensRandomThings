package com.chicken.randomthings.client.toybox;

import com.chicken.randomthings.toybox.ToyboxSection;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Painted category sprites, native book rendering, and silhouettes from the
 * same artwork.
 */
public abstract class ToyboxIcons extends RenderType
{

    private ToyboxIcons(String n, VertexFormat f, VertexFormat.Mode m, int s, boolean c, boolean o, Runnable a,
            Runnable b)
    {
        super(n, f, m, s, c, o, a, b);
    }

    private static final RenderType STENCIL = create("chickensrandomthings_toy_outline",
            DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
            CompositeState.builder().setShaderState(new ShaderStateShard(ToyboxArt::outlineShader))
                    .setTextureState(new TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, false))
                    .setCullState(NO_CULL).setDepthTestState(NO_DEPTH_TEST).setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    public static ResourceLocation texture(ToyboxSection section)
    {
        return section == ToyboxSection.ENCHANTMENTS || section == ToyboxSection.BLOOD ? null
                : ResourceLocation.fromNamespaceAndPath("chickensrandomthings",
                        "textures/gui/toybox/" + section.id() + ".png");
    }

    private static final Function<ResourceLocation, RenderType> SPRITE_STENCIL = Util.memoize(texture -> create(
            "chickensrandomthings_toy_sprite_outline", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS,
            1536, false, false,
            CompositeState.builder().setShaderState(new ShaderStateShard(ToyboxArt::outlineShader))
                    .setTextureState(new TextureStateShard(texture, false, false)).setCullState(NO_CULL)
                    .setDepthTestState(NO_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false)));

    public static void outline(GuiGraphics g, ToyboxSection section, ItemStack icon, float x, float y, float size)
    {
        var texture = texture(section);
        if (texture == null)
        {
            outline(g, icon, x, y, size);
            return;
        }
        g.flush();
        RenderSystem.setShaderTexture(1, ToyboxArt.BOX);
        var type = SPRITE_STENCIL.apply(texture);
        var out = g.bufferSource().getBuffer(type);
        spriteSilhouette(g, out, x - 1.3F, y, size, 0xFF21170F);
        spriteSilhouette(g, out, x + 1.3F, y, size, 0xFF21170F);
        spriteSilhouette(g, out, x, y - 1.3F, size, 0xFF21170F);
        spriteSilhouette(g, out, x, y + 1.3F, size, 0xFF21170F);
        spriteSilhouette(g, out, x, y, size, 0x80FFFFFF);
        g.bufferSource().endBatch(type);
    }

    private static void spriteSilhouette(GuiGraphics g, VertexConsumer out, float x, float y, float size, int color)
    {
        var pose = g.pose().last().pose();
        float half = size / 2;
        out.addVertex(pose, x - half, y - half, 150).setUv(0, 0).setColor(color);
        out.addVertex(pose, x - half, y + half, 150).setUv(0, 1).setColor(color);
        out.addVertex(pose, x + half, y + half, 150).setUv(1, 1).setColor(color);
        out.addVertex(pose, x + half, y - half, 150).setUv(1, 0).setColor(color);
    }

    public static void toy(GuiGraphics g, ToyboxSection section, ItemStack icon, float x, float y, float size,
            float angle)
    {
        var texture = texture(section);
        if (texture == null)
        {
            toy(g, icon, x, y, size, angle);
            return;
        }
        g.flush();
        g.pose().pushPose();
        g.pose().translate(x, y, 150);
        g.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        g.pose().scale(size / 16, size / 16, 1);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(texture, -8, -8, 0F, 0F, 16, 16, 16, 16);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        g.pose().popPose();
    }

    public static void outline(GuiGraphics g, ItemStack icon, float x, float y, float size)
    {
        g.flush();
        RenderSystem.setShaderTexture(1, ToyboxArt.BOX);
        silhouette(g, icon, x - 1.3F, y, size, 0xFF21170F);
        silhouette(g, icon, x + 1.3F, y, size, 0xFF21170F);
        silhouette(g, icon, x, y - 1.3F, size, 0xFF21170F);
        silhouette(g, icon, x, y + 1.3F, size, 0xFF21170F);
        silhouette(g, icon, x, y, size, 0x80FFFFFF);
        g.bufferSource().endBatch(STENCIL);
    }

    private static void silhouette(GuiGraphics g, ItemStack icon, float x, float y, float size, int color)
    {
        var client = Minecraft.getInstance();
        var model = client.getItemRenderer().getModel(icon, client.level, client.player, 0);
        var out = new Flat(g.bufferSource().getBuffer(STENCIL), color);
        g.pose().pushPose();
        g.pose().translate(x, y, 150);
        g.pose().scale(size, -size, size);
        client.getItemRenderer().render(icon, ItemDisplayContext.GUI, false, g.pose(), ignored -> out, 0xF000F0,
                OverlayTexture.NO_OVERLAY, model);
        g.pose().popPose();
    }

    public static void toy(GuiGraphics g, ItemStack icon, float x, float y, float size, float angle)
    {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        g.pose().scale(size / 16, size / 16, 1);
        g.renderItem(icon, -8, -8);
        g.pose().popPose();
    }

    private record Flat(VertexConsumer out, int color) implements VertexConsumer
    {

        @Override
        public VertexConsumer addVertex(float x, float y, float z)
        {
            out.addVertex(x, y, z).setColor(color);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a)
        {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v)
        {
            out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v)
        {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v)
        {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z)
        {
            return this;
        }
    }
}
